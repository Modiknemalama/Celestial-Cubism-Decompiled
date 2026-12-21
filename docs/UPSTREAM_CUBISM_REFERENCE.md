# Original Cubism source as a recovery reference

This document records a comparison between the Celestial Cubism 1.21.1 JAR and the public source repository of its upstream project. The upstream source is a reference for recovering shared logic, not a replacement project or a build dependency.

## Repositories and version boundary

- Target being restored: Celestial Cubism `0.4.12-3-alpha-neoforge`, Minecraft `1.21.1`, NeoForge `21.1.268`, Java `21`.
- Upstream source: [CoolpickB/Cubism](https://github.com/CoolpickB/Cubism).
- Reference revision inspected: `main` at `f37a3b37d32cbaf4d2726fe38dad5c9a587df6ce` (checked 2026-12-21).
- The upstream repository also has a `26.4` branch at `99c29f4f0e1466a76fa38efef5a283cce3fb1337`.
- The current upstream README targets Minecraft 26.3/26.4 and Java 25. Its source is split between `common/src/main/java`, `common/src/client/java`, and loader-specific source sets.

The Minecraft/NeoForge APIs and Java target differ. Do not copy the current upstream tree wholesale into this 1.21.1 project. Preserve Celestial-only classes and extensions. The upstream repository is MIT-licensed; retain the project's existing license and attribution notices when reusing any code.

## Confirmed class overlap

The following source paths exist in both the Celestial decompilation and current upstream Cubism. This is a class-name/path match, not a claim that every implementation is identical.

| Area | Shared source paths |
|---|---|
| Cube geometry | `cube/CubeGravity.java`, `cube/CubePlanetMath.java`, `cube/SeamLayout.java`, `cube/SeamPaths.java` |
| World generation | `worldgen/CubeBiomeMap.java`, `CubeClimate.java`, `CubeDensityFunctions.java`, `CubePregen.java`, `CubeSettings.java`, `FlatDensitySampler.java`, `FlatLayers.java`, `SeamDensity.java`, `SeamRandomState.java`, `VanillaHeights.java` |
| Seam behavior | `seam/ItemAim.java`, `SeamContact.java`, `SeamCrossing.java`, `SeamInteraction.java`, `SeamLight.java`, `SeamStates.java`, `SeamTrackingView.java`, `SeamUpdates.java`, `TurnedContainer.java` |
| Other shared systems | `network/CubeNetworking.java`, `loot/ExtraItemSources.java`, `debug/LoadTrace.java`, `debug/StructureAudit.java` |

Celestial also contains many additions with no direct counterpart in the current upstream source tree, including planet/orbit/solar-system classes, extra terrain and biome classes, and its extended gravity implementation.

## Files already compared in detail

### Strong algorithmic matches

- `worldgen/FlatLayers.java`: same record components (`surface`, `top`, `lower`), registry codec, and behavior of `band`, `withBand`, and `at`. The current upstream implementation is a strong canonical reference for this small class.
- `cube/CubePlanetMath.java`: the radius/center calculations, column depth calculation, inner bedrock radius, `vanillaDepth`, `crustDepth`, `roundedCubeDistance`, and `roundedCubeSurfacePoint` formulas match the Celestial decompilation. Celestial additionally has a mutable `edgeRounding` value with `edgeRounding()` and `setEdgeRounding(int)`; preserve this fork-specific API/state.
- `cube/SeamPaths.java`: the four public methods `aim`, `aimOnMap`, `aimYaw`, and `distance`, plus the core `unfold` algorithm, match. Current upstream additionally has a public inverse `fold` operation not present in this Celestial class. Do not add it without checking whether the target JAR has corresponding call sites or intended behavior.

### Shared classes with substantial Celestial changes

- `cube/CubeGravity.java`: upstream is a 211-line base cube-gravity implementation; the Celestial decompilation is 290 lines and adds celestial-body contributions, solar-system timing/snapshots, and related methods. Upstream is useful for the base gravity math, but replacing the whole file would erase Celestial behavior.
- `cube/SeamLayout.java`: both have the same central class and many common layout/coordinate methods. Celestial adds definitions for celestial bodies, orbit parents, atmospheres, planet terrain, companion/grid layouts, and celestial pose state. Treat this as a merged fork, not a drop-in source replacement.
- `worldgen/CubeBiomeMap.java`, `CubeClimate.java`, `CubePregen.java`, and `CubeSettings.java`: public APIs and/or method names overlap closely. Their implementations still need comparison against the 1.21.1 JAR and target mappings before transplanting.
- `worldgen/CubeDensityFunctions.java`, `SeamDensity.java`, and `FlatDensitySampler.java`: the current upstream has moved to newer density-function / density-sampler abstractions. The Celestial 1.21.1 decompilation uses older `SimpleFunction`-style APIs. Reuse algorithms as references only; these files are not direct replacements.

## Recovery implication

Use the original Cubism source to repair shared methods and recover intended algorithms, while retaining Celestial-specific fields, call sites, and behavior. Class-level replacement is appropriate only after confirming:
1. the class exists in the original JAR with the same role;
2. its public/package API matches the 1.21.1 bytecode and Mixin/access-transformer call sites;
3. the relevant Minecraft/NeoForge types and methods exist in the target version;
4. Celestial-specific additions are retained or deliberately reconstructed.

Keep `decompiled/` and `original-unpacked/` immutable. Reconstructed code belongs in the working source set only after its compatibility has been established.

## Latest source-recovery CI diagnostics

- JADX-first run [`50826958315`](https://github.com/Modiknemalama/Celestial-Cubism-Decompiled/actions/runs/50826958315): source preparation passed for all 236 Java files, but candidate compilation failed with 611 javac errors. A widespread structural issue is JADX emitting constructs such as `class X extends Record`, which Java rejects; the resulting diagnostics cascade through many files. This is not just the three initially reported syntax faults.
- Hybrid diagnostic run [`50826958367`](https://github.com/Modiknemalama/Celestial-Cubism-Decompiled/actions/runs/50826958367): raw Vineflower/CFR/Procyon candidates and the CFR-first/Procyon-first hybrids all reached javac but failed. The logged candidate error totals were 266 (Vineflower), 16 (raw CFR), 24 (raw Procyon), 581 (CFR-first), and 820 (Procyon-first). The attempted source promotion did not happen.

No decompiler candidate has passed a full Gradle build. `src/main/java/` must remain unpromoted until a candidate compiles and packages successfully.

## Next comparison sequence

1. Build a class-by-class mapping from original class files to upstream source paths, using class descriptors, methods, fields, and call sites rather than names alone.
2. Prioritize version-invariant math and data classes first (starting with `FlatLayers`, `CubePlanetMath`, and shared portions of `SeamPaths`).
3. For fork-extended classes such as `CubeGravity` and `SeamLayout`, use upstream code as a method-level reference and preserve the extra Celestial logic.
4. For Minecraft API-heavy world-generation, mixin, renderer, and networking code, translate only after comparing the 1.21.1 target signatures.
5. Re-run a clean candidate build; do not modify the raw baseline or commit working Java sources until the build succeeds.
