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
- Procyon 0.6.0: recovers the Java structure more cleanly in most files, but initially omitted access modifiers on several top-level and nested records.

The first Procyon/CFR hybrid build exposed that omission: CFR emitted `public` on 36 declarations (including `CubeSettings`, `PlanetDefinition`, `SeamTrackingView`, `CelestialBody`, `GridWorldgen`, `CubeNetworking` payload records and others) where Procyon emitted package-private declarations. The resulting compiler errors were therefore largely visibility reconstruction errors, not evidence that the underlying architecture or package layout was wrong.

The current helper `tools/prepare_procyon_sources.py` now:
1. starts from a fresh Procyon 0.6.0 decompilation;
2. overlays CFR output for `PlanetMaterials`, `PlanetView` and `MoonOrbit`, where CFR reconstructs syntax more cleanly;
3. repairs the `MoonOrbit` saved-data factory and event parameter types;
4. restores `public` modifiers only when CFR has exactly one declaration with the same kind/name and marks it public.

This visibility repair was tested locally and restored 36 modifiers while retaining exactly 236 Java files. It does not replace complete source files other than the three explicit overlays. The raw `decompiled/` directory and the original JAR remain untouched.

The recovery workflow is intentionally strict: it must build the temporary hybrid source tree, copy it into the standard `src/main/java` source set, perform a second ordinary `clean build`, and only then commit the recovered sources. Until both builds pass, `src/main/java/` remains the initial Vineflower working copy.

## Verification levels

A successful `./gradlew --no-daemon clean build` confirms Java compilation and JAR packaging. It does not prove that the mod launches or that every Mixin applies correctly at runtime. Runtime validation is a separate phase.

After successful compilation, the development client can be launched with:

```bash
./gradlew runClient
```

Sodium compatibility work is deliberately postponed until the unmodified mod source is restored and its standalone runtime behavior is checked.
