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
- Original mod metadata version: `0.4.0-alpha.12-neoforge-preview.3`
- Gradle Wrapper + ModDevGradle 2.0.151

The game and NeoForge versions are intentionally not upgraded during source recovery.

## Dependencies and resources

JSpecify 1.0.0 is compile-only for the `org.jspecify.annotations.Nullable` annotations retained by the decompiler. It is not embedded in the resulting mod JAR; the original archive does not bundle JSpecify.

NeoForge 20.2.84 and newer include MixinExtras. The original client Mixin config requires MixinExtras 0.5.5, so no duplicate copy is added.

The original `neoforge.mods.toml` declares `cubism.mixins.json` and `cubism.client.mixins.json`. The original access transformer is passed to ModDevGradle from `src/main/resources/META-INF/accesstransformer.cfg`.

## Decompiler comparison and current source strategy

All three tools are tested against the same original JAR and compile classpath:

- Vineflower 1.12.0 often retains recognizable structure, but loses useful local types in some methods.
- CFR 0.152 commonly restores generic codec types, collection types and control flow better in several worldgen and loot classes, but has malformed output in a few try/finally-heavy methods.
- Procyon 0.6.0 is useful as a broad baseline but omits some public modifiers and can lose generic type arguments in codec-heavy classes.

The current candidate is per-file rather than relying on one decompiler globally. CFR is used for files where its independent compile check showed clean output, including the main codec/configuration/worldgen classes. Vineflower is used for structurally better files such as `PlanetDefinition`, `PlanetTerrain`, `SeamLayout`, the two selected Mixins and `PlanetMap`. The preparation script applies small explicit repairs only where the compiler identified a precise decompiler type loss.

The latest previous hybrid compile surfaced deeper errors in several Procyon-origin files. The current pass expands CFR overlays for these files and removes an incorrect manual patch to `MoonOrbit`, which is now taken directly from CFR. The Java compiler error cap is temporarily raised to 1000 so the next CI run can report the complete outstanding file set rather than stopping at the first 100 diagnostics.

All generated directories (`procyon-source/`, `cfr-source/`, `vineflower-source/`) are temporary. The helper does not edit `decompiled/`, `original-unpacked/` or the original JAR.

## Build gate

The recovery workflow must:
1. decompile with all three tools;
2. prepare the combined temporary source tree;
3. pass `./gradlew --no-daemon clean build -PsourceOverride=procyon-source`;
4. copy the candidate into the regular `src/main/java/` source set;
5. pass a second ordinary `./gradlew --no-daemon clean build`;
6. only then commit the recovered source tree.

Until both builds pass, `src/main/java/` remains the initial Vineflower working copy.

## Verification levels

A successful `./gradlew --no-daemon clean build` confirms Java compilation and JAR packaging. It does not prove that the mod launches or that every Mixin applies correctly at runtime. Runtime validation is a separate phase.

After successful compilation, the development client can be launched with:

```bash
./gradlew runClient
```

Sodium compatibility work is deliberately postponed until standalone source recovery and runtime checks succeed.
