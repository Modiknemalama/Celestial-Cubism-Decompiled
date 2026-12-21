#!/usr/bin/env python3
"""Prepare a JADX source tree with three targeted decompiler fallbacks."""
from __future__ import annotations

import argparse
import shutil
from pathlib import Path


OVERLAYS = (
    ("vineflower", "dev/cubism/debug/StructureAudit.java"),
    ("vineflower", "dev/cubism/worldgen/VanillaHeights.java"),
    ("cfr", "dev/cubism/debug/LoadTrace.java"),
)


def fail(message: str) -> None:
    raise SystemExit(f"prepare_jadx_sources: ERROR: {message}")


def replace_once(source: str, old: str, new: str, label: str) -> str:
    count = source.count(old)
    if count != 1:
        fail(f"{label}: expected exactly one occurrence, found {count}")
    return source.replace(old, new, 1)


def repair_structure_audit(path: Path) -> None:
    source = path.read_text(encoding="utf-8")
    replacements = (
        (
            "      ArrayList var1 = new ArrayList();",
            "      ArrayList<String> var1 = new ArrayList<>();",
            "report details list",
        ),
        (
            "      TreeMap var2 = new TreeMap();",
            "      TreeMap<String, Integer> var2 = new TreeMap<>();",
            "whole-piece counts",
        ),
        (
            "      TreeMap var3 = new TreeMap();",
            "      TreeMap<String, int[]> var3 = new TreeMap<>();",
            "per-structure counters",
        ),
        (
            "      TreeMap var4 = new TreeMap();",
            "      TreeMap<String, TreeMap<String, Integer>> var4 = new TreeMap<>();",
            "refused-piece detail counts",
        ),
        (
            "      ArrayList var20 = new ArrayList();",
            "      ArrayList<String> var20 = new ArrayList<>();",
            "summary lines",
        ),
        (
            "      TreeMap var22 = new TreeMap();",
            "      TreeMap<String, Integer> var22 = new TreeMap<>();",
            "missing-chunk structure counts",
        ),
        (
            "      ArrayList var24 = new ArrayList();",
            "      ArrayList<String> var24 = new ArrayList<>();",
            "missing-chunk detail lines",
        ),
        (
            "         ArrayList var14 = new ArrayList();",
            "         ArrayList<String> var14 = new ArrayList<>();",
            "missing chunk coordinates",
        ),
        (
            "      for (Entry var21 : var3.entrySet()) {",
            "      for (Entry<String, int[]> var21 : var3.entrySet()) {",
            "typed structure counter entry",
        ),
        (
            "         Map var29 = (Map)var4.get(var25);",
            "         TreeMap<String, Integer> var29 = var4.get(var25);",
            "typed refused-piece map",
        ),
    )
    for old, new, label in replacements:
        source = replace_once(source, old, new, label)

    if "private record Drawing(StructureAudit.Piece piece, SeamFold.@Nullable Fold fold)" not in source:
        fail("StructureAudit overlay is not the expected Vineflower source")
    path.write_text(source, encoding="utf-8")


def main() -> None:
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("jadx_root", nargs="?", type=Path, default=Path("jadx-source"))
    parser.add_argument("cfr_root", nargs="?", type=Path, default=Path("cfr-source"))
    parser.add_argument("vineflower_root", nargs="?", type=Path, default=Path("vineflower-source"))
    args = parser.parse_args()

    roots = {
        "jadx": args.jadx_root.resolve(),
        "cfr": args.cfr_root.resolve(),
        "vineflower": args.vineflower_root.resolve(),
    }
    for name, root in roots.items():
        if not root.is_dir():
            fail(f"missing {name} source directory: {root}")

    for source_name, relative_name in OVERLAYS:
        relative = Path(relative_name)
        source = roots[source_name] / relative
        target = roots["jadx"] / relative
        if not source.is_file() or not target.is_file():
            fail(f"missing {source_name} overlay or JADX target: {relative_name}")
        shutil.copy2(source, target)

    repair_structure_audit(roots["jadx"] / "dev/cubism/debug/StructureAudit.java")

    count = len(list(roots["jadx"].rglob("*.java")))
    if count != 236:
        fail(f"expected 236 Java files after overlays, found {count}")

    print(f"Prepared JADX-first hybrid source tree: {count} Java files")
    print("Vineflower overlays:")
    print("  - dev/cubism/debug/StructureAudit.java (generic collection types restored)")
    print("  - dev/cubism/worldgen/VanillaHeights.java (Java 21 pattern-switch reconstruction)")
    print("CFR overlay:")
    print("  - dev/cubism/debug/LoadTrace.java (watchdog method/control flow)")
    print("No changes were made to the raw Vineflower baseline or original JAR.")


if __name__ == "__main__":
    main()
