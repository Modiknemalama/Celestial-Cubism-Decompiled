package dev.cubism.mixin.time;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import dev.cubism.time.CubeTime;
import net.minecraft.server.level.ServerChunkCache;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.NaturalSpawner.SpawnState;
import net.minecraft.world.level.chunk.LevelChunk;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(ServerChunkCache.class)
public abstract class ServerChunkCacheMixin {
   @WrapOperation(
      method = "tickChunks",
      at = @At(
         value = "INVOKE",
         target = "Lnet/minecraft/world/level/NaturalSpawner;spawnForChunk(Lnet/minecraft/server/level/ServerLevel;Lnet/minecraft/world/level/chunk/LevelChunk;Lnet/minecraft/world/level/NaturalSpawner$SpawnState;ZZZ)V"
      )
   )
   private void cubism$spawnAtLocalTime(ServerLevel var1, LevelChunk var2, SpawnState var3, boolean var4, boolean var5, boolean var6, Operation<Void> var7) {
      CubeTime.at(
         var1,
         var2.getPos().getMiddleBlockX(),
         var2.getMaxBuildHeight() - 1,
         var2.getPos().getMiddleBlockZ(),
         () -> (Void)var7.call(new Object[]{var1, var2, var3, var4, var5, var6})
      );
   }
}
