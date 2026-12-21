# Celestial Cubism — source recovery workspace

This repository preserves the raw decompilation and original mod archive while restoring a conventional Gradle project.

## Repository layout

- `original/` — original Celestial Cubism JAR.
- `original-unpacked/` — exact extracted JAR contents, including original `.class` files.
- `decompiled/` — untouched raw Vineflower 1.12.0 output.
- `src/main/java/` — working Java source tree; no candidate is promoted before full hybrid and standard Gradle builds succeed.
- `src/main/resources/` — original mod resources in the conventional Gradle layout.
- `tools/` — decompiler and deterministic source-preparation scripts.
- `docs/UPSTREAM_CUBISM_REFERENCE.md` — shared-class map and comparison notes for the public original Cubism source.

## Recovery target

- Minecraft 1.21.1
- NeoForge 21.1.268
- Java 21
- Mod ID `cubism`

All recovery work stays on `restore/neoforge-1.21.1-build`. The `main` branch remains the untouched raw-decompilation snapshot.

No source candidate has yet passed a complete Gradle build. The next recovery pass uses the public [CoolpickB/Cubism source](https://github.com/CoolpickB/Cubism) as a method-level reference for shared code while retaining the Celestial fork's planet, orbit, and gravity additions. See [BUILD_RECOVERY.md](BUILD_RECOVERY.md) and [UPSTREAM_CUBISM_REFERENCE.md](docs/UPSTREAM_CUBISM_REFERENCE.md).
