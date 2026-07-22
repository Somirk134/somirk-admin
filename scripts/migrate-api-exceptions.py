#!/usr/bin/env python3
from __future__ import annotations

import re
from pathlib import Path

ROOT = Path(__file__).resolve().parents[1] / "platform-backend/platform-core/src/main/java"

SKIP_PARTS = ("/test/",)

SKIP_FILES = ("ApiExceptionHandler.java",)

RULES = [
    ("不存在", "notFound"),
    ("已存在", "conflict"),
    ("无权", "forbidden"),
    ("不能", "conflict"),
    ("仅", "conflict"),
    ("缺少", "badRequest"),
    ("为空", "badRequest"),
    ("不能为空", "badRequest"),
    ("删除失败", "conflict"),
]


def migrate(path: Path) -> bool:
    text = path.read_text(encoding="utf-8")
    orig = text
    if "IllegalArgumentException" not in text and "IllegalStateException" not in text:
        return False
    if "import com.somirk.platform.shared.api.ApiExceptions;" not in text:
        pkg_end = text.find(";") + 1
        text = text[:pkg_end] + "\n\nimport com.somirk.platform.shared.api.ApiExceptions;" + text[pkg_end:]

    def map_kind(msg: str) -> str:
        for key, kind in RULES:
            if key in msg:
                return kind
        return "badRequest"

    def repl_arg(m: re.Match[str]) -> str:
        msg = m.group(1)
        return f"throw ApiExceptions.{map_kind(msg)}({msg})"

    text = re.sub(
        r'throw new IllegalArgumentException\(([^)]+)\);',
        lambda m: f"throw ApiExceptions.{map_kind(m.group(1))}({m.group(1)});",
        text,
    )
    text = re.sub(
        r'throw new IllegalStateException\(([^,)]+)\);',
        lambda m: f"throw ApiExceptions.conflict({m.group(1)});",
        text,
    )
    if text != orig:
        path.write_text(text, encoding="utf-8")
        return True
    return False


if __name__ == "__main__":
    for file in sorted(ROOT.rglob("*.java")):
        path = str(file).replace("\\", "/")
        if any(part in path for part in SKIP_PARTS):
            continue
        if file.name in SKIP_FILES:
            continue
        if migrate(file):
            print(f"migrated {file.relative_to(ROOT)}")
