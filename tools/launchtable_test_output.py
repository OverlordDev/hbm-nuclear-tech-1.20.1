import os

ROOT = r"C:\Users\negrozoido\AppData\Local\Temp\opencode\wt-launchtable"
LOG = os.path.join(ROOT, "port-1.20.1", "build", "launchtable_test.log")
OUT = os.path.join(ROOT, "merge", "launchtable", "TEST_OUTPUT.txt")

with open(LOG, "r", encoding="utf-16", errors="replace") as handle:
    lines = [line.rstrip("\r\n") for line in handle]

# Keep the tail, but drop the very long game-test progress bars so the file stays readable.
tail = [line for line in lines if "[+++" not in line and not line.startswith("exit=")]
tail = tail[-30:]

header = [
    "Command: .\\gradlew.bat build runGameTestServer --console=plain",
    "Worktree: C:\\Users\\negrozoido\\AppData\\Local\\Temp\\opencode\\wt-launchtable",
    "Project: port-1.20.1 (Forge 47.4.29 / MC 1.20.1, Java 17)",
    "Date: 2026-12-14",
    "World: run/world deleted before the run",
    "",
    "--- output tail (game-test progress bars removed) ---",
]

with open(OUT, "w", encoding="utf-8", newline="\n") as handle:
    handle.write("\n".join(header + tail) + "\n")

for line in tail:
    if "GAME TESTS COMPLETE" in line or "required tests" in line or "BUILD" in line:
        print(line)
