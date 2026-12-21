#!/usr/bin/env python3
"""Prepare a CFR-first hybrid source tree, keeping raw Vineflower output untouched."""
from __future__ import annotations

import argparse
import re
import shutil
from pathlib import Path

VF_OVERLAYS = (
    "dev/cubism/client/render/EndPillarRenderer.java",
    "dev/cubism/client/render/SolarView.java",
    "dev/cubism/mixin/entity/BlockCollisionsMixin.java",
)


def fail(message: str) -> None:
    raise SystemExit(f"prepare_cfr_sources: ERROR: {message}")


def replace_once(text: str, old: str, new: str, label: str) -> str:
    count = text.count(old)
    if count != 1:
        fail(f"{label}: expected one occurrence, found {count}")
    return text.replace(old, new, 1)


def method_span(source: str, pattern: str, label: str) -> tuple[int, int]:
    match = re.search(pattern, source, re.MULTILINE)
    if match is None:
        fail(f"cannot find {label}")
    opening = source.find("{", match.end())
    if opening < 0:
        fail(f"cannot find opening brace for {label}")

    depth, state, escaped, i = 0, "code", False, opening
    while i < len(source):
        ch = source[i]
        nxt = source[i + 1] if i + 1 < len(source) else ""
        if state == "line":
            if ch == "\n":
                state = "code"
        elif state == "block":
            if ch == "*" and nxt == "/":
                state = "code"
                i += 1
        elif state in ("string", "char"):
            if escaped:
                escaped = False
            elif ch == "\\":
                escaped = True
            elif (state == "string" and ch == '"') or (state == "char" and ch == "'"):
                state = "code"
        else:
            if ch == "/" and nxt == "/":
                state = "line"
                i += 1
            elif ch == "/" and nxt == "*":
                state = "block"
                i += 1
            elif ch == '"':
                state = "string"
            elif ch == "'":
                state = "char"
            elif ch == "{":
                depth += 1
            elif ch == "}":
                depth -= 1
                if depth == 0:
                    return match.start(), i + 1
        i += 1
    fail(f"unbalanced braces in {label}")
    raise AssertionError("unreachable")


def get_method(path: Path, pattern: str, label: str) -> str:
    text = path.read_text(encoding="utf-8")
    start, end = method_span(text, pattern, label)
    return text[start:end]


def replace_method(path: Path, replacement: str, pattern: str, label: str) -> None:
    text = path.read_text(encoding="utf-8")
    start, end = method_span(text, pattern, label)
    path.write_text(text[:start] + replacement + text[end:], encoding="utf-8")


def prepare_planet_map(cfr: Path, vf: Path) -> None:
    rel = Path("dev/cubism/worldgen/PlanetMap.java")
    text = (vf / rel).read_text(encoding="utf-8")
    text = replace_once(
        text,
        "Object var5 = var4 == null ? var0.getChunkSource().getGenerator() : var4.generator();",
        "ChunkGenerator var5 = var4 == null ? var0.getChunkSource().getGenerator() : var4.generator();",
        "PlanetMap generator type",
    )
    text = replace_once(
        text,
        "import net.minecraft.world.level.biome.BiomeSource;",
        "import net.minecraft.world.level.biome.BiomeSource;\nimport net.minecraft.world.level.chunk.ChunkGenerator;",
        "PlanetMap ChunkGenerator import",
    )
    (cfr / rel).write_text(text, encoding="utf-8")


def prepare_gravity_hud(cfr: Path, vf: Path) -> None:
    rel = Path("dev/cubism/client/debug/GravityHud.java")
    pattern = r"public\s+static\s+void\s+tick\s*\("
    tick = get_method(vf / rel, pattern, "Vineflower GravityHud.tick")
    replace_method(cfr / rel, tick, pattern, "CFR GravityHud.tick")


def prepare_vanilla_heights(cfr: Path) -> None:
    path = cfr / "dev/cubism/worldgen/VanillaHeights.java"
    replacement = """private static @Nullable Integer vanillaY(VerticalAnchor anchor) {
        if (anchor instanceof VerticalAnchor.Absolute absolute) {
            return absolute.y();
        }
        if (anchor instanceof VerticalAnchor.AboveBottom aboveBottom) {
            return -64 + aboveBottom.offset();
        }
        if (anchor instanceof VerticalAnchor.BelowTop belowTop) {
            return 319 - belowTop.offset();
        }
        return null;
    }"""
    replace_method(
        path, replacement,
        r"private\s+static\s+@Nullable\s+Integer\s+vanillaY\s*\(",
        "VanillaHeights.vanillaY",
    )


