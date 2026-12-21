# Build recovery notes

This branch reconstructs a normal Gradle project for the original Celestial Cubism JAR.

## Immutable reference material

- `original/` contains the unmodified Celestial Cubism JAR.
- `original-unpacked/` contains the exact extracted JAR contents, including the original class files.
- `decompiled/` is the untouched raw Vineflower 1.12.0 output and must remain a comparison baseline.
- `src/main/resources/` contains the original resources, including `neoforge.mods.toml`, both required Mixin configs, the access transformer, assets, data and MIT license.

Changes to working Java sources belong under `src/main/java/`; never modify the raw `decompiled/` directory during recovery.

## Target toolchain

- Minecraft: `1.21.1`
- NeoForge: `21.1.268` (taken from the original mod metadata)
- Java: `21`
- Mod ID: `cubism`
- Original mod metadata version: `0.4.0-alpha.12-neoforge-preview.3`
- Build system: Gradle Wrapper + ModDevGradle 2.0.151

The game and NeoForge versions are intentionally not upgraded during source recovery.

## Dependencies and resources

JSpecify 1.0.0 is a compile-only dependency for the `org.jspecify.annotations.Nullable` annotations retained by the decompiler. It is not embedded in the resulting mod JAR; the original archive does not bundle JSpecify.

NeoForge 20.2.84 and newer include MixinExtras. The original client Mixin config requires MixinExtras 0.5.5, so no duplicate copy is added.

The original `neoforge.mods.toml` declares `cubism.mixins.json` and `cubism.client.mixins.json`; both are preserved. The original access transformer is passed to ModDevGradle from `src/main/resources/META-INF/accesstransformer.cfg`.

## Decompiler comparison and selected strategy

The initial Vineflower-backed build configured NeoForge successfully but exposed widespread Java reconstruction errors: missing generic types in collection/codec lambdas, event parameters erased to `Event`, synthetic accessor references, malformed record reconstruction and inner-class casts.

CFR 0.152 restored the bulk of the type and generic structure. Its first compile exposed a smaller set of control-flow/resource-cleanup failures concentrated in eight files. The deterministic script `tools/prepare_cfr_sources.py` therefore:

1. starts from a fresh CFR decompilation of the original JAR;
2. overlays selected structured Vineflower files for methods/files where CFR emitted malformed control flow;
3. restores the structured `GravityHud.tick` and `PlanetMap` implementations with targeted type repair;
4. repairs the `VanillaHeights`, `SeamTerrainRenderer` and `CubeSky` methods that CFR could not reconstruct cleanly.

The script writes only to the temporary `cfr-source/` directory. It never edits `decompiled/` or the original archive.

The CFR workflow builds the temporary hybrid source tree, stages it into `src/main/java/`, performs a second ordinary `clean build`, and commits the recovered sources only if both builds succeed.

## Verification levels

A successful `./gradlew --no-daemon clean build` confirms Java compilation and JAR packaging. It does not prove that the mod launches or that every Mixin applies correctly at runtime. Runtime validation is a separate phase.

After successful compilation, the development client can be launched with:

```bash
./gradlew runClient
```

Sodium compatibility work is deliberately postponed until the unmodified mod source is restored and its standalone runtime behavior is checked.
