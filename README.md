# Celestial Cubism — source recovery workspace

This repository preserves the raw decompilation and original mod archive while restoring a conventional Gradle project.

## Repository layout

- `original/` — original Celestial Cubism JAR.
- `original-unpacked/` — exact extracted JAR contents, including original `.class` files.
- `decompiled/` — untouched raw Vineflower 1.12.0 output; use it as a comparison baseline.
- `src/main/java/` — working Java source tree; recovery uses CFR 0.152 with selected Vineflower fallbacks and targeted repairs.
- `src/main/resources/` — original mod resources in the conventional Gradle layout.
- `tools/` — Vineflower and deterministic source-preparation tooling.

## Recovery target

- Minecraft 1.21.1
- NeoForge 21.1.268
- Java 21
- Mod ID `cubism`

All recovery work stays on `restore/neoforge-1.21.1-build`. The `main` branch remains the untouched raw-decompilation snapshot. The CFR workflow promotes sources into `src/main/java/` only after both candidate and standard-source Gradle builds pass.

See [BUILD_RECOVERY.md](BUILD_RECOVERY.md) for toolchain details and the recovery process.
