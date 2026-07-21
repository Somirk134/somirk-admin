#!/usr/bin/env python3
"""Build clean somirk-system.sql from Flyway migrations in git HEAD."""
from __future__ import annotations

import re
import subprocess
from pathlib import Path

ROOT = Path(__file__).resolve().parents[1]
OUT = ROOT / "platform-backend/platform-boot/src/main/resources/database/somirk-system.sql"
MIGRATION_DIR = "platform-backend/platform-boot/src/main/resources/db/migration"


def git_file(path: str) -> str:
    return subprocess.check_output(["git", "show", f"HEAD:{path}"], cwd=ROOT, text=True, encoding="utf-8")


def list_migrations() -> list[str]:
    out = subprocess.check_output(
        ["git", "ls-tree", "-r", "HEAD", "--name-only", MIGRATION_DIR],
        cwd=ROOT,
        text=True,
        encoding="utf-8",
    )
    files = [line.strip() for line in out.splitlines() if line.strip().endswith(".sql")]
    files.sort(key=lambda p: int(re.search(r"/V(\d+)__", p).group(1)))
    return files


LOG_TABLES = (
    "sys_oper_log",
    "sys_login_log",
    "sys_job_log",
    "sys_api_access_log",
    "sys_sms_log",
    "sys_notice_send_log",
    "sys_pay_order",
)


def remove_multiline_inserts(sql: str, table: str) -> str:
    lines = sql.splitlines(keepends=True)
    out: list[str] = []
    skipping = False
    prefix = f"INSERT IGNORE INTO {table}"
    for line in lines:
        if not skipping and prefix in line:
            skipping = True
            continue
        if skipping:
            if line.rstrip().endswith(";"):
                skipping = False
            continue
        out.append(line)
    return "".join(out)


def strip_table_inserts(sql: str, table: str) -> str:
    return remove_multiline_inserts(sql, table)


def strip_demo_chat(sql: str) -> str:
    for table in (
        "chat_group",
        "chat_group_member",
        "chat_group_message",
        "chat_message",
        "sys_notice",
        "sys_notice_send_log",
        "sys_notice_user",
    ):
        sql = remove_multiline_inserts(sql, table)
    return sql


def strip_demo_files(sql: str) -> str:
    return remove_multiline_inserts(sql, "sys_file")


def strip_job_logs(sql: str) -> str:
    return strip_table_inserts(sql, "sys_job_log")


def strip_runtime_logs(sql: str) -> str:
    for table in LOG_TABLES:
        sql = strip_table_inserts(sql, table)
    # remove section comments for sample logs
    sql = re.sub(r"-- 示例操作日志.*?\n", "", sql)
    sql = re.sub(r"-- 示例登录日志.*?\n", "", sql)
    return sql


def strip_demo_server(sql: str) -> str:
    return strip_table_inserts(sql, "sys_server")


def strip_extra_users(sql: str) -> str:
    # keep admin only in explicit user inserts
    def repl(match: re.Match[str]) -> str:
        block = match.group(0)
        if "'admin'" in block or "'0190f6c4-6200-7000-8000-000000000101'" in block:
            lines = [line for line in block.splitlines() if "'admin'" in line or line.strip().endswith("(") or "INSERT" in line]
            # simpler: only keep admin row lines
            kept = []
            for line in block.splitlines():
                if line.strip().startswith("(") and "'0190f6c4-6200-7000-8000-000000000101'" in line:
                    kept.append(line)
                elif "INSERT" in line:
                    kept.append(line)
            if kept:
                return "\n".join(kept).rstrip().rstrip(",") + ";"
        return ""

    sql = re.sub(r"INSERT IGNORE INTO sys_user\b[^;]*;", repl, sql, flags=re.S | re.I)
    return sql


def main() -> None:
    parts = [
        "-- Somirk Admin 数据库初始化脚本（表结构 + 必要种子数据）",
        "-- 来源：合并 Flyway V1–V14 迁移，已剔除日志/演示聊天/演示文件等运行时数据",
        "-- 适用：MySQL 8.0+",
        "-- 默认管理员：admin / Somirk@2026",
        "",
        "SET NAMES utf8mb4;",
        "SET FOREIGN_KEY_CHECKS = 0;",
        "",
    ]

    for path in list_migrations():
        content = git_file(path)
        parts.append(f"-- ===== {Path(path).name} =====")
        parts.append(content.strip())
        parts.append("")

    sql = "\n".join(parts)
    sql = strip_demo_chat(sql)
    sql = strip_demo_files(sql)
    sql = strip_job_logs(sql)
    sql = strip_runtime_logs(sql)
    sql = strip_demo_server(sql)

    # remove duplicate demo users from V6 if present
    sql = re.sub(
        r"INSERT IGNORE INTO sys_user \(.*?\) VALUES\s*\('0190f6c4-6200-7000-8000-000000000102'.*?\);",
        "",
        sql,
        flags=re.S,
    )
    sql = re.sub(
        r"INSERT IGNORE INTO sys_user \(.*?\) VALUES\s*\('0190f6c4-6200-7000-8000-000000000103'.*?\);",
        "",
        sql,
        flags=re.S,
    )

    sql += "\nSET FOREIGN_KEY_CHECKS = 1;\n"

    # collapse excessive blank lines
    sql = re.sub(r"\n{3,}", "\n\n", sql)

    OUT.write_text(sql, encoding="utf-8")
    print(f"written {OUT}")
    print(f"lines: {len(sql.splitlines())}")
    print(f"insert statements: {len(re.findall(r'INSERT', sql, re.I))}")


if __name__ == "__main__":
    main()
