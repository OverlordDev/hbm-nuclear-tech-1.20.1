import io
import os

HERE = os.path.dirname(os.path.abspath(__file__))
LOG = os.path.join(HERE, "cyclotron_test_run.log")
TARGETS = [
    os.path.join(HERE, "..", "merge", "cyclotron"),
    os.path.join(HERE, "merge", "cyclotron"),
]

raw = open(LOG, "rb").read()
if raw[:2] in (b"\xff\xfe", b"\xfe\xff"):
    text = raw.decode("utf-16")
elif raw[:1] == b"\x00" or raw[1:2] == b"\x00":
    text = raw.decode("utf-16-le")
else:
    text = raw.decode("utf-8", errors="replace")

lines = text.splitlines()
tail = lines[-32:]
rendered = []
for line in tail:
    if len(line) > 300:
        line = line[:300] + " ...[progress bar truncated]"
    rendered.append(line)

header = [
    "Verification: .\\gradlew.bat build runGameTestServer --console=plain",
    "Run from port-1.20.1 after deleting run/world.",
    "Progress bars longer than 300 characters are truncated with a marker.",
    "",
]
for target in TARGETS:
    os.makedirs(target, exist_ok=True)
    path = os.path.join(target, "TEST_OUTPUT.txt")
    with io.open(path, "w", encoding="utf-8", newline="\n") as handle:
        handle.write("\n".join(header + rendered) + "\n")
    print("wrote", path)
