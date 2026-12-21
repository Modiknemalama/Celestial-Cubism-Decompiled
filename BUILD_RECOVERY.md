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

## Decompiler diagnostics

All three decompilers were run against the same original JAR and compile classpath. Initial raw diagnostics with javac's error limit raised to 1000:

| Decompiler | Java files | Reported errors |
|---|---:|---:|
| CFR 0.152 | 236 | 16 |
| Procyon 0.6.0 | 236 | 24 |
| Vineflower 1.12.0 | 236 | 266 |

These raw counts are not necessarily the complete semantic-error count: malformed Java syntax can prevent javac from attributing other classes, so fixing syntax in a candidate may expose more downstream errors.

The first CFR-first candidate replaced eight syntax-broken CFR files with Procyon output. That candidate exposed 581 compile errors after javac could proceed further. This demonstrates that simply minimizing raw diagnostic counts is not enough; the next comparison tests both directions using the same build:
- CFR-first: CFR base + eight Procyon syntax overlays.
- Procyon-first: Procyon base + three CFR syntax overlays (`PlanetMaterials`, `PlanetView`, `MoonOrbit`) plus recovery of public class/record modifiers where CFR confirms them.

Neither candidate is currently promoted to `src/main/java/`. The raw source directories and original JAR remain unchanged.

## Dependencies and resources

JSpecify 1.0.0 is compile-only for the `org.jspecify.annotations.Nullable` annotations retained by the decompiler. It is not embedded in the resulting mod JAR; the original archive does not bundle JSpecify.

NeoForge 20.2.84 and newer include MixinExtras. The original client Mixin config requires MixinExtras 0.5.5, so no duplicate copy is added.

The original `neoforge.mods.toml` declares `cubism.mixins.json` and `cubism.client.mixins.json`. The original access transformer is passed to ModDevGradle from `src/main/resources/META-INF/accesstransformer.cfg`.

## Build gate

The workflow independently builds both temporary candidates. If either compiles, it copies only that candidate into the standard `src/main/java/` source set and performs another ordinary `./gradlew --no-daemon clean build`. Sources are committed only after that second build succeeds.

A successful Gradle build confirms Java compilation and JAR packaging; it does not by itself prove runtime launch or Mixin application. Runtime validation is a separate phase.

After successful compilation, the development client can be launched with:

```bash
./gradlew runClient
```

Sodium compatibility work is postponed until source recovery and standalone runtime validation succeed.
