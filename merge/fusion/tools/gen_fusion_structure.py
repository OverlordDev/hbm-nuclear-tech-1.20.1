# Generates the empty 21 x 9 x 21 fusion game-test plot.
# Run from the worktree root: python merge/fusion/tools/gen_fusion_structure.py
import gzip
import os
import struct

HERE = os.path.dirname(os.path.abspath(__file__))
WORKTREE = os.path.abspath(os.path.join(HERE, '..', '..', '..'))
OUT = os.path.join(WORKTREE, 'port-1.20.1', 'src', 'main', 'resources', 'data', 'hbm', 'structures', 'fusion_layout.nbt')

SIZE = (21, 9, 21)


def name(value):
    encoded = value.encode('utf-8')
    return struct.pack('>H', len(encoded)) + encoded


def string_payload(value):
    return name(value)


def int_payload(value):
    return struct.pack('>i', value)


def list_of_int_payload(values):
    return b'\x03' + struct.pack('>i', len(values)) + b''.join(struct.pack('>i', v) for v in values)


def list_of_compound_payload(payloads):
    return b'\x0a' + struct.pack('>i', len(payloads)) + b''.join(payloads)


def compound_payload(entries):
    body = b''
    for tag_type, key, payload in entries:
        body += tag_type + name(key) + payload
    return body + b'\x00'


def main():
    palette = compound_payload([(b'\x08', 'Name', string_payload('minecraft:air'))])
    data = b'\x0a' + name('') + compound_payload([
        (b'\x03', 'DataVersion', int_payload(3465)),
        (b'\x09', 'size', list_of_int_payload(list(SIZE))),
        (b'\x09', 'palette', list_of_compound_payload([palette])),
        (b'\x09', 'blocks', list_of_compound_payload([])),
        (b'\x09', 'entities', list_of_compound_payload([])),
    ])
    os.makedirs(os.path.dirname(OUT), exist_ok=True)
    with gzip.open(OUT, 'wb') as handle:
        handle.write(data)
    print('wrote', OUT)


main()
