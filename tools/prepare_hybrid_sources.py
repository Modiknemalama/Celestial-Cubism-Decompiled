#!/usr/bin/env python3
"""Build a CFR-first source tree, replacing CFR's eight broken files with Procyon output."""
from __future__ import annotations

import argparse
import shutil
from pathlib import Path

PROCYON_OVERLAYS = (
    "dev/cubism/worldgen/PlanetMap.java",
    "dev/cubism/worldgen/VanillaHeights.java",
    "dev/cubism/client/debug/GravityHud.java",
    "dev/cubism/client/render/SeamTerrainRenderer.java",
    "dev/cubism/client/render/EndPillarRenderer.java",
    "dev/cubism/client/render/SolarView.java",
    "dev/cubism/client/render/CubeSky.java",
    "dev/cubism/mixin/entity/BlockCollisionsMixin.java",
)


def fail(message: str) -> None:
    raise SystemExit(f"prepare_hybrid_sources: ERROR: {message}")


def main() -> None:
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("cfr_root", nargs="?", type=Path, default=Path("cfr-source"))
    parser.add_argument("procyon_root", nargs="?", type=Path, default=Path("procyon-source"))
    args = parser.parse_args()

    cfr = args.cfr_root.resolve()
    procyon = args.procyon_root.resolve()
    if not cfr.is_dir() or not procyon.is_dir():
        fail(f"source directories must exist; CFR={cfr}, Procyon={procyon}")

    cfr_java = list(cfr.rglob("*.java"))
    procyon_java = list(procyon.rglob("*.java"))
    if len(cfr_java) != 236 or len(procyon_java) != 236:
        fail(
            "expected 236 Java files from each decompiler; "
            f"CFR={len(cfr_java)}, Procyon={len(procyon_java)}"
        )

    for relative_name in PROCYON_OVERLAYS:
        relative = Path(relative_name)
        source = procyon / relative
        target = cfr / relative
        if not source.is_file() or not target.is_file():
            fail(f"missing overlay: {relative_name}")
        shutil.copy2(source, target)

    final_count = len(list(cfr.rglob("*.java")))
    if final_count != 236:
        fail(f"expected 236 Java files after overlays, found {final_count}")

    print(f"Prepared CFR-first hybrid source tree: {final_count} Java files")
    print(f"Base: CFR 0.152 ({len(cfr_java)} Java files)")
    print(f"Procyon 0.6.0 overlays ({len(PROCYON_OVERLAYS)}):")
    for item in PROCYON_OVERLAYS:
        print(f"  - {item}")
    print("No manual source edits were applied.")
    print("The original JAR and raw Vineflower baseline were not modified.")


if __name__ == "__main__":
    main()
