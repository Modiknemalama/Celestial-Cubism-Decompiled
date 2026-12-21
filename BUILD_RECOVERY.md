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

## Compile-only dependency and resources

JSpecify 1.0.0 is compile-only for the `org.jspecify.annotations.Nullable` annotations retained by the decompiler. It is not embedded in the resulting mod JAR; the original archive does not bundle JSpecify.

NeoForge 20.2.84 and newer include MixinExtras. The original client Mixin config requires MixinExtras 0.5.5, so no duplicate copy is added.

The original `neoforge.mods.toml` declares `cubism.mixins.json` and `cubism.client.mixins.json`. The original access transformer is passed to ModDevGradle from `src/main/resources/META-INF/accesstransformer.cfg`.

## Full decompiler comparison

All three decompilers were run against the same original JAR and the same NeoForge 21.1.268 / Java 21 compile classpath. With javac's error limit raised to 1000, the full raw compile pass reported:

| Decompiler | Java files | Compiler errors |
|---|---:|---:|
| CFR 0.152 | 236 | 16 |
| Procyon 0.6.0 | 236 | 24 |
| Vineflower 1.12.0 | 236 | 266 |

CFR is therefore the best starting point for this exact JAR and target classpath. Its 16 errors were isolated to eight files:
- `PlanetMap.java`
- `VanillaHeights.java`
- `GravityHud.java`
- `SeamTerrainRenderer.java`
- `EndPillarRenderer.java`
- `SolarView.java`
- `CubeSky.java`
- `BlockCollisionsMixin.java`

The corresponding Procyon 0.6.0 files compile cleanly in the independent Procyon pass. The current helper `tools/prepare_hybrid_sources.py` therefore starts from all 236 CFR files and overlays only these eight Procyon files. No manual source edits are applied in this first hybrid pass.

The former Procyon-first experiment script is retained only as a deprecated historical diagnostic. It is no longer used by the build workflow.

The compiler error limit remains temporarily raised to 1000 so later recovery passes will not hide errors behind javac's default 100-message cap.

## Build gate

The recovery workflow must:
1. decompile the original JAR with CFR, Procyon and Vineflower;
2. independently compile each raw decompiler output and record its diagnostics;
3. prepare the CFR-first hybrid tree using the eight validated Procyon overlays;
4. pass `./gradlew --no-daemon clean build -PcfrSourceDir=cfr-source`;
5. copy the candidate into the regular `src/main/java/` source set;
6. pass a second ordinary `./gradlew --no-daemon clean build`;
7. only then commit the recovered source tree.

Until both hybrid builds pass, `src/main/java/` remains the original Vineflower working copy.

## Verification levels

A successful `./gradlew --no-daemon clean build` confirms Java compilation and JAR packaging. It does not prove that the mod launches or that every Mixin applies correctly at runtime. Runtime validation is a separate phase.

After successful compilation, the development client can be launched with:

```bash
./gradlew runClient
```

Sodium compatibility work is deliberately postponed until standalone source recovery and runtime checks succeed.
