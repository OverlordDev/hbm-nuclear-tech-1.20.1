"""Create the all-air game-test template used by the turbine/reformer slice."""
import gzip
import struct

ROOT = r"C:\Users\negrozoido\AppData\Local\Temp\opencode\wt-turbinereformer\port-1.20.1\src\main\resources"
TARGET = ROOT + r"\data\hbm\structures\turbinereformer_layout.nbt"

# Triplet of values accepted by the GameTest helper; all-air so it never constrains the machine.
SIZE = (17, 20, 17)


def tag_byte(name, value):
    return b"\x01" + struct.pack(">H", len(name)) + name.encode() + struct.pack(">b", value)


def tag_int(name, value):
    return b"\x03" + struct.pack(">H", len(name)) + name.encode() + struct.pack(">i", value)


def tag_string(name, value):
    raw = value.encode()
    return b"\x08" + struct.pack(">H", len(name)) + name.encode() + struct.pack(">H", len(raw)) + raw


def tag_int_list(name, values):
    """TAG_List of TAG_Int, which is what StructureTemplate#size is."""
    return (b"\x09" + struct.pack(">H", len(name)) + name.encode() + b"\x03"
            + struct.pack(">i", len(values)) + b"".join(struct.pack(">i", v) for v in values))


def tag_compound(name, payload):
    return b"\x0a" + struct.pack(">H", len(name)) + name.encode() + payload + b"\x00"


def tag_compound(name, payload):
    return b"\x0a" + struct.pack(">H", len(name)) + name.encode() + payload + b"\x00"


def empty_compound_list(name):
    """TAG_List of TAG_Compound with zero elements, like the vanilla all-air templates."""
    return b"\x09" + struct.pack(">H", len(name)) + name.encode() + b"\x0a" + struct.pack(">i", 0)


# List elements are payload-only: a compound list element has no tag byte and no name.
palette_element = tag_string("Name", "minecraft:air") + b"\x00"
palette = b"\x09" + struct.pack(">H", 7) + b"palette" + b"\x0a" + struct.pack(">i", 1) + palette_element
root = (tag_int("DataVersion", 3465)
        + tag_int_list("size", list(SIZE))
        + palette
        + empty_compound_list("blocks")
        + empty_compound_list("entities"))

with gzip.GzipFile(TARGET, "wb", mtime=0) as out:
    out.write(b"\x0a\x00\x00" + root + b"\x00")

print("wrote", TARGET, "size", SIZE)
