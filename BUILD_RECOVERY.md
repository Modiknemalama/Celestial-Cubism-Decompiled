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

## Decompiler comparison and per-file strategy

All three decompilers are run against the exact same original JAR and compile classpath:

- Vineflower 1.12.0: generally structured output, but it can lose local-variable names or infer incorrect generic types in some methods.
- CFR 0.152: often restores useful type/generic information and clean method structure, but it emits invalid nested type-use annotation placements in some files.
- Procyon 0.6.0: recovers much of the source cleanly, but initially omitted public access modifiers and sometimes emits invalid captured-variable names or generic casts.

The current candidate is Procyon-first, with selected file overlays:
- CFR: `PlanetMaterials`, `PlanetView`, `MoonOrbit`, `CelestialWorlds`, `StructureAudit`.
- Vineflower: `PlanetDefinition`, `PlanetTerrain`, `SeamLayout`, `ChunkGeneratorAccessor`, `BlockUpdateHoldMixin`.

The preparation script then:
1. repairs the `MoonOrbit` saved-data factory and explicit NeoForge event/predicate parameter types;
2. supplies an explicit owner type to `PlanetDefinition.Rings` codec construction;
3. fixes CFR's invalid nested `@Nullable` type-use annotation spelling in `StructureAudit`;
4. restores `public` modifiers where CFR has exactly one matching declaration (same kind and name) and marks it public.

The visibility pass restored 36 omitted public declarations in the previous candidate while retaining 236 Java files. Each overlay is restricted to a file where its decompiler produced fewer or more structurally correct errors; it does not replace broad groups of sources wholesale.

All generated directories (`procyon-source/`, `cfr-source/`, `vineflower-source/`) are temporary. The script never edits `decompiled/`, `original-unpacked/` or the original archive.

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

Sodium compatibility work is deliberately postponed until the unmodified mod source is restored and its standalone runtime behavior is checked.
