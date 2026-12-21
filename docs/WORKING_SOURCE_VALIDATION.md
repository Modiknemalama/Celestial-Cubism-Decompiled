# Working source tree validation

This document tracks repairs applied directly to the checked-in Gradle source tree. The raw `decompiled/` baseline and original JAR remain unchanged.

## First recovery batch

The current source tree was still Vineflower output. Four repairs were applied without changing game algorithms:

- `worldgen/CubeClimate.java`: restored generic types for Climate parameter pairs, biome holder sets, face-biome lists, and water parameter lists. This removes compiler failures caused by raw `Pair` and collection types.
- `debug/StructureAudit.java`: restored the concrete generic types of the report's local maps and lists. These types follow the values consumed and produced by each map.
- `loot/ExtraItemSources.java`: replaced the decompiler-only synthetic accessor reference `Trade::access$8` with the existing `Trade::createOffer` method and made the NeoForge `RegisterEvent` listener type explicit.
- `worldgen/structure/WholeRooms.java`: restored `List<StructurePiece>` for the pieces returned by `StructureStart.getPieces()`.

These are source-level type/accessor reconstructions. They do not replace the target JAR, alter world-generation algorithms, or import current Minecraft 26.x APIs.

## Validation boundary

The dedicated GitHub Actions workflow `Working source tree validation` runs `./gradlew --no-daemon clean build` against the checked-in `src/main/java` tree using Java 21 and the repository's fixed Minecraft 1.21.1 / NeoForge 21.1.268 toolchain.

A successful run proves source compilation and packaging only. Runtime launch, Mixin application, world creation, and behavior still require separate tests.

## Do not promote or overwrite reference material

