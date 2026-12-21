package dev.cubism.mixin.debug;

import dev.cubism.debug.LoadTrace;
import net.minecraft.world.level.chunk.status.ChunkStatusTasks;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(ChunkStatusTasks.class)
public abstract class ChunkStatusTasksMixin {
   @Inject(method = "generateNoise", at = @At("HEAD"))
   private static void cubism$countTerrain(CallbackInfoReturnable<?> var0) {
      LoadTrace.TERRAIN.incrementAndGet();
   }

   @Inject(method = "generateFeatures", at = @At("HEAD"))
   private static void cubism$countFeatures(CallbackInfoReturnable<?> var0) {
      LoadTrace.FEATURES.incrementAndGet();
   }

   @Inject(method = "light", at = @At("HEAD"))
   private static void cubism$countLight(CallbackInfoReturnable<?> var0) {
      LoadTrace.LIGHT.incrementAndGet();
   }

   @Inject(method = "full", at = @At("HEAD"))
   private static void cubism$countFull(CallbackInfoReturnable<?> var0) {
      LoadTrace.FULL.incrementAndGet();
   }
}
