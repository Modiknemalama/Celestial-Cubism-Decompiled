#!/usr/bin/env python3
"""Prepare Procyon sources, reusing CFR where it recovers structure and visibility better."""
from __future__ import annotations

import argparse
import re
import shutil
from pathlib import Path

OVERLAYS = (
    "dev/cubism/extended/PlanetMaterials.java",
    "dev/cubism/client/render/PlanetView.java",
    "dev/cubism/cube/MoonOrbit.java",
)
DECLARATION = re.compile(
    r"(?m)^([ \t]*)((?:(?:public|protected|private|abstract|final|sealed|non-sealed|static|strictfp)\s+)*)"
    r"(class|interface|enum|record)\s+([A-Za-z_$][\w$]*)"
)


def fail(message: str) -> None:
    raise SystemExit(f"prepare_procyon_sources: ERROR: {message}")


def replace_once(text: str, old: str, new: str, label: str) -> str:
    count = text.count(old)
    if count != 1:
        fail(f"{label}: expected exactly one match, found {count}")
    return text.replace(old, new, 1)


def propagate_public_modifiers(procyon: Path, cfr: Path) -> int:
    """Restore public modifiers omitted by Procyon but present in CFR output.

    Only declarations with one unambiguous counterpart (same kind and name)
    in CFR are changed. Conflicting explicit private/protected modifiers abort.
    """
    repaired = 0
    for target in procyon.rglob("*.java"):
        relative = target.relative_to(procyon)
        reference = cfr / relative
        if not reference.is_file():
            continue

        source = target.read_text(encoding="utf-8")
        reference_text = reference.read_text(encoding="utf-8")
        source_decls = list(DECLARATION.finditer(source))
        reference_decls = list(DECLARATION.finditer(reference_text))
        lookup: dict[tuple[str, str], list[re.Match[str]]] = {}
        for match in reference_decls:
            lookup.setdefault((match.group(3), match.group(4)), []).append(match)

        edits: list[tuple[int, int, str]] = []
        for match in source_decls:
            matches = lookup.get((match.group(3), match.group(4)), [])
            if len(matches) != 1:
                continue
            reference_mods = matches[0].group(2).split()
            source_mods = match.group(2).split()
            if "public" not in reference_mods or "public" in source_mods:
                continue
            if "private" in source_mods or "protected" in source_mods:
                fail(f"conflicting access modifiers for {relative}:{match.group(4)}")
            replacement = (
                match.group(1) + "public " + match.group(2)
                + match.group(3) + " " + match.group(4)
            )
            edits.append((match.start(), match.end(), replacement))

        for start, end, replacement in reversed(edits):
            source = source[:start] + replacement + source[end:]
        if edits:
            target.write_text(source, encoding="utf-8")
            repaired += len(edits)
    return repaired


def fix_moon_orbit(root: Path) -> None:
    path = root / "dev/cubism/cube/MoonOrbit.java"
    text = path.read_text(encoding="utf-8")

    old_factory = (
        'private static final SavedData.Factory<MoonOrbit> FACTORY = new SavedData.Factory('
        '() -> new MoonOrbit(Clock.DEFAULT), '
        '(compoundTag, provider) -> new MoonOrbit(new Clock(compoundTag.getLong("anchor_tick"), '
        'compoundTag.getDouble("phase_ticks"), compoundTag.contains("speed") '
        '? Math.clamp(compoundTag.getDouble("speed"), 0.0, 16.0) : 1.0)), '
        'DataFixTypes.SAVED_DATA_COMMAND_STORAGE);'
    )
    new_factory = """private static final SavedData.Factory<MoonOrbit> FACTORY = new SavedData.Factory<>(
            () -> new MoonOrbit(Clock.DEFAULT),
            (CompoundTag compoundTag, HolderLookup.Provider provider) -> new MoonOrbit(new Clock(
                    compoundTag.getLong("anchor_tick"),
                    compoundTag.getDouble("phase_ticks"),
                    compoundTag.contains("speed")
                            ? Math.clamp(compoundTag.getDouble("speed"), 0.0, 16.0)
                            : 1.0
            )),
            DataFixTypes.SAVED_DATA_COMMAND_STORAGE
    );"""
    text = replace_once(text, old_factory, new_factory, "MoonOrbit SavedData.Factory generic types")

    text = replace_once(
        text,
        "import net.neoforged.neoforge.common.NeoForge;",
        "import net.neoforged.neoforge.common.NeoForge;\n"
        "import net.neoforged.neoforge.event.RegisterCommandsEvent;\n"
        "import net.neoforged.neoforge.event.server.ServerStartedEvent;",
        "MoonOrbit event imports",
    )
    text = replace_once(
        text,
        "NeoForge.EVENT_BUS.addListener(serverStartedEvent -> {",
        "NeoForge.EVENT_BUS.addListener((ServerStartedEvent serverStartedEvent) -> {",
        "MoonOrbit ServerStartedEvent listener type",
    )
    text = replace_once(
        text,
        "NeoForge.EVENT_BUS.addListener(registerCommandsEvent -> {",
        "NeoForge.EVENT_BUS.addListener((RegisterCommandsEvent registerCommandsEvent) -> {",
        "MoonOrbit RegisterCommandsEvent listener type",
    )
    text = replace_once(
        text,
        "requires(commandSourceStack -> commandSourceStack.hasPermission(2))",
        "requires((CommandSourceStack commandSourceStack) -> commandSourceStack.hasPermission(2))",
        "MoonOrbit command source predicate type",
    )
    path.write_text(text, encoding="utf-8")


def main() -> None:
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("procyon_root", nargs="?", type=Path, default=Path("procyon-source"))
    parser.add_argument("cfr_root", nargs="?", type=Path, default=Path("cfr-source"))
    args = parser.parse_args()
    procyon, cfr = args.procyon_root.resolve(), args.cfr_root.resolve()
    if not procyon.is_dir() or not cfr.is_dir():
        fail(f"expected output directories; Procyon={procyon}, CFR={cfr}")

    for name in OVERLAYS:
        relative = Path(name)
        source, target = cfr / relative, procyon / relative
        if not source.is_file() or not target.is_file():
            fail(f"missing source for overlay: {name}")
        shutil.copy2(source, target)

    fix_moon_orbit(procyon)
    visibility_fixes = propagate_public_modifiers(procyon, cfr)
    count = len(list(procyon.rglob("*.java")))
    if count != 236:
        fail(f"expected 236 Java files after preparation, found {count}")
    print(f"Prepared Procyon/CFR hybrid source tree: {count} Java files")
    print("CFR file overlays: " + ", ".join(OVERLAYS))
    print(f"Restored {visibility_fixes} public class/record modifiers from CFR declarations")
    print("Manual repair: MoonOrbit SavedData.Factory and NeoForge event/predicate types")


if __name__ == "__main__":
    main()