- Keep `original/` and `original-unpacked/` unchanged.
- Keep `decompiled/` as the raw Vineflower baseline.
- Continue to use the public [CoolpickB/Cubism](https://github.com/CoolpickB/Cubism) source as a method-level reference only; its current branch targets Minecraft 26.x / Java 25.


## Second recovery batch

The current working source tree received another compile-oriented repair batch:

- Restored generic element types in `CubeStructureMap`, `StructureMargins`, `SeamCrossing`, `CelestialTravel`, `PlanetCatalog`, `CubeSky`, and `CoreCavern`.
- Restored `Stream<Path>` in structure verification and `LongSet` for the working chunk set in seam tracking.
- Restored the generic `Property<T>` value path in `SeamStates`.
- Typed NeoForge listeners against their concrete 1.21.1 event classes in registration, creative-tab, shader/color, command, world-tick, chunk-load, and server-start handlers.
- Corrected target-object casts for Mixin classes through `Object`, where the decompiler had emitted source-level casts that Java rejects before Mixin transforms the target class.
- Restored Celestial-only source constructs that Vineflower emitted incorrectly, including the `CelestialWorlds.Definition` constructor parameters, `PlanetDefinition.Rings` codec type, and concrete planet-resource types.

These edits are limited to source typing, event signatures, and decompiler reconstruction. The original JAR, extracted class files, raw Vineflower baseline, and game algorithms remain unchanged. The next dedicated validation run will determine which compiler errors remain.


## Third recovery batch

The 70-error validation run predates this batch. The following targeted repairs have since been applied to the working source tree:

- Added explicit `SavedData.Factory<>` type inference in `MoonOrbit`, `PlanetSurvey`, `HollowGravity`, `EndPlanet`, and `OrbitalPillars`.
- Typed planet map generation against the common `ChunkGenerator` API; typed gravity mass maps, orbital-crystal hit lists, trace counter maps, and planet-view edge maps.
- Restored concrete NeoForge 1.21.1 event classes for GUI-layer registration, client setup/render/unload, payload registration, player login, and command handling.
- Corrected the inner `RenderSection` constructor to use its enclosing `SectionRenderDispatcher` instance.
- Repaired additional Mixin target casts through `Object` where `this` or a local alias represents a transformed Minecraft target class.
- Restored typed world-generation structures and Jigsaw generation metadata: `FoldedStarts`, `StructureMixin`, `JigsawStructureMixin`, `EnderDragonFightMixin`, and `ChunkGeneratorDistanceMixin`.
- Restored generic inference in the `NoiseBasedChunkGenerator` codec builder and corrected `LevelMixin`'s `SignalGetter` default-method invocation.

The dedicated validation workflow is being run again against the complete checked-in source tree. No successful full build has yet been confirmed.


## Fourth recovery batch

The latest full build reduced the source tree to two remaining compiler errors:

- `cube/MarsTerrain.java`: replaced Vineflower's invalid synthetic `Throwable` suppression scaffolding in the atlas loader with a standard try-with-resources block. Missing/invalid image errors still become `UncheckedIOException`, and the input stream is always closed.
- `mixin/navigation/ChunkGeneratorDistanceMixin.java`: declared the random-spread placement map values as `Set<Holder<Structure>>`, matching the exact parameter type of `CubeStructureSearch.nearest`; each set is still created as a `HashSet`.

The next validation run checks these corrections against the entire working source tree.


## Fifth recovery batch

The latest build had one remaining compiler error in `worldgen/LunarSurface.java`, caused by Vineflower's synthetic `Throwable`/suppressed-exception control flow around PNG loading. The loader now uses try-with-resources, preserves the missing-resource and dimension validation, and still converts `IOException` to `UncheckedIOException`. The next full build verifies the complete source tree.


## Sixth recovery batch

The latest build reached a single remaining source file, `worldgen/structure/StructureVerifier.java`, where Vineflower emitted three invalid `throw Throwable` statements while reconstructing nested resource cleanup. The `templates(RegistryAccess)` method has been rebuilt with try-with-resources for both `LevelStorageAccess` and `Files.walk`; temporary paths are deleted in reverse order, and the original `IOException` contract is retained.


## Seventh recovery batch

The current validation exposed three remaining errors in `worldgen/PlanetMapCache.java`, all from Vineflower's broken `Throwable` cleanup scaffolding. The three methods have been reconstructed with standard resource handling:

- `forWorld`: closes the datapack directory listing stream and preserves the rule that a non-empty datapack directory disables this map cache.
- `read`: uses a `DataInputStream` resource, retaining format/identity checks, exact map byte-count validation, and rejection of trailing bytes.
- `save`: writes through a closed `DataOutputStream`, keeps the atomic-move fallback, and always attempts temporary-file cleanup.

The cache format and identity inputs are unchanged. The next build validates these resource-control-flow reconstructions.


## Eighth recovery batch

The latest build advanced past `PlanetMapCache` and found one remaining invalid `Throwable` cleanup block in `loot/ExtraItemSources.java`. Its resource reader now uses a typed `Optional<Resource>` and try-with-resources for the JSON reader. Invalid/unavailable data still returns `Optional.empty()`, parse diagnostics remain at debug level, and I/O/JSON parse failures retain the warning log path.


## Ninth recovery batch

The latest build passed `ExtraItemSources` and exposed two malformed cleanup blocks in `worldgen/PlanetMap.java`. Both binary map builders now wrap their existing `DataOutputStream` in try-with-resources. The 6-face, 65×65 sampling loops and all node-writing logic are unchanged; I/O failures still surface as `UncheckedIOException`. The output byte format is unchanged.


## Tenth recovery batch

The latest build passed `PlanetMap` and exposed two malformed cleanup blocks in `client/ClientConfig.java`. The client properties reader and writer now use try-with-resources while preserving the previous defaults, the `showStorageLine` initialization behavior, and the existing properties-file comment.


## Eleventh recovery batch

The latest build passed `PlanetMap` and exposed one malformed resource-cleanup block in `client/render/EndPillarRenderer.java`. The mesh builder now closes `MeshData` and `ByteBufferBuilder` with nested `finally` blocks. The existing face geometry, triangle indices, obsidian-neighbour mask, texture lookup, vertex upload, and draw count are unchanged.


## Twelfth recovery batch

The latest build passed `EndPillarRenderer` and exposed one malformed cleanup block in `client/render/SolarView.java`. The solar mesh builder now closes its `MeshData` and `ByteBufferBuilder` with nested `finally` blocks. Its three-axis, two-sided quad generation, index order, UV mapping, vertex format, and upload path are retained.


## Thirteenth recovery batch

The latest build passed `SolarView` and exposed one malformed cleanup block in `client/render/PlanetRings.java`. The ring mesh builder now closes `MeshData` and `ByteBufferBuilder` with nested `finally` blocks. It retains 128 segments, 768 vertices, the original triangle order, and the same vertex format and upload path.


## Fourteenth recovery batch

The latest build passed `PlanetRings` and exposed one malformed cleanup block in `client/render/CubeSky.java`. The sky-box mesh builder now closes its `MeshData` and `ByteBufferBuilder` with nested `finally` blocks. The six cube sides, per-face corner positions, triangle order, vertex format, and upload path are retained.


## Fifteenth recovery batch

The latest build passed `CubeSky` and exposed three malformed resource-cleanup blocks in `cube/PlanetCatalog.java`. They are now standard try-with-resources blocks for:
- planet JSON resource readers;
- the saved `cubism-planets.properties` input stream;
- the temporary properties output stream before the atomic file move.

Planet validation, reserved storage-slot checks, the properties keys/content, the atomic-move fallback, and temporary-file deletion are unchanged. The next full build checks the whole working source tree again.


## Runtime startup correction

The full clean build succeeded on the checked-in source tree. The first client smoke test then found one startup-only issue in CubeNetworking.register(): an event-bus lambda with an unused argument was inferred as the abstract base Event. The original class-file descriptor identifies the intended event as ServerStoppedEvent; the working source now declares that exact event type. A new client smoke test is required to verify the fix.
