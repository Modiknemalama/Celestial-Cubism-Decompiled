package dev.cubism.worldgen;

import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;

public final class MoonDust {
   public static final ResourceLocation ID = ResourceLocation.fromNamespaceAndPath("cubism", "moon_dust");
   public static final ResourceLocation MOON = ResourceLocation.fromNamespaceAndPath("cubism", "moon");
   private static final ResourceKey<Block> BLOCK_KEY = ResourceKey.create(Registries.BLOCK, ID);

   private MoonDust() {
   }

   public static boolean isDust(BlockState var0) {
      return var0.is(BLOCK_KEY);
   }

   public static int mapColor(Biome var0, int var1, int var2) {
      int var3 = var0.getGrassColor(var1, var2);
      return (var3 >> 16 & 0xFF) * 131 / 255 << 16 | (var3 >> 8 & 0xFF) * 142 / 255 << 8 | (var3 & 0xFF) * 148 / 255;
   }
}
