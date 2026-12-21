package dev.cubism.mixin.worldgen;

import dev.cubism.CubismMod;
import java.util.Optional;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.dimension.LevelStem;
import net.minecraft.world.level.levelgen.NoiseBasedChunkGenerator;
import net.minecraft.world.level.levelgen.WorldDimensions;
import net.minecraft.world.level.levelgen.presets.WorldPreset;
import net.minecraft.world.level.levelgen.presets.WorldPresets;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(WorldPresets.class)
public class WorldPresetsMixin {
   @Inject(method = "fromSettings", at = @At("HEAD"), cancellable = true)
   private static void cubism$fromSettings(WorldDimensions var0, CallbackInfoReturnable<Optional<ResourceKey<WorldPreset>>> var1) {
      Optional var2 = var0.get(LevelStem.OVERWORLD);
      ChunkGenerator var4;
      if (var2.isPresent() && (var4 = ((LevelStem)var2.get()).generator()) instanceof NoiseBasedChunkGenerator) {
         NoiseBasedChunkGenerator var3 = (NoiseBasedChunkGenerator)var4;
         if (var3.generatorSettings().is(CubismMod.SEAM_SETTINGS)) {
            var1.setReturnValue(Optional.of(CubismMod.CUBE_PRESET));
         }
      }
   }
}
