# Celestial Cubism — source recovery workspace

This repository preserves the raw decompilation and original mod archive while restoring a conventional Gradle project.

## Repository layout

- `original/` — original Celestial Cubism JAR.
- `original-unpacked/` — exact extracted JAR contents, including original `.class` files.
- `decompiled/` — untouched raw Vineflower 1.12.0 output.
- `src/main/java/` — working Java source tree; it will be promoted only after the CFR-first hybrid passes both Gradle builds.
- `src/main/resources/` — original mod resources in the conventional Gradle layout.
- `tools/` — decompilers and deterministic source-preparation scripts.

## Recovery target

- Minecraft 1.21.1
- NeoForge 21.1.268
- Java 21
- Mod ID `cubism`

All recovery work stays on `restore/neoforge-1.21.1-build`. The `main` branch remains the untouched raw-decompilation snapshot.

Current source strategy: CFR 0.152 as the base, with eight file-level Procyon 0.6.0 overlays for files where CFR emitted malformed Java. See [BUILD_RECOVERY.md](BUILD_RECOVERY.md).
