import io
import os

root = os.path.dirname(os.path.abspath(__file__))
worktree = os.path.dirname(root)
log_path = os.path.join(worktree, 'merge', 'annihilator', '_run_final.log')
out_path = os.path.join(worktree, 'merge', 'annihilator', 'TEST_OUTPUT.txt')

with io.open(log_path, 'rb') as handle:
    raw = handle.read()
if raw.startswith(b'\xff\xfe') or raw.startswith(b'\xfe\xff'):
    text = raw.decode('utf-16')
else:
    text = raw.decode('utf-8', errors='replace')
lines = text.splitlines()

keys = []
for line in lines:
    if 'Running test batch' in line or 'GAME TESTS COMPLETE' in line or 'required tests passed' in line \
            or 'BUILD SUCCESSFUL' in line or 'BUILD FAILED' in line or 'tests are now running' in line:
        keys.append(line)

with io.open(out_path, 'w', encoding='utf-8', newline='\n') as handle:
    handle.write('Command (from port-1.20.1, after deleting run/world):\n')
    handle.write(r'.\gradlew.bat build runGameTestServer --console=plain' + '\n\n')
    handle.write('Batch and result lines:\n')
    for line in keys:
        handle.write(line + '\n')
    handle.write('\nFull tail (the logger progress bars are omitted):\n')
    start = max(0, len(lines) - 45)
    for line in lines[start:]:
        if '[++++' in line:
            continue
        handle.write(line + '\n')

print('written', out_path, len(lines))
