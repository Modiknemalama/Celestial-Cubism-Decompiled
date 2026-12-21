# Celestial Cubism — source recovery workspace

This repository preserves the raw decompilation and original mod archive while restoring a conventional Gradle project.

## Repository layout

- `original/` — original Celestial Cubism JAR.
- `original-unpacked/` — exact extracted JAR contents, including original `.class` files.
- `decompiled/` — untouched raw Vineflower 1.12.0 output.
- `src/main/java/` — working Java source tree; no candidate is promoted before full compile and standard Gradle build succeed.
- `src/main/resources/` — original mod resources in the conventional Gradle layout.
- `tools/` — decompiler and deterministic source-preparation scripts.

## Recovery target

- Minecraft 1.21.1
- NeoForge 21.1.268
- Java 21
- Mod ID `cubism`

All recovery work stays on `restore/neoforge-1.21.1-build`. The `main` branch remains the untouched raw-decompilation snapshot.

Vineflower, CFR and Procyon have been tested. Their initial syntax-fix candidates did not pass complete compilation, so the working sources remain unchanged. The next comparison uses JADX 1.5.7 against the same NeoForge compile classpath.
