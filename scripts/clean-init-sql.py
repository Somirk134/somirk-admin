#!/usr/bin/env python3
"""Clean Navicat dump: keep DDL + essential seed data only."""
from __future__ import annotations

import re
from pathlib import Path

ROOT = Path(__file__).resolve().parents[1]
SQL_PATH = ROOT / "platform-backend/platform-boot/src/main/resources/database/somirk-system.sql"

SEED_TABLES = {
    "sys_config",
    "sys_config_group",
    "sys_dept",
    "sys_dict_data",
    "sys_dict_type",
    "sys_file_config",
    "sys_job",
    "sys_navigation",
    "sys_permission",
    "sys_role",
    "sys_role_permission",
    "sys_user",
    "sys_user_role",
}
SKIP_TABLES = {"flyway_schema_history"}

SECURITY_JSON = (
    '{"encryptEnabled":false,"encryptScope":"partial","encryptPublicKey":"",'
    '"encryptPrivateKey":"","disableDevtool":false,"tokenName":"Authorization",'
    '"tokenTimeout":86400,"tokenActiveTimeout":86400,"tokenIsConcurrent":true,'
    '"tokenIsShare":true,"tokenStyle":"uuid","tokenIsLog":false,'
    '"tokenIsReadHeader":true,"tokenIsPrint":false,"sessionTimeout":86400,'
    '"concurrentLogin":true}'
)


def extract_table_name(block: str) -> str | None:
    match = re.search(r"-- Table structure for `([^`]+)`", block)
    return match.group(1) if match else None


def extract_ddl(block: str) -> str | None:
    match = re.search(r"(DROP TABLE IF EXISTS.*?;)\s*\n(CREATE TABLE.*?;)", block, re.S)
    if not match:
        return None
    return f"{match.group(1)}\n{match.group(2)}"


def filter_inserts(table: str, lines: list[str]) -> list[str]:
    if table == "sys_user":
        return [line for line in lines if "'admin'" in line or "'0190f6c4-6200-7000-8000-000000000101'" in line]
    if table == "sys_user_role":
        return [line for line in lines if "'0190f6c4-6200-7000-8000-000000000101'" in line]
    if table == "sys_role_permission":
        return [line for line in lines if "'0190f6c4-6200-7000-8000-000000000401'" in line]
    return lines


def extract_inserts(block: str, table: str) -> list[str]:
    lines = [line for line in block.splitlines() if line.strip().startswith("INSERT INTO")]
    return filter_inserts(table, lines)


def main() -> None:
    text = SQL_PATH.read_text(encoding="utf-8")
    blocks = re.split(r"\n-- ----------------------------\n", text)
    out: list[str] = [
        "-- Somirk Admin 数据库初始化脚本（表结构 + 必要种子数据）",
        "-- 适用：MySQL 8.0+",
        "-- 默认管理员：admin / Somirk@2026",
        "",
        "SET NAMES utf8mb4;",
        "SET FOREIGN_KEY_CHECKS = 0;",
        "",
    ]

    for block in blocks[1:]:
        table = extract_table_name(block)
        if not table or table in SKIP_TABLES:
            continue
        ddl = extract_ddl(block)
        if not ddl:
            continue

        out.extend(
            [
                "-- ----------------------------",
                f"-- Table structure for {table}",
                "-- ----------------------------",
                ddl,
                "",
            ]
        )

        if table in SEED_TABLES:
            inserts = extract_inserts(block, table)
            if inserts:
                out.extend(
                    [
                        "-- ----------------------------",
                        f"-- Records of {table}",
                        "-- ----------------------------",
                        *inserts,
                        "",
                    ]
                )

    out.append("SET FOREIGN_KEY_CHECKS = 1;")
    out.append("")
    result = "\n".join(out)

    result = result.replace('"watermarkEnabled":true', '"watermarkEnabled":false')
    result = re.sub(
        r"INSERT INTO `sys_config_group`\s*\nVALUES \('security', '安全配置',.*?\);",
        "INSERT INTO `sys_config_group`\n"
        f"VALUES ('security', '安全配置', '{SECURITY_JSON}', '2026-07-20 19:45:55.485');",
        result,
        count=1,
        flags=re.S,
    )

    SQL_PATH.write_text(result, encoding="utf-8")
    print(f"written: {SQL_PATH}")
    print(f"lines: {len(result.splitlines())}")
    print(f"inserts: {len(re.findall(r'^INSERT INTO', result, re.M))}")


if __name__ == "__main__":
    main()
