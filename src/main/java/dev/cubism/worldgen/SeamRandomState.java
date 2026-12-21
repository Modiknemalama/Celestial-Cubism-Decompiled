package dev.cubism.worldgen;

import dev.cubism.cube.SeamLayout;
import net.minecraft.world.level.biome.BiomeSource;
import net.minecraft.world.level.levelgen.NoiseGeneratorSettings;
import net.minecraft.world.level.levelgen.RandomState;

public interface SeamRandomState {
   void cubism$enableSeams(SeamLayout var1, int var2, int var3);

   default void cubism$enableSeams(SeamLayout var1) {
      this.cubism$enableSeams(var1, 0, 0);
   }

   static void setUp(RandomState var0, CubeSettings var1, SeamLayout var2, NoiseGeneratorSettings var3, BiomeSource var4) {
      ((SeamRandomState)(Object)var0).cubism$enableSeams(var2, var1.temperature(), var1.humidity());
      if (var4 instanceof CubeClimate.Source var5) {
         var5.cubism$setClimate(CubeClimate.of(var1, var5.cubism$parameters(), var2));
      }
   }
}
