#!/usr/bin/env python3
"""
Convert MobileCLIP-S0 or MobileCLIP-S1 (OpenCLIP / PyTorch) into int8-quantized
LiteRT (.tflite) models for Picaphoto, and export clip_vocab.json + clip_merges.txt.

IMPORTANT (Windows users):
    `litert-torch` (formerly `ai-edge-torch`) only publishes Linux x86_64 wheels
    and cannot be installed on native Windows Python. Run this script inside
    WSL2 (Debian/Ubuntu), Linux, or Google Colab.

Prerequisites (Linux / WSL2):
    pip install torch open-clip-torch litert-torch

Usage:
    python tools/convert_mobileclip_to_litert.py \
        --model MobileCLIP-S1 \
        --pretrained datacompdr \
        --image-size 256 \
        --out-dir app/src/main/assets/models
"""

from __future__ import annotations

import argparse
import gzip
import json
import math
import sys
import tempfile
from pathlib import Path

import open_clip
import torch

try:
    import litert_torch as edge_converter
    from litert_torch.quantize import pt2e_quantizer, quant_config
except ImportError:
    try:
        import ai_edge_torch as edge_converter
        from ai_edge_torch.quantize import pt2e_quantizer, quant_config
    except ImportError:
        edge_converter = None
        pt2e_quantizer = None
        quant_config = None

try:
    import ai_edge_quantizer
    from ai_edge_quantizer import quantizer as edge_quantizer
except ImportError:
    ai_edge_quantizer = None
    edge_quantizer = None


class ImageTower(torch.nn.Module):
    def __init__(self, clip_model: torch.nn.Module) -> None:
        super().__init__()
        self.visual = clip_model.visual

    def forward(self, image_nhwc: torch.Tensor) -> torch.Tensor:
        # Input: [1, 256, 256, 3] float32 in [0, 1] -> NCHW for PyTorch visual tower
        x = image_nhwc.permute(0, 3, 1, 2).contiguous()
        features = self.visual(x)
        return torch.nn.functional.normalize(features, dim=-1)


class TextTower(torch.nn.Module):
    def __init__(self, clip_model: torch.nn.Module) -> None:
        super().__init__()
        self.clip_model = clip_model

    def forward(self, token_ids: torch.Tensor) -> torch.Tensor:
        # Input: [1, 77] int32 CLIP BPE token IDs (kept as int32 because TFLite ArgMax rejects int64)
        features = self.clip_model.encode_text(token_ids)
        return torch.nn.functional.normalize(features, dim=-1)


def export_tokenizer_assets(out_dir: Path, model_name: str) -> None:
    """Exports standard OpenCLIP BPE vocab and merges into clip_vocab.json and clip_merges.txt."""
    bpe_gz = Path(open_clip.tokenizer.default_bpe())
    with gzip.open(bpe_gz, "rt", encoding="utf-8") as fh:
        lines = [line.strip() for line in fh if line.strip()]

    merges_out = out_dir / "clip_merges.txt"
    merges_out.write_text("\n".join(lines) + "\n", encoding="utf-8")

    tok = open_clip.get_tokenizer(model_name)
    encoder = getattr(tok, "encoder", None)
    if encoder is None and hasattr(tok, "tokenizer"):
        encoder = tok.tokenizer.encoder
    if encoder is None:
        raise RuntimeError("Could not locate BPE encoder table on OpenCLIP tokenizer.")

    vocab_out = out_dir / "clip_vocab.json"
    vocab_out.write_text(json.dumps(encoder, ensure_ascii=False), encoding="utf-8")
    print(f"Wrote {vocab_out} ({len(encoder)} entries) and {merges_out}")


_SQRT_2_OVER_PI = math.sqrt(2.0 / math.pi)


def _explicit_tanh_gelu_fn(x: torch.Tensor, approximate: str = "none") -> torch.Tensor:
    return 0.5 * x * (1.0 + torch.tanh(_SQRT_2_OVER_PI * (x + 0.044715 * x * x * x)))


class ExplicitTanhGelu(torch.nn.Module):
    """Pure-PyTorch tanh GELU that avoids aten.gelu / JAX vhlo.fma_v1."""

    def forward(self, x: torch.Tensor) -> torch.Tensor:
        return _explicit_tanh_gelu_fn(x)


def replace_gelu_modules_for_litert(model: torch.nn.Module) -> int:
    """
    Replaces every torch.nn.GELU submodule with ExplicitTanhGelu.
    litert-torch's JAX lowering of aten.gelu emits `vhlo.fma_v1`, which fails
    StableHLO v1.19 serialization; explicit tanh ops lower cleanly.
    """
    replaced = 0
    for name, child in list(model.named_children()):
        if isinstance(child, torch.nn.GELU):
            setattr(model, name, ExplicitTanhGelu())
            replaced += 1
        else:
            replaced += replace_gelu_modules_for_litert(child)
    return replaced


