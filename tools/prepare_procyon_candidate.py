#!/usr/bin/env python3
"""Prepare a Procyon-first candidate with only its three syntax-broken files replaced by CFR."""
from __future__ import annotations

import argparse
import re
import shutil
from pathlib import Path

CFR_OVERLAYS = (
    "dev/cubism/extended/PlanetMaterials.java",
    "dev/cubism/client/render/PlanetView.java",
    "dev/cubism/cube/MoonOrbit.java",
)
DECLARATION = re.compile(
    r"(?m)^([ \t]*)((?:(?:public|protected|private|abstract|final|sealed|non-sealed|static|strictfp)\s+)*)"
    r"(class|interface|enum|record)\s+([A-Za-z_$][\w$]*)"
)


def fail(message: str) -> None:
    raise SystemExit(f"prepare_procyon_candidate: ERROR: {message}")


def restore_public_modifiers(procyon: Path, cfr: Path) -> int:
    restored = 0
    for target in procyon.rglob("*.java"):
        relative = target.relative_to(procyon)
        reference = cfr / relative
        if not reference.is_file():
            continue

        source = target.read_text(encoding="utf-8")
        reference_source = reference.read_text(encoding="utf-8")
        reference_declarations: dict[tuple[str, str], list[re.Match[str]]] = {}
        for match in DECLARATION.finditer(reference_source):
            reference_declarations.setdefault((match.group(3), match.group(4)), []).append(match)

        edits: list[tuple[int, int, str]] = []
        for match in DECLARATION.finditer(source):
            matches = reference_declarations.get((match.group(3), match.group(4)), [])
            if len(matches) != 1:
                continue
            reference_modifiers = matches[0].group(2).split()
            current_modifiers = match.group(2).split()
            if "public" not in reference_modifiers or "public" in current_modifiers:
                continue
            if "private" in current_modifiers or "protected" in current_modifiers:
                fail(f"conflicting access modifiers in {relative}:{match.group(4)}")
            replacement = (
                match.group(1) + "public " + match.group(2)
                + match.group(3) + " " + match.group(4)
            )
            edits.append((match.start(), match.end(), replacement))

        for start, end, replacement in reversed(edits):
            source = source[:start] + replacement + source[end:]
        if edits:
            target.write_text(source, encoding="utf-8")
            restored += len(edits)
    return restored


def main() -> None:
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("procyon_root", nargs="?", type=Path, default=Path("procyon-source"))
    parser.add_argument("cfr_root", nargs="?", type=Path, default=Path("cfr-source"))
    parser.add_argument("output_root", nargs="?", type=Path, default=Path("procyon-candidate"))
    args = parser.parse_args()
    procyon, cfr, output = (
        args.procyon_root.resolve(), args.cfr_root.resolve(), args.output_root.resolve()
    )
    if not procyon.is_dir() or not cfr.is_dir():
        fail(f"input directories must exist; Procyon={procyon}, CFR={cfr}")
    if output.exists():
        shutil.rmtree(output)
    shutil.copytree(procyon, output)

    for item in CFR_OVERLAYS:
        relative = Path(item)
        source, target = cfr / relative, output / relative
        if not source.is_file() or not target.is_file():
            fail(f"missing CFR overlay: {item}")
        shutil.copy2(source, target)

    restored = restore_public_modifiers(output, cfr)
    count = len(list(output.rglob("*.java")))
    if count != 236:
        fail(f"expected 236 Java files, found {count}")

    print(f"Prepared Procyon-first candidate: {count} Java files")
    print("CFR syntax overlays:")
    for item in CFR_OVERLAYS:
        print(f"  - {item}")
    print(f"Restored {restored} public class/record modifiers from CFR")
    print("No game logic was manually changed.")


if __name__ == "__main__":
    main()
