#!/usr/bin/env python3
from pathlib import Path

ROOT = Path(__file__).resolve().parents[1] / "platform-backend" / "platform-core" / "src" / "main" / "java"

for path in ROOT.rglob("*Controller.java"):
    lines = path.read_text(encoding="utf-8").splitlines(keepends=True)
    changed = False
    out = []
    for line in lines:
        stripped = line.rstrip()
        if "return ApiResponses.ok(" in stripped and not stripped.endswith(";"):
            line = stripped + ";\n"
            changed = True
        out.append(line)
    if changed:
        path.write_text("".join(out), encoding="utf-8", newline="\n")
        print(path.name)
