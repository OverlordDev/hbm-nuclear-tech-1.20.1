# Builds merge/fusion/TEST_OUTPUT.txt from the captured gradle log.
# Run from the worktree root: python merge/fusion/tools/make_test_output.py <log>
import io
import os
import re
import sys

HERE = os.path.dirname(os.path.abspath(__file__))
WORKTREE = os.path.abspath(os.path.join(HERE, '..', '..', '..'))
OUT = os.path.join(WORKTREE, 'merge', 'fusion', 'TEST_OUTPUT.txt')
log_path = sys.argv[1]

raw_bytes = open(log_path, 'rb').read()
if raw_bytes[:2] == b'\xff\xfe' or raw_bytes[:2] == b'\xfe\xff':
    text = raw_bytes.decode('utf-16')
else:
    text = raw_bytes.decode('utf-8-sig', errors='replace')

lines = []
for raw in text.splitlines():
    line = raw.rstrip('\r\n')
    # Drop the game test progress bars (long runs of + / _ / spaces inside []).
    if re.search(r'\[[+_ ]{40,}\]', line):
        continue
    lines.append(line)

keys = [line for line in lines if 'GAME TESTS COMPLETE' in line or 'required tests passed' in line
        or line.startswith('BUILD SUCCESSFUL') or 'tests are now running' in line]
tail = lines[-40:]

with io.open(OUT, 'w', encoding='utf-8', newline='\n') as handle:
    handle.write('Fusion stage 1 verification\n')
    handle.write('Command: .\\gradlew.bat build runGameTestServer --console=plain\n')
    handle.write('Worktree: ' + WORKTREE.replace('\\', '/') + '/port-1.20.1\n')
    handle.write('Baseline before this slice: 862 tests (848 stage 1-2 + 14 RBMK stage 3)\n\n')
    handle.write('Key result lines:\n')
    for line in keys:
        handle.write('> ' + line + '\n')
    handle.write('\nTail (progress bars removed):\n')
    for line in tail:
        handle.write(line + '\n')
print('wrote', OUT)
