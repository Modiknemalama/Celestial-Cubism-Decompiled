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
