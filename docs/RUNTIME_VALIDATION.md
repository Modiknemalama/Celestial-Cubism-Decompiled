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


## First runtime failure and correction

The first Xvfb client launch built and packaged the JAR successfully, then failed during CubismMod construction. The cause was an untyped event listener in CubeNetworking.register(): because its lambda did not read the event parameter, Java inferred the abstract base type Event, which NeoForge refuses to register.

The original CubeNetworking.class confirms the intended listener descriptor is ServerStoppedEvent. The working source now registers a typed ServerStoppedEvent listener that calls PlanetMap.clear(), preserving the intended cache cleanup on server shutdown. This is a startup-registration fix, not a Mixin transformation failure. The smoke test must be rerun before runtime startup can be considered verified.


## Verified client smoke result — 2026-12-21

The client smoke workflow completed successfully on commit `ba5b915b622a4683950028db38631c5ed02e5b7e`:

- Workflow run: [50861911569](https://github.com/Modiknemalama/Celestial-Cubism-Decompiled/actions/runs/50861911569)
- Full `clean build`, JAR content validation, and artifact upload all succeeded.
- Mixin initialized with `JAVA_21` compatibility.
- Minecraft initialized its client user, reloaded the resource manager, and created the core texture atlases.
- The smoke window ended after its bounded 240-second run. The process tree required SIGKILL escalation (exit status 137), which the workflow now accepts only after the full timeout and successful startup checks, with no Mixin/mod-loading/crash markers.
- Built artifact: `celestial-cubism-neoforge-1.21.1`, artifact ID `17464655998` (910,401 bytes).

The headless runner reports missing narrator/OpenAL facilities; those are runner audio-device limitations and did not stop resource loading. This smoke test confirms client startup through resource loading and Mixin configuration acceptance. It does not yet verify the title screen, world creation, terrain generation, gameplay, or dedicated-server behavior.
