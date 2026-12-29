#!/usr/bin/env python3
"""Sync CHANGELOG-COMPAT.md and CHANGELOG-CORE.md into version directories."""

import argparse
import hashlib
import os
import shutil
import sys
from pathlib import Path

SRC_FILES: tuple[Path, ...] = (
    Path("CHANGELOG-COMPAT.md"),
    Path("CHANGELOG-CORE.md"),
)

TARGET_DIRS: tuple[Path, ...] = (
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


def sha256_of(path: Path) -> str:
    with path.open("rb") as f:
        return hashlib.file_digest(f, "sha256").hexdigest()


def main() -> int:
    ap: argparse.ArgumentParser = argparse.ArgumentParser(
        description="Sync CHANGELOG files into version directories."
    )
    ap.add_argument("--dry-run", action="store_true", help="Print actions without changing files.")
    ap.add_argument("--no-mkdir", action="store_true", help="Do not create missing target directories.")
    ap.add_argument("--base", type=Path, default=Path.cwd(), help="Base directory (default: cwd).")
    args: argparse.Namespace = ap.parse_args()

    root: Path = args.base.resolve()

    def show(p: Path) -> str:
        try:
            return os.path.relpath(p, root.parent)
        except ValueError:
            return str(p)

    srcs: list[tuple[Path, str]] = []
    src_name: Path
    for src_name in SRC_FILES:
        src_path: Path = root / src_name
        if not src_path.is_file():
            print(f"[ERROR] Source file not found: {src_path}", file=sys.stderr)
            return 1
        srcs.append((src_path, sha256_of(src_path)))

    print("Source checksums:")
    digest: str
    for src_path, digest in srcs:
        print(f"  {src_path.name:24} {digest}")
    print()

    added: int = 0
    replaced: int = 0
    skipped: int = 0

    rel: Path
    for rel in TARGET_DIRS:
        dst_dir: Path = (root / rel).resolve()

        if not dst_dir.is_dir():
            if args.no_mkdir:
                print(f"[SKIP] Directory not found: {dst_dir}")
                continue
            if args.dry_run:
                print(f"[DRY-RUN] Create directory: {show(dst_dir)}")
            else:
                dst_dir.mkdir(parents=True, exist_ok=True)
                print(f"[CREATE] Directory: {show(dst_dir)}")

        src: Path
        src_digest: str
        for src, src_digest in srcs:
            dst: Path = dst_dir / src.name
            label: str = show(dst)

            if dst.exists():
                try:
                    dst_digest: str = sha256_of(dst)
                except OSError as e:
                    print(f"[FAIL] Cannot read {label}: {e}", file=sys.stderr)
                    continue

                if dst_digest == src_digest:
                    skipped += 1
                    print(f"[SAME] {label}")
                    continue

                replaced += 1
                if args.dry_run:
                    print(f"[REPLACE] {label}  (checksum mismatch, dry-run)")
                    continue
                try:
                    dst.unlink()
                    shutil.copy2(src, dst)
                except OSError as e:
                    print(f"[FAIL] Cannot replace {label}: {e}", file=sys.stderr)
                    replaced -= 1
                    continue
                print(f"[REPLACE] {label}  (checksum mismatch)")

            else:
                added += 1
                if args.dry_run:
                    print(f"[ADD] {label}  (dry-run)")
                    continue
                try:
                    shutil.copy2(src, dst)
                except OSError as e:
                    print(f"[FAIL] Cannot copy to {label}: {e}", file=sys.stderr)
                    added -= 1
                    continue
                print(f"[ADD] {label}")

    print()
    if args.dry_run:
        print(f"Dry-run: {added} to add, {replaced} to replace, {skipped} unchanged.")
    else:
        print(f"Done: {added} added, {replaced} replaced, {skipped} unchanged.")
    return 0


if __name__ == "__main__":
    raise SystemExit(main())
