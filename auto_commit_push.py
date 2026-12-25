#!/usr/bin/env python3
"""Commit and push every directory reported dirty by check_repos_clean.py."""

import argparse
import ctypes
import os
import subprocess
import sys
from dataclasses import dataclass
from pathlib import Path

CHECKER_NAME: str = "check_repos_clean.py"
DEFAULT_MESSAGE: str = "update"

GREEN: str = "\033[32m"
RED: str = "\033[31m"
RESET: str = "\033[0m"


@dataclass(frozen=True)
class FixResult:
    directory: Path
    ok: bool
    failed_step: str
    detail: str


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


def build_steps(message: str) -> tuple[tuple[str, ...], ...]:
    """Return the git commands to run for one directory."""
    return (
        ("git", "add", "."),
        ("git", "commit", "-m", message),
        ("git", "push"),
    )


def run_step(step: tuple[str, ...], cwd: Path) -> subprocess.CompletedProcess[str]:
    return subprocess.run(
        list(step),
        cwd=cwd,
        capture_output=True,
        encoding="utf-8",
        errors="replace",
        env={**os.environ, "LC_ALL": "C", "LANG": "C"},
    )


def collect_failed(checker: Path, base: Path) -> list[Path]:
    """Run the checker with --list and parse its 'FAIL <path>' lines."""
    completed: subprocess.CompletedProcess[str] = subprocess.run(
        [sys.executable, str(checker), "--list"],
        cwd=base,
        capture_output=True,
        encoding="utf-8",
        errors="replace",
    )
    if "EXIT " not in completed.stdout:
        print(f"[ERROR] Cannot read checker output:\n{completed.stdout}{completed.stderr}",
              file=sys.stderr)
        raise SystemExit(2)

    failed: list[Path] = []
    line: str
    for line in completed.stdout.splitlines():
        line = line.strip()
        if line.startswith("FAIL "):
            failed.append(Path(line[5:]))
    return failed


def fix_one(directory: Path, message: str, color: bool, dry_run: bool) -> FixResult:
    """Run the git steps in order; stop at the first failure."""
    if not directory.is_dir():
        print(f"  [{paint('FAIL', RED, color)}] directory not found")
        return FixResult(directory, False, "directory not found", "")

    step: tuple[str, ...]
    for step in build_steps(message):
        name: str = " ".join(step)
        if dry_run:
            print(f"  [DRY-RUN] {name}")
            continue

        try:
            completed: subprocess.CompletedProcess[str] = run_step(step, directory)
        except OSError as exc:
            print(f"  [{paint('FAIL', RED, color)}] {name}")
            print(f"         {exc}")
            return FixResult(directory, False, name, str(exc))

        if completed.returncode != 0:
            print(f"  [{paint('FAIL', RED, color)}] {name}")
            detail: str = f"{completed.stdout}{completed.stderr}".strip()
            line: str
            for line in detail.splitlines():
                print(f"         {line}")
            return FixResult(directory, False, name, detail)

        print(f"  [{paint('OK', GREEN, color)}] {name}")
    return FixResult(directory, True, "", "")


def main() -> int:
    ansi_ok: bool = enable_ansi()

    ap: argparse.ArgumentParser = argparse.ArgumentParser(
        description="Commit and push every directory reported dirty by check_repos_clean.py."
    )
    ap.add_argument("-m", "--message", type=str, default=DEFAULT_MESSAGE,
                    help=f"Commit message for every directory (default: {DEFAULT_MESSAGE!r}).")
    ap.add_argument("--checker", type=Path, default=Path(__file__).with_name(CHECKER_NAME),
                    help=f"Path to {CHECKER_NAME} (default: next to this script).")
    ap.add_argument("--base", type=Path, default=Path.cwd(),
                    help="Directory the checker runs in (default: cwd).")
    ap.add_argument("--dry-run", action="store_true",
                    help="Print the git commands without running them.")
    ap.add_argument("--color", choices=("auto", "always", "never"), default="auto",
                    help="Colorize output (auto: only when stdout is a TTY).")
    args: argparse.Namespace = ap.parse_args()

    color: bool = ansi_ok and (
        args.color == "always" or (args.color == "auto" and sys.stdout.isatty())
    )
    checker: Path = args.checker.resolve()
    base: Path = args.base.resolve()

    failed_dirs: list[Path] = collect_failed(checker, base)
    if not failed_dirs:
        print(paint("Nothing to do: all working trees are clean", GREEN, color))
        return 0

    print(f"{len(failed_dirs)} directories to fix\n")

    results: list[FixResult] = []
    index: int
    directory: Path
    for index, directory in enumerate(failed_dirs, start=1):
        print(f"[{index}/{len(failed_dirs)}] {directory}")
        results.append(fix_one(directory, args.message, color, args.dry_run))
        print()

    failed: list[FixResult] = []
    result: FixResult
    for result in results:
        if not result.ok:
            failed.append(result)

    print(f"{len(results) - len(failed)} fixed, {len(failed)} failed.")
    if failed:
        print(paint("Failed:", RED, color))
        for result in failed:
            print(f"  {paint(str(result.directory), RED, color)}  ({result.failed_step})")
    return 1 if failed else 0


if __name__ == "__main__":
    raise SystemExit(main())
