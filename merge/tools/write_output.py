import io
import os
import re

log = r'C:\Users\negrozoido\.local\share\opencode\shell\495b0ae985b695a58a338abae23bd158da18d686\sh_26cf68e17001szGefzvXSTMeFO.out'
out = 'merge/tools/TEST_OUTPUT.txt'

lines = []
with io.open(log, encoding='utf-8', errors='ignore') as f:
    all_lines = f.readlines()

start = None
for i, line in enumerate(all_lines):
    if '888 tests are now running!' in line:
        start = i
        break
if start is None:
    raise SystemExit('start marker not found')

# keep progress lines but drop the huge ascii progress bars
for line in all_lines[start:]:
    if 'minecraft/GameTestServer]: [' in line and ']' in line and ('++++' in line or '____' in line or 'X+++' in line):
        continue
    lines.append(line.rstrip())

end = None
for i, line in enumerate(lines):
    if line.startswith('BUILD SUCCESSFUL'):
        end = i
        break
if end is not None:
    lines = lines[:end + 1]
    for extra in ['6 actionable tasks: 4 executed, 2 up-to-date', 'Configuration cache entry reused.']:
        pass

header = [
    'Command: .\\gradlew.bat build runGameTestServer --console=plain',
    'Working directory: port-1.20.1 (run/ and run/world deleted before the run)',
    'Tail of the game test server run (batch progress lines kept, pass/fail summary and build result):',
    '',
]
with io.open(out, 'w', encoding='utf-8', newline='\n') as f:
    f.write('\n'.join(header + lines) + '\n')

print('wrote', out, len(lines), 'lines')
