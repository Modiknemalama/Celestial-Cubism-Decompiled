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
- JADX 1.5.7: 236 Java files, 28 syntax errors in three files. Its other files are currently the most promising broad starting point.

The latest candidate combines:
- JADX as the base;
- Vineflower for `StructureAudit` and `VanillaHeights`;
- CFR for `LoadTrace`.

Vineflower's `StructureAudit` is then given explicit generic collection types based on its actual values and operations. This is a targeted source reconstruction: it preserves the algorithm and changes only erased local generic typing.

The workflow builds the candidate and then a normal Gradle source set. It promotes and commits source only after both full `clean build` tasks pass. Until then, `src/main/java/` remains unchanged and is not considered restored.

## Build and runtime verification

A successful Gradle build confirms Java compilation and JAR packaging. It does not by itself prove runtime launch or Mixin application. After the build succeeds, run the development client without Sodium, then inspect Mixin application before beginning compatibility work.

```bash
./gradlew runClient
```
