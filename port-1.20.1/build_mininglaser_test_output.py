"""Saves the tail of the mining laser test run into merge/mininglaser/TEST_OUTPUT.txt.

The Gradle log is written by Windows PowerShell, which uses UTF-16LE for `*>`; detect the BOM and
always emit UTF-8. Run from port-1.20.1:  python build_mininglaser_test_output.py [log]
"""
import sys
from pathlib import Path

HERE = Path(__file__).resolve().parent
LOG = Path(sys.argv[1]) if len(sys.argv) > 1 else HERE / "mininglaser_test_run.log"
OUT = HERE / "merge" / "mininglaser" / "TEST_OUTPUT.txt"
LINES = 46


def read_text(path):
    data = path.read_bytes()
    if data.startswith(b"\xff\xfe"):
        return data.decode("utf-16")
    if data.startswith(b"\xfe\xff"):
        return data.decode("utf-16-be")
    return data.decode("utf-8", errors="replace")


def main():
    text = read_text(LOG).splitlines()
    OUT.parent.mkdir(parents=True, exist_ok=True)
    OUT.write_text("\n".join(text[-LINES:]) + "\n", encoding="utf-8")
    print("wrote", OUT)


if __name__ == "__main__":
    main()
