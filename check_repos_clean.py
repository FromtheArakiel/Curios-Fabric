#!/usr/bin/env python3
"""Run `git status` in the current directory and each version directory."""

import argparse
import ctypes
import os
import subprocess
import sys
from dataclasses import dataclass
from pathlib import Path

EXPECTED: str = "nothing to commit, working tree clean"

GREEN: str = "\033[32m"
RED: str = "\033[31m"
RESET: str = "\033[0m"

DIRS: tuple[Path, ...] = (
    Path("."),
    Path("../1.20.1"),
    Path("../26.1.2"),
    Path("../26.2"),
    Path("../26.3"),
    Path("../compat1.20.1"),
    Path("../compat1.21.1"),
    Path("../compat26.1.2"),
    Path("../compat26.2"),
    Path("../compat26.3")
)


@dataclass(frozen=True)
class Result:
    directory: Path
    label: str
    ok: bool
    detail: str
    reason: str


def enable_ansi() -> bool:
    """Turn on ANSI escape support in the Windows console (no-op elsewhere)."""
    if sys.platform != "win32":
        return True

    kernel32: ctypes.WinDLL = ctypes.windll.kernel32  # type: ignore[attr-defined]
    handle: int = kernel32.GetStdHandle(-11)  # STD_OUTPUT_HANDLE
    mode: ctypes.c_uint32 = ctypes.c_uint32()
    if not kernel32.GetConsoleMode(handle, ctypes.byref(mode)):
        return False
    return bool(kernel32.SetConsoleMode(handle, mode.value | 0x0004))


def paint(text: str, code: str, enabled: bool) -> str:
    return f"{code}{text}{RESET}" if enabled else text


def check(directory: Path, label: str) -> Result:
    if not directory.is_dir():
        return Result(directory, label, False, "", "directory not found")

    completed: subprocess.CompletedProcess[str] = subprocess.run(
        ["git", "status"],
        cwd=directory,
        capture_output=True,
        encoding="utf-8",
        errors="replace",
        env={**os.environ, "LC_ALL": "C", "LANG": "C"},
    )

    output: str = f"{completed.stdout}{completed.stderr}".strip()
    if completed.returncode != 0:
        reason: str = (
            "not a git repository"
            if "not a git repository" in output
            else f"git exited with code {completed.returncode}"
        )
        return Result(directory, label, False, output, reason)
    if EXPECTED not in completed.stdout:
        return Result(directory, label, False, output, "working tree not clean")
    return Result(directory, label, True, "", "clean")


def main() -> int:
    ansi_ok: bool = enable_ansi()

    ap: argparse.ArgumentParser = argparse.ArgumentParser(
        description="Run `git status` in the current directory and each version directory."
    )
    ap.add_argument("--summary", action="store_true",
                    help="Print only the failure list, or 'All working tree is clean'.")
    ap.add_argument("--list", action="store_true",
                    help="Print machine-readable 'FAIL <path>' lines and 'EXIT <code>' only.")
    ap.add_argument("--color", choices=("auto", "always", "never"), default="auto",
                    help="Colorize output (auto: only when stdout is a TTY).")
    args: argparse.Namespace = ap.parse_args()

    color: bool = ansi_ok and (
        args.color == "always" or (args.color == "auto" and sys.stdout.isatty())
    )
    root: Path = Path.cwd().resolve()

    results: list[Result] = []
    directory: Path
    for directory in DIRS:
        results.append(check((root / directory).resolve(), str(directory)))

    failed: list[Result] = []
    result: Result
    for result in results:
        if not result.ok:
            failed.append(result)

    if args.list:
        for result in failed:
            print(f"FAIL {result.directory}")
        print(f"EXIT {1 if failed else 0}")
        return 1 if failed else 0

    if not args.summary:
        print(f"Checking {len(DIRS)} directories\n")
        for result in results:
            status: str = paint("OK", GREEN, color) if result.ok else paint("FAIL", RED, color)
            print(f"[{status}] {result.label}")
            if not result.ok and result.detail:
                line: str
                for line in result.detail.splitlines():
                    print(f"       {line}")
        print(f"\n{len(results)} checked, {len(results) - len(failed)} clean, {len(failed)} failed.")

    if not failed:
        print(paint("All working tree is clean", GREEN, color))
        return 0

    print(paint("Failed:", RED, color))
    for result in failed:
        print(f"  {paint(result.label, RED, color)}  ({result.reason})")
    return 1


if __name__ == "__main__":
    raise SystemExit(main())
