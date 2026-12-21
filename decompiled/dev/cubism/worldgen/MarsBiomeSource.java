package dev.cubism.worldgen;

import com.mojang.serialization.MapCodec;
import dev.cubism.cube.MarsTerrain;
import dev.cubism.cube.SeamLayout;
import java.util.EnumMap;
import java.util.stream.Stream;
import net.minecraft.core.Holder;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.QuartPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.biome.BiomeSource;
import net.minecraft.world.level.biome.Climate.Sampler;

final class MarsBiomeSource extends BiomeSource {
   private final SeamLayout layout;
   private final EnumMap<MarsTerrain.Region, Holder<Biome>> biomes = new EnumMap<>(MarsTerrain.Region.class);

   MarsBiomeSource(SeamLayout var1, HolderLookup<Biome> var2) {
      this.layout = var1;
      MarsTerrain.Region[] var6;
      int var5 = (var6 = MarsTerrain.Region.values()).length;

      for (int var4 = 0; var4 < var5; var4++) {
         MarsTerrain.Region var3 = var6[var4];
         this.biomes.put(var3, var2.getOrThrow(ResourceKey.create(Registries.BIOME, var3.biome)));
      }
   }

   protected MapCodec<MarsBiomeSource> codec() {
      return MapCodec.unit(this);
   }

   protected Stream<Holder<Biome>> collectPossibleBiomes() {
      return this.biomes.values().stream();
   }

   public Holder<Biome> getNoiseBiome(int var1, int var2, int var3, Sampler var4) {
      int var5 = QuartPos.toBlock(var1) + 2;
      int var6 = this.layout.faceIndexAt(var5);
      int var7 = MarsTerrain.color(var6, var5 - this.layout.offsetX(var6), QuartPos.toBlock(var3) + 2, this.layout.radius);
      return this.biomes.get(MarsTerrain.region(var7));
   }
}
