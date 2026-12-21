# Build recovery notes

This branch reconstructs a buildable source project around the raw Vineflower output.

## Baseline and working sources

- `original/` contains the unmodified Celestial Cubism JAR.
- `original-unpacked/` contains its exact extracted contents, including the original class files.
- `decompiled/` is the raw Vineflower output and must remain an untouched comparison baseline.
- `src/main/java/` is the working Java source tree copied from the raw decompilation.
- `src/main/resources/` contains the resources copied from the raw decompilation.

The working source/resources reuse the same Git objects as the raw decompilation where possible. Changes made while recovering the build belong under `src/main/`, not in `decompiled/`.

## Target toolchain

- Minecraft: `1.21.1`
- NeoForge: `21.1.268`
- Java: `21`
- Mod ID: `cubism`
- Original mod metadata version: `0.4.0-alpha.12-neoforge-preview.3`
- Build system: Gradle Wrapper + ModDevGradle

The NeoForge version and mod metadata are taken from the original JAR and are intentionally not upgraded during build recovery.

## Mixin and access-transformer resources

The original `neoforge.mods.toml` declares both `cubism.mixins.json` and `cubism.client.mixins.json`. These declarations are retained unchanged.

The original access transformer is passed to ModDevGradle from `src/main/resources/META-INF/accesstransformer.cfg`.

MixinExtras is not added as a separate embedded dependency at this stage: NeoForge 20.2.84 and newer include it. The original target is NeoForge 21.1.268, and the original mixin configuration requests MixinExtras 0.5.5.

JSpecify 1.0.0 is a compile-only dependency for the `org.jspecify.annotations.Nullable` type-use annotations retained by Vineflower. It is not embedded in the working mod JAR, matching the original archive, which contains no nested JSpecify library.

## Current decompilation finding

The first Vineflower-backed Gradle build successfully configured NeoForge 21.1.268 and reached Java compilation after adding JSpecify. Compilation then exposed errors in the recovered source itself: raw generic types in collection/codec lambdas, erased event parameter types, synthetic accessor references, record reconstruction, and inner-class casts/constructors.

These are not treated as NeoForge version mismatches yet. A separate CFR diagnostic workflow decompiles the original JAR into a temporary source tree and runs the same Java compilation against that output. It does not replace or modify the committed Vineflower baseline.

## First verification

Run:

```bash
./gradlew --no-daemon clean build
```

This first build is a source-compilation and packaging checkpoint. A successful Gradle build does not by itself prove that the mod launches or that all mixins apply correctly at runtime. Runtime validation is a separate next phase.

To launch the development client after compilation succeeds:

```bash
./gradlew runClient
```

The `.github/workflows/recovery-build.yml` workflow runs the Vineflower source build on pushes to this recovery branch. The `.github/workflows/cfr-comparison.yml` workflow checks whether a second decompiler yields a more faithful, compilable source tree.
