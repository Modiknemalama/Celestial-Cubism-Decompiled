# Celestial Cubism — source recovery workspace

This repository preserves the raw decompilation and the original mod archive while reconstructing a normal Gradle project.

## Repository layout

- `original/` — original Celestial Cubism JAR.
- `original-unpacked/` — exact extracted JAR contents, including original `.class` files.
- `decompiled/` — untouched raw Vineflower 1.12.0 output.
- `src/main/java/` — working Java source tree for build recovery.
- `src/main/resources/` — original mod resources in a conventional Gradle layout.
- `tools/` — the decompiler used to create the raw source baseline.

## Current recovery target

- Minecraft 1.21.1
- NeoForge 21.1.268
- Java 21
- Mod ID `cubism`

The initial recovery work is on branch `restore/neoforge-1.21.1-build`. The `main` branch remains the raw decompilation snapshot.

See [BUILD_RECOVERY.md](BUILD_RECOVERY.md) for the current build setup and verification steps.
