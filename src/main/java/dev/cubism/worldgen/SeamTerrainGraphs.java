package dev.cubism.worldgen;

import dev.cubism.cube.SeamLayout;
import net.minecraft.world.level.biome.Climate.Sampler;
import net.minecraft.world.level.levelgen.NoiseRouter;

public record SeamTerrainGraphs(NoiseRouter router, Sampler climate) {
   public static SeamTerrainGraphs create(NoiseRouter var0, Sampler var1, SeamLayout var2, int var3, int var4) {
      NoiseRouter var5 = CubeDensityFunctions.withClimateShift(var0.mapAll(CubeDensityFunctions.visitor(var2, true)), var3, var4);
      if (var2.flat() != null) {
         FlatDensitySampler var6 = new FlatDensitySampler(var2);
         var5 = new NoiseRouter(
            var5.barrierNoise(),
            var5.fluidLevelFloodednessNoise(),
            var5.fluidLevelSpreadNoise(),
            var5.lavaNoise(),
            var5.temperature(),
            var5.vegetation(),
            var5.continents(),
            var5.erosion(),
            var5.depth(),
            var5.ridges(),
            var6,
            var6,
            var5.veinToggle(),
            var5.veinRidged(),
            var5.veinGap()
         );
      }

      return new SeamTerrainGraphs(var5, CubeDensityFunctions.sampler(var1, var2, true, var3, var4));
   }
}
