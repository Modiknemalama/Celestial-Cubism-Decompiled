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

## Decompiler comparison

The original JAR was tested against the same NeoForge 21.1.268 / Java 21 classpath:

- Vineflower 1.12.0: 236 Java files; 266 raw javac errors.
- CFR 0.152: 236 Java files; 16 syntax-related errors on the initial raw compile. Fixing those syntax faults exposed 581 errors in the CFR-first candidate.
- Procyon 0.6.0: 236 Java files; 24 syntax-related errors on the initial raw compile. Replacing those three files with CFR output and restoring 36 public modifiers exposed 820 errors in the Procyon-first candidate.

The counts must be interpreted carefully: malformed syntax in raw output masks downstream type errors, so a low initial error count does not necessarily mean a better compilable source tree.

Neither candidate passed the full Gradle build. No decompiler candidate was promoted to `src/main/java/`; the working tree remains unchanged.

The next diagnostic is JADX 1.5.7. Its current upstream README documents Java bytecode input for `.jar` and `.class` files. The `.github/workflows/jadx-comparison.yml` workflow decompiles the same original JAR, then runs the same NeoForge compile classpath. Its output is diagnostic only and is uploaded as a workflow artifact; it does not modify the working source tree.

The official modern Cubism repository currently targets Minecraft 26.3/26.4 and Java 25; it has no 1.21.1 source branch. The CurseForge 1.21.1 release page describes the port as a temporary standalone build with untested mod compatibility. Therefore, the original 1.21.1 JAR remains the authoritative source of behavior and the baseline for this recovery.

## Build gate

A decompiler candidate is not accepted based on raw javac error counts. It must pass:
1. complete Java compilation against NeoForge 21.1.268;
2. a normal Gradle clean build from `src/main/java/`;
3. JAR packaging with the original metadata, resources and Mixin configs preserved;
4. runtime launch without Sodium and with required Mixin configs applying.

Only after these checks is it appropriate to move the project into a separate compatibility repository or begin Sodium integration.

After successful compilation, the development client can be launched with:

```bash
./gradlew runClient
```
