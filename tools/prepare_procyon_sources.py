#!/usr/bin/env python3
"""Prepare a Procyon-first source tree with targeted CFR/Vineflower corrections."""
from __future__ import annotations

import argparse
import re
import shutil
from pathlib import Path

CFR_OVERLAYS = (
    "dev/cubism/extended/PlanetMaterials.java",
    "dev/cubism/client/render/PlanetView.java",
    "dev/cubism/cube/MoonOrbit.java",
    "dev/cubism/cube/CelestialWorlds.java",
    "dev/cubism/debug/StructureAudit.java",
)

VINEFLOWER_OVERLAYS = (
    "dev/cubism/cube/PlanetDefinition.java",
    "dev/cubism/cube/PlanetTerrain.java",
    "dev/cubism/cube/SeamLayout.java",
    "dev/cubism/mixin/worldgen/ChunkGeneratorAccessor.java",
    "dev/cubism/mixin/block/BlockUpdateHoldMixin.java",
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


def overlay_files(target_root: Path, source_root: Path, paths: tuple[str, ...], name: str) -> None:
    for item in paths:
        relative = Path(item)
        source, target = source_root / relative, target_root / relative
        if not source.is_file() or not target.is_file():
            fail(f"missing {name} overlay source/target for {item}")
        target.parent.mkdir(parents=True, exist_ok=True)
        shutil.copy2(source, target)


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


def fix_planet_definition(root: Path) -> None:
    path = root / "dev/cubism/cube/PlanetDefinition.java"
    text = path.read_text(encoding="utf-8")
    text = replace_once(
        text,
        "public static final Codec<PlanetDefinition.Rings> CODEC = RecordCodecBuilder.create(",
        "public static final Codec<PlanetDefinition.Rings> CODEC = RecordCodecBuilder.<PlanetDefinition.Rings>create(",
        "PlanetDefinition.Rings codec owner type",
    )
    path.write_text(text, encoding="utf-8")


def fix_structure_audit(root: Path) -> None:
    path = root / "dev/cubism/debug/StructureAudit.java"
    text = path.read_text(encoding="utf-8")
    text = replace_once(
        text,
        "@Nullable SeamFold.Fold fold",
        "SeamFold.@Nullable Fold fold",
        "StructureAudit nested Fold type-use annotation",
    )
    path.write_text(text, encoding="utf-8")


def main() -> None:
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("procyon_root", nargs="?", type=Path, default=Path("procyon-source"))
    parser.add_argument("cfr_root", nargs="?", type=Path, default=Path("cfr-source"))
    parser.add_argument("vineflower_root", nargs="?", type=Path, default=Path("vineflower-source"))
    args = parser.parse_args()
    procyon = args.procyon_root.resolve()
    cfr = args.cfr_root.resolve()
    vineflower = args.vineflower_root.resolve()
    for root in (procyon, cfr, vineflower):
        if not root.is_dir():
            fail(f"expected source directory: {root}")

    overlay_files(procyon, cfr, CFR_OVERLAYS, "CFR")
    overlay_files(procyon, vineflower, VINEFLOWER_OVERLAYS, "Vineflower")

    fix_moon_orbit(procyon)
    fix_planet_definition(procyon)
    fix_structure_audit(procyon)
    visibility_fixes = propagate_public_modifiers(procyon, cfr)

    count = len(list(procyon.rglob("*.java")))
    if count != 236:
        fail(f"expected 236 Java files after preparation, found {count}")
    print(f"Prepared three-decompiler hybrid source tree: {count} Java files")
    print(f"CFR overlays: {', '.join(CFR_OVERLAYS)}")
    print(f"Vineflower overlays: {', '.join(VINEFLOWER_OVERLAYS)}")
    print(f"Restored {visibility_fixes} public class/record modifiers from CFR declarations")
    print("Manual repairs: MoonOrbit saved-data/event types; PlanetDefinition.Rings codec owner type; StructureAudit nested type annotation")


if __name__ == "__main__":
    main()
