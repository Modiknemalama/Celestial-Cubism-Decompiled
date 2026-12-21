package dev.cubism.worldgen;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;

public record FlatLayers(Block surface, Block top, Block lower) {
   public static final FlatLayers DEFAULT = new FlatLayers(Blocks.GRASS_BLOCK, Blocks.DIRT, Blocks.STONE);
   public static final Codec<FlatLayers> CODEC = RecordCodecBuilder.create(
      var0 -> var0.group(
            BuiltInRegistries.BLOCK.byNameCodec().fieldOf("surface").forGetter(FlatLayers::surface),
            BuiltInRegistries.BLOCK.byNameCodec().fieldOf("top").forGetter(FlatLayers::top),
            BuiltInRegistries.BLOCK.byNameCodec().fieldOf("lower").forGetter(FlatLayers::lower)
         )
         .apply(var0, FlatLayers::new)
   );

   public Block band(int var1) {
      return var1 == 0 ? this.surface : (var1 == 1 ? this.top : this.lower);
   }

   public FlatLayers withBand(int var1, Block var2) {
      return new FlatLayers(var1 == 0 ? var2 : this.surface, var1 == 1 ? var2 : this.top, var1 == 2 ? var2 : this.lower);
   }

   public BlockState at(double var1, int var3, int var4) {
      Block var5;
      if (var1 <= 0.0) {
         var5 = Blocks.AIR;
      } else if (var1 <= 1.0) {
         var5 = this.surface;
      } else if (var1 <= var3) {
         var5 = this.top;
      } else if (var1 <= var4) {
         var5 = this.lower;
      } else {
         var5 = Blocks.BEDROCK;
      }

      return var5.defaultBlockState();
   }
}
