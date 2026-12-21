package dev.cubism.extended;

import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import dev.cubism.cube.SeamLayout;
import dev.cubism.worldgen.LunarSurface;
import java.util.stream.Stream;
import net.minecraft.core.Holder;
import net.minecraft.core.QuartPos;
import net.minecraft.util.ExtraCodecs;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.biome.BiomeSource;
import net.minecraft.world.level.biome.Climate.Sampler;

final class LunarBiomeSource extends BiomeSource {
   static final MapCodec<LunarBiomeSource> CODEC = RecordCodecBuilder.mapCodec(
      var0 -> var0.group(
            Biome.CODEC.fieldOf("highlands").forGetter(var0x -> var0x.highlands),
            Biome.CODEC.fieldOf("maria").forGetter(var0x -> var0x.maria),
            Codec.INT.fieldOf("first_face_x").forGetter(var0x -> var0x.firstFaceX),
            ExtraCodecs.POSITIVE_INT.fieldOf("face_spacing").forGetter(var0x -> var0x.spacing),
            ExtraCodecs.POSITIVE_INT.fieldOf("radius").forGetter(var0x -> var0x.radius)
         )
         .apply(var0, LunarBiomeSource::new)
   );
   private final Holder<Biome> highlands;
   private final Holder<Biome> maria;
   private final int firstFaceX;
   private final int spacing;
   private final int radius;

   LunarBiomeSource(Holder<Biome> var1, Holder<Biome> var2, int var3, int var4, int var5) {
      this.highlands = var1;
      this.maria = var2;
      this.firstFaceX = var3;
      this.spacing = var4;
      this.radius = var5;
   }

   protected MapCodec<LunarBiomeSource> codec() {
      return CODEC;
   }

   protected Stream<Holder<Biome>> collectPossibleBiomes() {
      return Stream.of(this.highlands, this.maria);
   }

   public Holder<Biome> getNoiseBiome(int var1, int var2, int var3, Sampler var4) {
      int var5 = QuartPos.toBlock(var1) + 2 - this.firstFaceX;
      int var6 = Math.floorDiv(var5 + this.spacing / 2, this.spacing);
      if (var6 >= 0 && var6 < SeamLayout.FACES.length) {
         int var7 = LunarSurface.light(var6, var5 - var6 * this.spacing, QuartPos.toBlock(var3) + 2, this.radius);
         return var7 < 157 ? this.maria : this.highlands;
      } else {
         return this.highlands;
      }
   }
}
