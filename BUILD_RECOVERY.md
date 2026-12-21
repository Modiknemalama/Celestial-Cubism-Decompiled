# Build recovery notes

This branch reconstructs a normal Gradle project for the original Celestial Cubism JAR.

## Immutable reference material

- `original/` contains the unmodified Celestial Cubism JAR.
- `original-unpacked/` contains its exact extracted contents, including original class files.
- `decompiled/` is the untouched raw Vineflower 1.12.0 output and remains a comparison baseline.
- `src/main/resources/` contains the original resources, both Mixin configs, the access transformer, assets, data and MIT license.

Changes to working Java sources belong under `src/main/java/`; never modify the raw `decompiled/` directory during recovery.

## Target toolchain

- Minecraft: `1.21.1`
- NeoForge: `21.1.268` (from the original mod metadata)
- Java: `21`
- Mod ID: `cubism`
- Original metadata version: `0.4.0-alpha.12-neoforge-preview.3`
- Gradle Wrapper + ModDevGradle 2.0.151

The game and NeoForge versions are intentionally not upgraded during source recovery.

## Dependencies and resources

JSpecify 1.0.0 is compile-only for the `org.jspecify.annotations.Nullable` annotations retained by the decompiler. It is not embedded in the resulting mod JAR; the original archive does not bundle JSpecify.

NeoForge 20.2.84 and newer include MixinExtras. The original client Mixin config requires MixinExtras 0.5.5, so no duplicate copy is added.

The original `neoforge.mods.toml` declares `cubism.mixins.json` and `cubism.client.mixins.json`. The original access transformer is passed to ModDevGradle from `src/main/resources/META-INF/accesstransformer.cfg`.

Maven dependencies resolve through the Google-hosted Maven Central mirror first, with Maven Central as a fallback.

## Decompiler comparison

All decompilers are tested against the same original JAR and compile classpath:

- Vineflower 1.12.0: 236 Java files, 266 reported Java compile errors.
- CFR 0.152: 236 Java files, 16 initial syntax errors; after the syntax faults were overlaid, its broader candidate exposed 581 compile errors.
- Procyon 0.6.0: 236 Java files, 24 initial syntax errors; the Procyon-first candidate exposed 820 compile errors after its three syntax faults and 36 omitted public modifiers were repaired.
- JADX 1.5.7: 236 Java files, 28 initial syntax errors in three files. The repaired JADX-first hybrid was then prepared successfully, but candidate compilation failed with 611 javac errors.

The JADX-first run showed a broad structural problem: many decompiled records were emitted as ordinary classes extending `java.lang.Record`, which Java rejects. The resulting errors cascade into dependent types and methods. JADX is therefore not currently a reliable whole-project source base, even after its initial syntax issues are patched.

The latest JADX-first candidate combined:
- JADX as the base;
- Vineflower for `StructureAudit` and `VanillaHeights`;
- CFR for `LoadTrace`.

Vineflower's `StructureAudit` received explicit generic collection types based on its actual values and operations. This repaired the initial source-preparation failure, but did not make the broad candidate compile.

The earlier decompiler comparison also confirmed that no CFR-first or Procyon-first hybrid currently compiles: their candidate builds reported 581 and 820 javac errors respectively. The raw candidate error counts and current workflow links are recorded in [UPSTREAM_CUBISM_REFERENCE.md](docs/UPSTREAM_CUBISM_REFERENCE.md).

## Upstream Cubism reference

Celestial Cubism is a fork/extension of CoolpickB's Cubism. The public [CoolpickB/Cubism source](https://github.com/CoolpickB/Cubism) contains many classes with matching package paths and shared logic. It is now used as a canonical reference for method-level reconstruction.

The current upstream branch targets Minecraft 26.3/26.4 and Java 25, not this project's Minecraft 1.21.1 / NeoForge 21.1.268 / Java 21 target. Do not copy its tree wholesale. Preserve Celestial-only planet/orbit/gravity behavior and translate only the shared methods/classes proven compatible with the original 1.21.1 bytecode.

Initial verified candidates include:
- `FlatLayers`: matching record structure, codec, and method behavior.
- `CubePlanetMath`: matching math formulas; keep Celestial's additional mutable edge-rounding API.
- `SeamPaths`: matching aim/distance and shared unfolding logic; upstream's extra inverse `fold` operation is not present in the decompiled Celestial class.
- `CubeGravity` and `SeamLayout`: heavily extended by Celestial; use upstream only as a reference for shared portions.

See [UPSTREAM_CUBISM_REFERENCE.md](docs/UPSTREAM_CUBISM_REFERENCE.md) for the class map, version caveats, CI diagnostics, and comparison plan.

## Build and runtime verification

A successful Gradle build confirms Java compilation and JAR packaging. It does not by itself prove runtime launch or Mixin application. After the build succeeds, run the development client without Sodium, then inspect Mixin application before beginning compatibility work.

```bash
./gradlew runClient
```
