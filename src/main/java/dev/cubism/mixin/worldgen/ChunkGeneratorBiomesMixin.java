package dev.cubism.mixin.worldgen;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import dev.cubism.cube.SeamLayout;
import net.minecraft.core.QuartPos;
import net.minecraft.world.level.biome.BiomeResolver;
import net.minecraft.world.level.biome.Climate.Sampler;
import net.minecraft.world.level.chunk.ChunkAccess;
import net.minecraft.world.level.levelgen.NoiseBasedChunkGenerator;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(NoiseBasedChunkGenerator.class)
public abstract class ChunkGeneratorBiomesMixin {
   @WrapOperation(
      method = "doCreateBiomes",
      at = @At(
         value = "INVOKE",
         target = "Lnet/minecraft/world/level/chunk/ChunkAccess;fillBiomesFromNoise(Lnet/minecraft/world/level/biome/BiomeResolver;Lnet/minecraft/world/level/biome/Climate$Sampler;)V"
      )
   )
   private void cubism$biomesFromGenerationFloor(ChunkAccess var1, BiomeResolver var2, Sampler var3, Operation<Void> var4) {
      SeamLayout var5 = SeamLayout.of((NoiseBasedChunkGenerator)(Object)this);
      if (var5 != null) {
         int var6 = var5.generationFloor(var1.getPos());
         if (var6 != Integer.MIN_VALUE) {
            int var7 = QuartPos.fromBlock(Math.min(var6, var1.getMaxBuildHeight() - 1));
            var4.call(new Object[]{var1, (BiomeResolver)(var2x, var3x, var4x, var5x) -> var2.getNoiseBiome(var2x, Math.max(var3x, var7), var4x, var5x), var3});
            return;
         }
      }

      var4.call(new Object[]{var1, var2, var3});
   }
}
