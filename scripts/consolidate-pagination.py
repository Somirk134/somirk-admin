#!/usr/bin/env python3
"""Consolidate pagination types to com.somirk.platform.shared.api.PageResult."""
from __future__ import annotations

from pathlib import Path

ROOT = Path(__file__).resolve().parents[1] / "platform-backend" / "platform-core" / "src" / "main" / "java"

IMPORTS = {
    "com.somirk.platform.core.monitor.model.MonitorPageResult;": "com.somirk.platform.shared.api.PageResult;",
    "com.somirk.platform.core.codegen.model.CodegenPageResult;": "com.somirk.platform.shared.api.PageResult;",
    "com.somirk.platform.core.file.model.FilePageResult;": "com.somirk.platform.shared.api.PageResult;",
    "com.somirk.platform.core.message.model.PageRecordsView;": "com.somirk.platform.shared.api.PageResult;",
}

TYPES = ["MonitorPageResult", "CodegenPageResult", "FilePageResult", "PageRecordsView"]


def transform(content: str) -> str:
    for old, new in IMPORTS.items():
        content = content.replace(f"import {old}", f"import {new}")
    for t in TYPES:
        content = content.replace(t, "PageResult")
    content = content.replace("new PageResult<>(", "PageResult.of(")
    content = content.replace("new PageResult(", "PageResult.of(")
    return content


def main() -> None:
    for path in sorted(ROOT.rglob("*.java")):
        if path.name in {
            "MonitorPageResult.java",
            "CodegenPageResult.java",
            "FilePageResult.java",
            "PageRecordsView.java",
        }:
            continue
        original = path.read_text(encoding="utf-8")
        if not any(t in original for t in TYPES):
            continue
        updated = transform(original)
        if updated != original:
            path.write_text(updated, encoding="utf-8", newline="\n")
            print(path.relative_to(ROOT))


if __name__ == "__main__":
    main()
