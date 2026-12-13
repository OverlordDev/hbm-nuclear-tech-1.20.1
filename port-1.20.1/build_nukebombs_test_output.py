import io

LOG = "nukebombs_final_build.log"
OUT = "merge/nukebombs/TEST_OUTPUT.txt"

lines = io.open(LOG, encoding="utf-16").read().splitlines()
tail = lines[-30:]
rendered = []
for line in tail:
    line = line.rstrip()
    if len(line) > 300:
        line = line[:300] + " ...[progress bar truncated]"
    rendered.append(line)

header = [
    "== nuclear bomb stage 1 - final verification ==",
    "workdir: port-1.20.1",
    "command: .\\gradlew.bat build runGameTestServer --console=plain",
    "run/world deleted before the run",
    "",
]

with io.open(OUT, "w", encoding="utf-8", newline="\n") as fh:
    fh.write("\n".join(header + rendered) + "\n")
print("wrote", OUT, len(rendered), "lines")
