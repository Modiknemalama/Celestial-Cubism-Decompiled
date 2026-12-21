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

## Decompiler comparison

Three independent decompilers have been checked against the same NeoForge 21.1.268 / Java 21 compile classpath:

- Vineflower 1.12.0: many type/generic inference and Mixin/accessor reconstruction failures.
- CFR 0.152: good in several control-flow-heavy classes, but generic codec inference and nested-type annotations fail across a wider set.
- Procyon 0.6.0: 236 source files; its first compile pass reached only three syntax-problem files. CFR reconstructs two of those files cleanly and provides a better starting point for the third.

The current candidate therefore uses Procyon as the base and targeted CFR overlays for `PlanetMaterials`, `PlanetView` and `MoonOrbit`. The helper `tools/prepare_procyon_sources.py` applies these overlays and restores explicit generic/event parameter types in `MoonOrbit`.

The recovery workflow is intentionally strict: it must build the temporary hybrid source tree, copy it into the standard `src/main/java` source set, build again without source overrides, and only then commit the recovered sources. Until both builds pass, the current working source tree is not replaced.

The raw `decompiled/` directory and the original JAR are never modified by these experiments.

## Verification levels

A successful `./gradlew --no-daemon clean build` confirms Java compilation and JAR packaging. It does not prove that the mod launches or that every Mixin applies correctly at runtime. Runtime validation is a separate phase.

After successful compilation, the development client can be launched with:

```bash
./gradlew runClient
```

Sodium compatibility work is deliberately postponed until the unmodified mod source is restored and its standalone runtime behavior is checked.
