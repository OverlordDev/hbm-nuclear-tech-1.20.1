#!/usr/bin/env python3
"""Writes data/hbm/structures/autosawicf_layout.nbt: a 25 x 12 x 25 all-air game-test template.

The empty template every other slice uses is only 3 x 3 x 3, and the autosaw has to see a tree
about four blocks in front of its arm, so this slice ships its own canvas. The format is the same
NBT the other slice templates use (DataVersion 3465, a single air palette entry, no block list).
"""
import gzip
import pathlib
import struct

HERE = pathlib.Path(__file__).resolve().parent
OUT = HERE / "src" / "main" / "resources" / "data" / "hbm" / "structures" / "autosawicf_layout.nbt"
SIZE = (25, 12, 25)


def tag_string(name: str) -> bytes:
    raw = name.encode("utf-8")
    return b"\x08" + struct.pack(">H", len(raw)) + raw


def int_payload(value: int) -> bytes:
    return b"\x03" + struct.pack(">i", value)


def main() -> None:
    out = bytearray()
    out += b"\x0a\x00\x00"                      # root compound, empty name
    out += b"\x03\x00\x0bDataVersion" + struct.pack(">i", 3465)
    out += b"\x09\x00\x04size" + b"\x03" + struct.pack(">i", 3)
    out += struct.pack(">3i", *SIZE)
    out += b"\x09\x00\x07palette" + b"\x0a" + struct.pack(">i", 1)
    out += tag_string("Name") + struct.pack(">H", len("minecraft:air")) + b"minecraft:air"
    out += b"\x00"                             # end of palette entry
    out += b"\x09\x00\x06blocks" + b"\x0a" + struct.pack(">i", 0)
    out += b"\x09\x00\x08entities" + b"\x0a" + struct.pack(">i", 0)
    out += b"\x00"                             # end of root
    OUT.parent.mkdir(parents=True, exist_ok=True)
    OUT.write_bytes(gzip.compress(bytes(out), mtime=0))
    print("wrote", OUT, len(out), "bytes")


if __name__ == "__main__":
    main()