def convert_to_litert(
    module: torch.nn.Module,
    sample_inputs: tuple[torch.Tensor, ...],
    output_path: Path,
    quantize: bool = True,
) -> None:
    assert edge_converter is not None
    module.eval()

    orig_gelu = torch.nn.functional.gelu
    torch.nn.functional.gelu = _explicit_tanh_gelu_fn
    try:
        dynamic_recipe = None
        if quantize and ai_edge_quantizer is not None and edge_quantizer is not None:
            candidate = Path(ai_edge_quantizer.__file__).parent / "recipes" / "dynamic_wi8_afp32_recipe.json"
            if candidate.exists():
                dynamic_recipe = candidate

        if dynamic_recipe is not None:
            edge_model = edge_converter.convert(module, sample_inputs)
            with tempfile.TemporaryDirectory() as tmpdir:
                fp32_path = Path(tmpdir) / "model_fp32.tflite"
                edge_model.export(str(fp32_path))
                q = edge_quantizer.Quantizer(str(fp32_path), str(dynamic_recipe))
                q.quantize(serialize_to_path=str(output_path))
        else:
            qcfg = None
            if quantize and pt2e_quantizer is not None and quant_config is not None:
                q = pt2e_quantizer.PT2EQuantizer().set_global(
                    pt2e_quantizer.get_symmetric_quantization_config(is_dynamic=True)
                )
                qcfg = quant_config.QuantConfig(pt2e_quantizer=q)

            edge_model = edge_converter.convert(
                module,
                sample_inputs,
                quant_config=qcfg,
            )
            edge_model.export(str(output_path))

        size_mb = output_path.stat().st_size / (1024 * 1024)
        print(f"Exported {output_path} ({size_mb:.2f} MB)")
    finally:
        torch.nn.functional.gelu = orig_gelu


def main() -> None:
    parser = argparse.ArgumentParser(description="Convert MobileCLIP to int8 LiteRT models.")
    parser.add_argument("--model", default="MobileCLIP-S0", choices=["MobileCLIP-S0", "MobileCLIP-S1"])
    parser.add_argument("--pretrained", default="datacompdr")
    parser.add_argument("--image-size", type=int, default=256)
    parser.add_argument("--out-dir", type=Path, default=Path("app/src/main/assets/models"))
    parser.add_argument("--no-quantize", action="store_true", help="Export float32 LiteRT models without int8 quantization")
    parser.add_argument("--tokenizer-only", action="store_true", help="Only export clip_vocab.json and clip_merges.txt")
    args = parser.parse_args()

    args.out_dir.mkdir(parents=True, exist_ok=True)
    export_tokenizer_assets(args.out_dir, args.model)

    if args.tokenizer_only:
        print("Tokenizer export complete.")
        return

    if edge_converter is None:
        print(
            "\nERROR: Neither `litert-torch` nor `ai-edge-torch` is installed in this Python environment.\n"
            "Note: `litert-torch` only provides Linux x86_64 wheels (no native Windows wheels).\n"
            "On Windows, run this script inside WSL2 (Debian/Ubuntu):\n"
            "  wsl -d Debian\n"
            "  cd \"/mnt/c/Users/Windows 10/Documents/Coding Projects/PicaPhoto\"\n"
            "  python3 -m venv tools/.venv-wsl && source tools/.venv-wsl/bin/activate\n"
            "  pip install torch open-clip-torch litert-torch\n"
            f"  python3 tools/convert_mobileclip_to_litert.py --model {args.model} --pretrained {args.pretrained}\n",
            file=sys.stderr,
        )
        sys.exit(1)

    print(f"Loading {args.model} ({args.pretrained})...")
    clip_model, _, _ = open_clip.create_model_and_transforms(args.model, pretrained=args.pretrained)
    clip_model.eval()

    # Reparameterize MobileOne/FastViT blocks if available for optimal mobile latency
    if hasattr(clip_model, "reparameterize"):
        clip_model.reparameterize()

    replaced = replace_gelu_modules_for_litert(clip_model)
    print(f"Replaced {replaced} nn.GELU modules with ExplicitTanhGelu for LiteRT export.")

    image_sample = (torch.randn(1, args.image_size, args.image_size, 3, dtype=torch.float32),)
    convert_to_litert(
        ImageTower(clip_model),
        image_sample,
        args.out_dir / "image_encoder_int8.tflite",
        quantize=not args.no_quantize,
    )

    text_sample = (torch.randint(0, 49408, (1, 77), dtype=torch.int32),)
    convert_to_litert(
        TextTower(clip_model),
        text_sample,
        args.out_dir / "text_encoder_int8.tflite",
        quantize=not args.no_quantize,
    )

    print("Done. Rebuild the Android app to bundle the new models.")


if __name__ == "__main__":
    main()
