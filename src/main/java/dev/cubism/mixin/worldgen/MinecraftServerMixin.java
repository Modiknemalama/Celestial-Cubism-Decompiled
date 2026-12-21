package dev.cubism.mixin.worldgen;

import dev.cubism.cube.PlanetCatalog;
import dev.cubism.cube.SeamLayout;
import dev.cubism.debug.LoadTrace;
import dev.cubism.worldgen.CubePregen;
import dev.cubism.worldgen.CubeSettings;
import dev.cubism.worldgen.PlanetMap;
import java.util.concurrent.CompletableFuture;
import java.util.function.BooleanSupplier;
import net.minecraft.Util;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.progress.ChunkProgressListener;
import net.minecraft.world.level.ChunkPos;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(MinecraftServer.class)
public abstract class MinecraftServerMixin {
   @Unique
   private static final Logger cubism$LOGGER = LoggerFactory.getLogger("cubism");
   @Shadow
   @Final
   private static long PREPARE_LEVELS_DEFAULT_DELAY_NANOS;
   @Shadow
   protected long nextTickTimeNanos;
   @Unique
   private boolean cubism$newWorld;
   @Unique
   private long cubism$tickStart;

   @Shadow
   public abstract ServerLevel overworld();

   @Shadow
   protected abstract void waitUntilNextTick();

   @Shadow
   public abstract boolean isRunning();

   @Inject(method = "loadLevel", at = @At("HEAD"))
   private void cubism$traceLoadLevel(CallbackInfo var1) {
      LoadTrace.beginIfIdle("server loads the level");
      LoadTrace.event("server: loadLevel start");
   }

   @Inject(method = "createLevels", at = @At("HEAD"))
   private void cubism$traceCreateLevels(CallbackInfo var1) {
      PlanetCatalog.load((MinecraftServer)(Object)this);
      LoadTrace.event("server: createLevels start");
   }

   @Inject(
      method = "createLevels",
      at = @At(
         value = "INVOKE",
         target = "Lnet/minecraft/server/MinecraftServer;setInitialSpawn(Lnet/minecraft/server/level/ServerLevel;Lnet/minecraft/world/level/storage/ServerLevelData;ZZ)V"
      )
   )
   private void cubism$markNewWorld(CallbackInfo var1) {
      this.cubism$newWorld = true;
      LoadTrace.event("server: new world, choosing the spawn");
      SeamLayout var2 = SeamLayout.of(this.overworld());
      CubeSettings var3 = CubeSettings.of(this.overworld().getChunkSource().getGenerator());
      if (var2 != null && CubePregen.supports(var3)) {
         CubePregen.track(this.overworld(), var2, var3).pregenTotal = CubePregen.count(var3);
      }
   }

   @Inject(method = "createLevels", at = @At("TAIL"))
   private void cubism$trackProgress(CallbackInfo var1) {
      SeamLayout var2 = SeamLayout.of(this.overworld());
      if (var2 != null) {
         CubeSettings var3 = CubeSettings.of(this.overworld().getChunkSource().getGenerator());
         LoadTrace.event("server: createLevels done, cube " + var3 + ", spawn " + this.overworld().getSharedSpawnPos());
      } else {
         LoadTrace.event("server: createLevels done, not a cube world");
      }
   }

   @Inject(method = "prepareLevels", at = @At(value = "INVOKE", target = "Lnet/minecraft/server/level/progress/ChunkProgressListener;stop()V"))
   private void cubism$pregenerate(ChunkProgressListener var1, CallbackInfo var2) {
      ServerLevel var3 = this.overworld();
      SeamLayout var4 = SeamLayout.of(var3);
      if (var4 != null) {
         CompletableFuture var5 = PlanetMap.of(var3);
         if (this.cubism$newWorld) {
            ChunkPos var6 = new ChunkPos(var3.getSharedSpawnPos());
            CubePregen var7 = CubePregen.start(var3, var4, CubeSettings.of(var3.getChunkSource().getGenerator()), var6);
            if (var7 != null) {
               cubism$LOGGER.info("Generating {} chunk columns of the cube before the first player joins", var7.total());
               long var8 = Util.getMillis();
               long var10 = var8;
               CubePregen.Progress var12 = CubePregen.progress();
               if (var12 != null) {
                  var12.pregenTotal = var7.total();
               }

               LoadTrace.event("server: pre-generation start, " + var7.total() + " columns");
               CubePregen.unsyncedWrites = true;

               try {
                  while (!var7.tick() || !var5.isDone()) {
                     if (!this.isRunning()) {
                        return;
                     }

                     LoadTrace.serverSample(var3, "pre-generation", var7.describe());
                     if (var12 != null) {
                        var12.pregenDone = var7.ready();
                     }

                     if (Util.getMillis() - var10 > 5000L) {
                        var10 = Util.getMillis();
                        cubism$LOGGER.info("Generated {} of {} chunk columns", var7.ready(), var7.total());
                     }

                     this.nextTickTimeNanos = Util.getNanos() + PREPARE_LEVELS_DEFAULT_DELAY_NANOS;
                     this.waitUntilNextTick();
                  }
               } finally {
                  CubePregen.unsyncedWrites = false;
               }

               if (var12 != null) {
                  var12.pregenDone = var7.total();
                  var12.pregenFinished = true;
               }

               LoadTrace.event("server: pre-generation done in " + (Util.getMillis() - var8) + " ms");
               cubism$LOGGER.info("Generated {} chunk columns in {} s", var7.total(), (Util.getMillis() - var8) / 1000L);
            }
         }
      }
   }

   @Inject(method = "prepareLevels", at = @At(value = "INVOKE", target = "Lnet/minecraft/server/MinecraftServer;waitUntilNextTick()V"))
   private void cubism$pollInitialChunks(CallbackInfo var1) {
      LoadTrace.serverSample(this.overworld(), "initial chunks", null);
   }

   @Inject(
      method = "prepareLevels",
      at = @At(value = "INVOKE", target = "Lnet/minecraft/server/level/progress/ChunkProgressListener;updateSpawnPos(Lnet/minecraft/world/level/ChunkPos;)V")
   )
   private void cubism$traceInitialChunks(CallbackInfo var1) {
      LoadTrace.event("server: vanilla initial chunks start");
   }

   @Inject(method = "prepareLevels", at = @At("TAIL"))
   private void cubism$traceReady(CallbackInfo var1) {
      LoadTrace.event("server: initial chunks done, server ready");
   }

   @Inject(method = "tickServer", at = @At("HEAD"))
   private void cubism$traceTickStart(BooleanSupplier var1, CallbackInfo var2) {
      this.cubism$tickStart = Util.getNanos();
      LoadTrace.serverTickStart();
   }

   @Inject(method = "tickServer", at = @At("TAIL"))
   private void cubism$traceTickEnd(BooleanSupplier var1, CallbackInfo var2) {
      LoadTrace.serverTick(this.overworld(), Util.getNanos() - this.cubism$tickStart);
   }

   @Inject(method = "stopServer", at = @At("TAIL"))
   private void cubism$stopTracking(CallbackInfo var1) {
      CubePregen.stopTracking();
      SeamLayout.clearServerLevels();
      PlanetCatalog.clear();
      LoadTrace.end("server stopped");
   }
}
