#!/usr/bin/env python3
"""Strip manual ApiResponse wrapping from controllers; ResponseBodyAdvice handles it."""
from __future__ import annotations

import re
from pathlib import Path

ROOT = Path(__file__).resolve().parents[1]
CONTROLLER_ROOT = ROOT / "platform-backend/platform-core/src/main/java"

SKIP_FILES = set()


def unwrap_generics(text: str) -> str:
    """ApiResponse<...> -> inner type (handles one level of nesting)."""
    while True:
        match = re.search(r"ApiResponse<", text)
        if not match:
            return text
        start = match.end()
        depth = 1
        i = start
        while i < len(text) and depth > 0:
            if text[i] == "<":
                depth += 1
            elif text[i] == ">":
                depth -= 1
            i += 1
        inner = text[start : i - 1]
        text = text[: match.start()] + inner + text[i:]
    return text


def process_file(path: Path) -> bool:
    if path.name in SKIP_FILES:
        return False
    content = path.read_text(encoding="utf-8")
    original = content

    # return ApiResponse.ok(null, TraceId.current());
    content = re.sub(
        r"return\s+ApiResponses\.ok\(\s*null\s*\)\s*;",
        "",
        content,
    )
    content = re.sub(
        r"return\s+ApiResponse\.ok\(\s*null\s*,\s*TraceId\.current\(\)\s*\)\s*;",
        "",
        content,
    )

    # return ApiResponses.ok(expr);
    content = re.sub(
        r"return\s+ApiResponses\.ok\((.+?)\)\s*;",
        r"return \1;",
        content,
        flags=re.DOTALL,
    )

    # return ApiResponse.ok(expr, TraceId.current());
    content = re.sub(
        r"return\s+ApiResponse\.ok\((.+?),\s*TraceId\.current\(\)\s*\)\s*;",
        r"return \1;",
        content,
        flags=re.DOTALL,
    )

    # ApiResponse<Void> -> void in method signatures
    content = re.sub(
        r"(\n\s+)ApiResponse<Void>(\s+\w+\()",
        r"\1void\2",
        content,
    )

    # Other ApiResponse<T> return types
    def replace_return_type(m: re.Match) -> str:
        prefix = m.group(1)
        inner = m.group(2)
        suffix = m.group(3)
        if inner.strip() == "Void":
            return f"{prefix}void{suffix}"
        return f"{prefix}{inner}{suffix}"

    content = re.sub(
        r"(\n\s+)ApiResponse<((?:[^<>]|<[^<>]*>)+)>(\s+\w+\()",
        replace_return_type,
        content,
    )

    # Remove unused imports
    if "ApiResponse" not in content.replace("import com.somirk.platform.shared.api.ApiResponse;", ""):
        content = content.replace("import com.somirk.platform.shared.api.ApiResponse;\n", "")
    if "ApiResponses" not in content.replace("import com.somirk.platform.shared.api.ApiResponses;\n", ""):
        content = content.replace("import com.somirk.platform.shared.api.ApiResponses;\n", "")
    if "TraceId.current" not in content:
        content = content.replace("import com.somirk.platform.shared.api.TraceId;\n", "")

    # Clean empty void methods that only had return null
    content = re.sub(
        r"(\{\s*\n)(\s+)(\})\s*$",
        r"\1\2return null;\n\2\3",
        content,
        flags=re.MULTILINE,
    )

    if content != original:
        path.write_text(content, encoding="utf-8")
        return True
    return False


def main() -> None:
    changed = []
    for path in sorted(CONTROLLER_ROOT.rglob("*Controller.java")):
        if process_file(path):
            changed.append(path.relative_to(ROOT))
    print(f"Updated {len(changed)} controllers")
    for p in changed:
        print(f"  {p}")


if __name__ == "__main__":
    main()
