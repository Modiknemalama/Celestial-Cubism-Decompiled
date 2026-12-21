# Runtime validation plan

## Proven build baseline

The checked-in source tree has passed a complete Gradle build on Java 21 for Minecraft 1.21.1 / NeoForge 21.1.268. The validation run completed `clean build`, including `:jar` and `:build`, and reported `BUILD SUCCESSFUL`.

## Client smoke test

The `Client runtime smoke test` workflow performs these checks on the restoration branch:

1. Build the full mod JAR.
2. Inspect the archive for the mod metadata, both Mixin configs, and the mod entrypoint class.
3. Upload the built JAR as a workflow artifact.
4. Launch `runClient` under Xvfb with Mesa software rendering.
5. Require Minecraft's ModLauncher startup and the Mixin Java 21 compatibility-level log marker. Fail on common Mixin transformation, mod loading, class loading, or crash-report errors.

The client is stopped after a bounded smoke-test window. A timeout is accepted only after the startup checks pass; it is not treated as proof of in-world gameplay.

## Remaining runtime checks

A successful client smoke test will confirm that the client reaches startup and Mixin configuration is accepted. It does not yet prove:
- creation of a new Celestial Cubism world;
- terrain generation for each Celestial planet and dimension;
- seam crossing, gravity, rendering and save/reload behavior;
- dedicated-server startup and client/server synchronization.

Those checks must be run separately before calling the restoration runtime-verified or starting external compatibility work.
