#!/usr/bin/env python3
"""
Convert MobileCLIP-S0 or MobileCLIP-S1 (OpenCLIP / PyTorch) into int8-quantized
LiteRT (.tflite) models for Picaphoto, and export clip_vocab.json + clip_merges.txt.

Prerequisites:
    pip install torch open-clip-torch ai-edge-torch ai-edge-quantizer

Usage:
    python tools/convert_mobileclip_to_litert.py \
        --model MobileCLIP-S0 \
        --pretrained datacompdr \
        --out-dir app/src/main/assets/models
"""

from __future__ import annotations

import argparse
import gzip
import json
from pathlib import Path

import ai_edge_torch
import open_clip
import torch
from ai_edge_torch.quantize import pt2e_quantizer, quant_config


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
        # Input: [1, 77] int32 CLIP BPE token IDs
        features = self.clip_model.encode_text(token_ids.to(torch.int64))
        return torch.nn.functional.normalize(features, dim=-1)


def export_tokenizer_assets(out_dir: Path) -> None:
    """Exports standard OpenCLIP BPE vocab and merges into clip_vocab.json and clip_merges.txt."""
    bpe_gz = Path(open_clip.tokenizer.default_bpe())
    with gzip.open(bpe_gz, "rt", encoding="utf-8") as fh:
        lines = [line.strip() for line in fh if line.strip()]

    # Standard OpenCLIP merges file starts with header + 48,894 merges
    merges_out = out_dir / "clip_merges.txt"
    merges_out.write_text("\n".join(lines) + "\n", encoding="utf-8")

    tok = open_clip.get_tokenizer("MobileCLIP-S0")
    encoder = getattr(tok, "encoder", None)
    if encoder is None and hasattr(tok, "tokenizer"):
        encoder = tok.tokenizer.encoder
    if encoder is None:
        raise RuntimeError("Could not locate BPE encoder table on OpenCLIP tokenizer.")

    vocab_out = out_dir / "clip_vocab.json"
    vocab_out.write_text(json.dumps(encoder, ensure_ascii=False), encoding="utf-8")
    print(f"Wrote {vocab_out} ({len(encoder)} entries) and {merges_out}")


def convert_to_int8_litert(
    module: torch.nn.Module,
    sample_inputs: tuple[torch.Tensor, ...],
    output_path: Path,
) -> None:
    module.eval()
    quantizer = pt2e_quantizer.PT2EQuantizer().set_global(
        pt2e_quantizer.get_symmetric_quantization_config(is_dynamic=True)
    )
    qcfg = quant_config.QuantConfig(pt2e_quantizer=quantizer)
    edge_model = ai_edge_torch.convert(
        module,
        sample_inputs,
        quant_config=qcfg,
    )
    edge_model.export(str(output_path))
    size_mb = output_path.stat().st_size / (1024 * 1024)
    print(f"Exported {output_path} ({size_mb:.2f} MB)")


def main() -> None:
    parser = argparse.ArgumentParser(description="Convert MobileCLIP to int8 LiteRT models.")
    parser.add_argument("--model", default="MobileCLIP-S0", choices=["MobileCLIP-S0", "MobileCLIP-S1"])
    parser.add_argument("--pretrained", default="datacompdr")
    parser.add_argument("--image-size", type=int, default=256)
    parser.add_argument("--out-dir", type=Path, default=Path("app/src/main/assets/models"))
    args = parser.parse_args()

    args.out_dir.mkdir(parents=True, exist_ok=True)

    print(f"Loading {args.model} ({args.pretrained})...")
    clip_model, _, _ = open_clip.create_model_and_transforms(args.model, pretrained=args.pretrained)
    clip_model.eval()

    # Reparameterize MobileOne/FastViT blocks if available for optimal mobile latency
    if hasattr(clip_model, "reparameterize"):
        clip_model.reparameterize()

    image_sample = (torch.randn(1, args.image_size, args.image_size, 3, dtype=torch.float32),)
    convert_to_int8_litert(
        ImageTower(clip_model),
        image_sample,
        args.out_dir / "image_encoder_int8.tflite",
    )

    text_sample = (torch.randint(0, 49408, (1, 77), dtype=torch.int32),)
    convert_to_int8_litert(
        TextTower(clip_model),
        text_sample,
        args.out_dir / "text_encoder_int8.tflite",
    )

    export_tokenizer_assets(args.out_dir)
    print("Done. Copy assets/models into the Android project before building.")


if __name__ == "__main__":
    main()