def prepare_seam_renderer(cfr: Path) -> None:
    path = cfr / "dev/cubism/client/render/SeamTerrainRenderer.java"
    text = path.read_text(encoding="utf-8")
    pattern = re.compile(
        r"(?m)^\s*boolean bl = false;\s*\n"
        r"\s*for \(Visible visible : SeamTerrainRenderer\.visible\) \{\s*\n"
        r"\s*void var10_15;\s*\n"
        r"\s*if \(visible\.section\(\)\.resortTransparency\(RenderType\.translucent\(\), sectionRenderDispatcher\)"
        r"\s*&& \+\+var10_15 == 6\) break;\s*\n\s*\}"
    )
    replacement = """            int sortCount = 0;
            for (Visible visible : SeamTerrainRenderer.visible) {
                if (visible.section().resortTransparency(RenderType.translucent(), sectionRenderDispatcher)
                        && ++sortCount == 6) {
                    break;
                }
            }"""
    updated, count = pattern.subn(replacement, text, count=1)
    if count != 1:
        fail(f"SeamTerrainRenderer transparency loop: expected one match, found {count}")
    path.write_text(updated, encoding="utf-8")


def prepare_cube_sky(cfr: Path) -> None:
    path = cfr / "dev/cubism/client/render/CubeSky.java"
    replacement = """private static CelestialMesh buildBox() {
        try (ByteBufferBuilder byteBufferBuilder = new ByteBufferBuilder(
                36 * DefaultVertexFormat.POSITION.getVertexSize())) {
            BufferBuilder bufferBuilder = new BufferBuilder(
                    byteBufferBuilder, VertexFormat.Mode.TRIANGLES, DefaultVertexFormat.POSITION);
            float halfSize = 50.0F;
            int[] indices = {0, 1, 2, 0, 2, 3};

            for (int axis = 0; axis < 3; axis++) {
                for (int side = -1; side <= 1; side += 2) {
                    Vector3f[] vertices = new Vector3f[4];
                    for (int index = 0; index < 4; index++) {
                        float second = index == 1 || index == 2 ? halfSize : -halfSize;
                        float third = index >= 2 ? halfSize : -halfSize;
                        float[] coordinates = new float[3];
                        coordinates[axis] = side * halfSize;
                        coordinates[(axis + 1) % 3] = second;
                        coordinates[(axis + 2) % 3] = third;
                        vertices[index] = new Vector3f(coordinates[0], coordinates[1], coordinates[2]);
                    }
                    for (int index : indices) {
                        Vector3f vertex = vertices[index];
                        bufferBuilder.addVertex(vertex.x, vertex.y, vertex.z);
                    }
                }
            }

            MeshData meshData = bufferBuilder.buildOrThrow();
            try {
                return CelestialMesh.upload(DefaultVertexFormat.POSITION, meshData.vertexBuffer());
            } finally {
                meshData.close();
            }
        }
    }"""
    replace_method(
        path, replacement,
        r"private\s+static\s+CelestialMesh\s+buildBox\s*\(",
        "CubeSky.buildBox",
    )


def main() -> None:
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("cfr_root", nargs="?", type=Path, default=Path("cfr-source"))
    parser.add_argument("vineflower_root", nargs="?", type=Path, default=Path("decompiled"))
    args = parser.parse_args()
    cfr, vf = args.cfr_root.resolve(), args.vineflower_root.resolve()
    if not cfr.is_dir() or not vf.is_dir():
        fail(f"expected source directories; CFR={cfr}, Vineflower={vf}")

    for name in VF_OVERLAYS:
        rel = Path(name)
        src, dst = vf / rel, cfr / rel
        if not src.is_file() or not dst.is_file():
            fail(f"missing overlay file: {name}")
        shutil.copy2(src, dst)

    prepare_planet_map(cfr, vf)
    prepare_gravity_hud(cfr, vf)
    prepare_vanilla_heights(cfr)
    prepare_seam_renderer(cfr)
    prepare_cube_sky(cfr)

    count = len(list(cfr.rglob("*.java")))
    if count != 236:
        fail(f"expected 236 Java files after preparation, found {count}")
    print(f"Prepared CFR/Vineflower hybrid source tree: {count} Java files")
    print("Vineflower overlays: " + ", ".join(VF_OVERLAYS))
    print("Manual recoveries: PlanetMap generator type; GravityHud.tick; "
          "VanillaHeights.vanillaY; SeamTerrainRenderer sorting; CubeSky.buildBox")


if __name__ == "__main__":
    main()
