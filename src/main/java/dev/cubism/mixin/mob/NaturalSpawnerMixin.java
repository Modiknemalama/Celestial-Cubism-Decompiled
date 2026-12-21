package dev.cubism.mixin.mob;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;
import dev.cubism.cube.SeamLayout;
import net.minecraft.core.BlockPos;
import net.minecraft.core.BlockPos.MutableBlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.NaturalSpawner;
import net.minecraft.world.level.ServerLevelAccessor;
import net.minecraft.world.level.StructureManager;
import net.minecraft.world.level.biome.MobSpawnSettings.SpawnerData;
import net.minecraft.world.level.chunk.ChunkGenerator;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(NaturalSpawner.class)
public abstract class NaturalSpawnerMixin {
   @Inject(method = "isValidSpawnPostitionForType", at = @At("HEAD"), cancellable = true)
   private static void cubism$onlyInsideWedge(
      ServerLevel var0,
      MobCategory var1,
      StructureManager var2,
      ChunkGenerator var3,
      SpawnerData var4,
      MutableBlockPos var5,
      double var6,
      CallbackInfoReturnable<Boolean> var8
   ) {
      SeamLayout var9 = SeamLayout.of(var0);
      if (var9 != null && var9.inRegion(var5.getX(), var5.getZ()) && !var9.insideWedge(var5.getX(), var5.getY(), var5.getZ())) {
         var8.setReturnValue(false);
      }
   }

   @WrapOperation(
      method = "spawnMobsForChunkGeneration",
      at = @At(
         value = "INVOKE",
         target = "Lnet/minecraft/world/entity/SpawnPlacements;isSpawnPositionOk(Lnet/minecraft/world/entity/EntityType;Lnet/minecraft/world/level/LevelReader;Lnet/minecraft/core/BlockPos;)Z"
      )
   )
   private static boolean cubism$generatedOnlyInsideWedge(
      EntityType<?> var0, LevelReader var1, BlockPos var2, Operation<Boolean> var3, @Local(argsOnly = true) ServerLevelAccessor var4
   ) {
      SeamLayout var5 = SeamLayout.of(var4.getLevel());
      return var5 != null && var5.inRegion(var2.getX(), var2.getZ()) && !var5.insideWedge(var2.getX(), var2.getY(), var2.getZ())
         ? false
         : (Boolean)var3.call(new Object[]{var0, var1, var2});
   }
}
