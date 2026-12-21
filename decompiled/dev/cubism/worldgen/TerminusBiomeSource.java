package dev.cubism.worldgen;

import com.mojang.serialization.MapCodec;
import dev.cubism.cube.CubePlanetMath;
import dev.cubism.cube.SeamLayout;
import dev.cubism.cube.TerminusTerrain;
import java.util.EnumMap;
import java.util.stream.Stream;
import net.minecraft.core.Holder;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.QuartPos;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.biome.BiomeSource;
import net.minecraft.world.level.biome.Climate.Sampler;

final class TerminusBiomeSource extends BiomeSource {
   private final SeamLayout layout;
   private final long seed;
   private final EnumMap<TerminusTerrain.Zone, Holder<Biome>> biomes = new EnumMap<>(TerminusTerrain.Zone.class);

   TerminusBiomeSource(SeamLayout var1, long var2, HolderLookup<Biome> var4) {
      this.layout = var1;
      this.seed = var2;
      TerminusTerrain.Zone[] var8;
      int var7 = (var8 = TerminusTerrain.Zone.values()).length;

      for (int var6 = 0; var6 < var7; var6++) {
         TerminusTerrain.Zone var5 = var8[var6];
         this.biomes.put(var5, var4.getOrThrow(var5.biome));
      }
   }

   protected MapCodec<? extends BiomeSource> codec() {
      return MapCodec.unit(this);
   }

   protected Stream<Holder<Biome>> collectPossibleBiomes() {
      return this.biomes.values().stream();
   }

   public Holder<Biome> getNoiseBiome(int var1, int var2, int var3, Sampler var4) {
      int var5 = this.layout.radius;
      int var6 = QuartPos.toBlock(var1) + 2;
      int var7 = QuartPos.toBlock(var3) + 2;
      int var8 = this.layout.faceIndexAt(var6);
      int[] var9 = new int[3];
      double[] var10 = new double[3];
      this.layout.toCube(var8, var6, this.layout.surfaceY, var7, var9);
      CubePlanetMath.roundedCubeSurfacePoint(var9[0], var9[1] - this.layout.centerY, var9[2], var5, this.layout.edgeRounding(), var10);
      return this.biomes.get(TerminusTerrain.zoneAt(var5, var10[0], var10[1], var10[2], this.seed));
   }
}
