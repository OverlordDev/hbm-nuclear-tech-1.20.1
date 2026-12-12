import gzip
import struct

TAG_END = 0
TAG_INT = 3
TAG_STRING = 8
TAG_LIST = 9
TAG_COMPOUND = 10


def s(value):
    b = value.encode('utf-8')
    return struct.pack('>h', len(b)) + b


def i(value):
    return struct.pack('>i', value)


def named(tag, name, payload):
    return bytes([tag]) + s(name) + payload


def list_payload(elem_type, payloads):
    return bytes([elem_type]) + i(len(payloads)) + b''.join(payloads)


def compound(payloads):
    return b''.join(payloads) + bytes([TAG_END])


size = list_payload(TAG_INT, [i(14), i(14), i(14)])
palette = list_payload(TAG_COMPOUND, [compound([named(TAG_STRING, 'Name', s('minecraft:air'))])])
blocks = list_payload(TAG_COMPOUND, [])
entities = list_payload(TAG_COMPOUND, [])

root = compound([
    named(TAG_INT, 'DataVersion', i(3465)),
    named(TAG_LIST, 'size', size),
    named(TAG_LIST, 'palette', palette),
    named(TAG_LIST, 'blocks', blocks),
    named(TAG_LIST, 'entities', entities),
])

with gzip.open('port-1.20.1/src/main/resources/data/hbm/structures/fluidutil_layout.nbt', 'wb') as f:
    f.write(named(TAG_COMPOUND, '', root))
print('written')
