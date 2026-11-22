#!/usr/bin/env python3
"""
Convert GeoNames cities15000.txt into Picaphoto's compact binary gazetteer (cities.bin).

Binary format (big-endian, read by com.picaphoto.domain.OfflineGeocoder):
    4 bytes  magic   = b"PGEO" (0x5047454F)
    2 bytes  version = uint16 (1)
    4 bytes  count   = int32 (number of cities)
    Repeated `count` times:
        4 bytes  lat          = float32
        4 bytes  lng          = float32
        2+N      city_name    = uint16 byte-len + UTF-8 bytes
        2+M      admin_region = uint16 byte-len + UTF-8 bytes
        2+K      country_code = uint16 byte-len + UTF-8 bytes

Attribution:
    GeoNames data (https://download.geonames.org/export/dump/cities15000.zip)
    is licensed under Creative Commons Attribution 4.0 (CC BY 4.0).

Usage:
    python tools/build_gazetteer.py \
        --cities cities15000.txt \
        --admin1 admin1CodesASCII.txt \
        --out app/src/main/assets/geo/cities.bin
"""

from __future__ import annotations

import argparse
import struct
from pathlib import Path


MAGIC = b"PGEO"
VERSION = 1


def load_admin1_map(admin1_path: Path | None) -> dict[str, str]:
    if admin1_path is None or not admin1_path.exists():
        return {}
    mapping: dict[str, str] = {}
    with admin1_path.open("r", encoding="utf-8") as fh:
        for line in fh:
            parts = line.rstrip("\n").split("\t")
            if len(parts) >= 2:
                mapping[parts[0]] = parts[1]
    return mapping


def encode_utf(text: str) -> bytes:
    raw = text.encode("utf-8")[:65535]
    return struct.pack(">H", len(raw)) + raw


def build_binary(cities_path: Path, admin1_path: Path | None, out_path: Path) -> int:
    admin_map = load_admin1_map(admin1_path)
    records: list[tuple[float, float, str, str, str]] = []

    with cities_path.open("r", encoding="utf-8") as fh:
        for line in fh:
            parts = line.rstrip("\n").split("\t")
            if len(parts) < 11:
                continue
            name = parts[1].strip()
            lat = float(parts[4])
            lng = float(parts[5])
            country_code = parts[8].strip()
            admin1_code = parts[10].strip()
            admin_key = f"{country_code}.{admin1_code}" if admin1_code else ""
            admin_name = admin_map.get(admin_key, "")
            if name:
                records.append((lat, lng, name, admin_name, country_code))

    out_path.parent.mkdir(parents=True, exist_ok=True)
    with out_path.open("wb") as out:
        out.write(MAGIC)
        out.write(struct.pack(">HI", VERSION, len(records)))
        for lat, lng, name, admin_name, country_code in records:
            out.write(struct.pack(">ff", lat, lng))
            out.write(encode_utf(name))
            out.write(encode_utf(admin_name))
            out.write(encode_utf(country_code))

    return len(records)


def main() -> None:
    parser = argparse.ArgumentParser(description="Build compact binary gazetteer for Picaphoto.")
    parser.add_argument("--cities", type=Path, required=True, help="Path to GeoNames cities15000.txt")
    parser.add_argument("--admin1", type=Path, default=None, help="Optional path to admin1CodesASCII.txt")
    parser.add_argument("--out", type=Path, default=Path("app/src/main/assets/geo/cities.bin"))
    args = parser.parse_args()

    count = build_binary(args.cities, args.admin1, args.out)
    size_kb = args.out.stat().st_size / 1024.0
    print(f"Wrote {count} cities to {args.out} ({size_kb:.1f} KB)")


if __name__ == "__main__":
    main()
