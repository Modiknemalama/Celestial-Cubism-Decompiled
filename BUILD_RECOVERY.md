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

## Decompiler comparison and current findings

The initial Vineflower-backed build configured NeoForge successfully but exposed widespread Java reconstruction errors, including lost collection/codec generic types, erased event parameter types, synthetic accessor references and malformed inner-class reconstruction.

CFR 0.152 recovered most control-flow and type structure better in several files, but once its initial syntax errors were repaired, its compiler run exposed another set of errors involving generic codec inference, type-use annotations on nested types and raw collection/event types. The CFR-first hybrid has therefore **not** been promoted to `src/main/java/`.

A third independent diagnostic uses Procyon 0.6.0. Its release notes document fixes for catch/lambda variable reconstruction and support for newer Java constructs including switch expressions and records. Its output is compared against the same NeoForge 21.1.268 compile classpath.

The next source-selection pass should choose the best decompiler output per file, rather than assuming a single decompiler is best for every class. No decompiler experiment writes into `decompiled/` or changes the original JAR.

## Verification levels

A successful `./gradlew --no-daemon clean build` confirms Java compilation and JAR packaging. It does not prove that the mod launches or that every Mixin applies correctly at runtime. Runtime validation is a separate phase.

After successful compilation, the development client can be launched with:

```bash
./gradlew runClient
```

Sodium compatibility work is deliberately postponed until the unmodified mod source is restored and its standalone runtime behavior is checked.
