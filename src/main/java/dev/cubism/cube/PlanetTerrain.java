package dev.cubism.cube;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import java.util.List;
import java.util.Optional;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.util.Mth;
import net.minecraft.world.level.block.Block;

public record PlanetTerrain(
   Block surface,
   Block subsurface,
   Block foundation,
   List<PlanetTerrain.Crater> craters,
   Optional<PlanetTerrain.Relief> noise,
   Optional<IceShelfTerrain> iceShelf
) {
   public static final Codec<PlanetTerrain> CODEC = RecordCodecBuilder.create(
      var0 -> var0.group(
            BuiltInRegistries.BLOCK.byNameCodec().fieldOf("surface").forGetter(PlanetTerrain::surface),
            BuiltInRegistries.BLOCK.byNameCodec().fieldOf("subsurface").forGetter(PlanetTerrain::subsurface),
            BuiltInRegistries.BLOCK.byNameCodec().fieldOf("foundation").forGetter(PlanetTerrain::foundation),
            PlanetTerrain.Crater.CODEC.listOf(0, 96).optionalFieldOf("craters", List.of()).forGetter(PlanetTerrain::craters),
            PlanetTerrain.Relief.CODEC.optionalFieldOf("noise").forGetter(PlanetTerrain::noise),
            IceShelfTerrain.CODEC.optionalFieldOf("ice_shelf").forGetter(PlanetTerrain::iceShelf)
         )
         .apply(var0, PlanetTerrain::new)
   );

   public int elevation(int var1, int var2, int var3) {
      double var4 = 0.0;
      double var6 = 0.0;

      for (PlanetTerrain.Crater var8 : this.craters) {
         if (var8.face == var1) {
            double var10 = Math.hypot(var2 - var8.x, var3 - var8.z) / var8.radius;
            if (var10 < 1.0) {
               var4 = Math.min(var4, -var8.depth * (1.0 - var10 * var10));
            }

            var6 = Math.max(var6, var8.rim * Math.max(0.0, 1.0 - Math.abs(var10 - 1.0) / 0.22));
         }
      }

      return (int)Math.round(var4 + var6);
   }

   public record Crater(int face, int x, int z, int radius, int depth, int rim) {
      public static final Codec<PlanetTerrain.Crater> CODEC = RecordCodecBuilder.create(
         var0 -> var0.group(
               Codec.intRange(0, 5).fieldOf("face").forGetter(PlanetTerrain.Crater::face),
               Codec.intRange(-4096, 4096).fieldOf("x").forGetter(PlanetTerrain.Crater::x),
               Codec.intRange(-4096, 4096).fieldOf("z").forGetter(PlanetTerrain.Crater::z),
               Codec.intRange(4, 1024).fieldOf("radius").forGetter(PlanetTerrain.Crater::radius),
               Codec.intRange(1, 96).fieldOf("depth").forGetter(PlanetTerrain.Crater::depth),
               Codec.intRange(0, 32).optionalFieldOf("rim", 0).forGetter(PlanetTerrain.Crater::rim)
            )
            .apply(var0, PlanetTerrain.Crater::new)
      );
   }

   public record Relief(double amplitude, double wavelength, int northPoleClearance) {
      private static final Codec<PlanetTerrain.Relief> CODEC = RecordCodecBuilder.create(
         var0 -> var0.group(
               Codec.doubleRange(0.0, 32.0).fieldOf("amplitude").forGetter(PlanetTerrain.Relief::amplitude),
               Codec.doubleRange(4.0, 512.0).fieldOf("wavelength").forGetter(PlanetTerrain.Relief::wavelength),
               Codec.intRange(0, 32).optionalFieldOf("north_pole_clearance", 0).forGetter(PlanetTerrain.Relief::northPoleClearance)
            )
            .apply(var0, PlanetTerrain.Relief::new)
      );

      public double height(long var1, double var3, double var5, double var7) {
         double var9 = 1.0 / this.wavelength;
         double var11 = 0.66 * sample(var1, var3 * var9, var5 * var9, var7 * var9)
            + 0.24 * sample(var1 + 1L, var3 * var9 * 2.1, var5 * var9 * 2.1, var7 * var9 * 2.1)
            + 0.1 * sample(var1 + 2L, var3 * var9 * 5.3, var5 * var9 * 5.3, var7 * var9 * 5.3);
         double var13 = var5 > 0.0 && this.northPoleClearance > 0 ? fade(Math.clamp((Math.hypot(var3, var7) - this.northPoleClearance) / 10.0, 0.0, 1.0)) : 1.0;
         return var11 * this.amplitude * var13;
      }

      static double sample(long var0, double var2, double var4, double var6) {
         int var8 = Mth.floor(var2);
         int var9 = Mth.floor(var4);
         int var10 = Mth.floor(var6);
         double var11 = fade(var2 - var8);
         double var13 = fade(var4 - var9);
         double var15 = fade(var6 - var10);
         return Mth.lerp(
            var15,
            Mth.lerp(
               var13,
               Mth.lerp(var11, lattice(var0, var8, var9, var10), lattice(var0, var8 + 1, var9, var10)),
               Mth.lerp(var11, lattice(var0, var8, var9 + 1, var10), lattice(var0, var8 + 1, var9 + 1, var10))
            ),
            Mth.lerp(
               var13,
               Mth.lerp(var11, lattice(var0, var8, var9, var10 + 1), lattice(var0, var8 + 1, var9, var10 + 1)),
               Mth.lerp(var11, lattice(var0, var8, var9 + 1, var10 + 1), lattice(var0, var8 + 1, var9 + 1, var10 + 1))
            )
         );
      }

      private static double lattice(long var0, int var2, int var3, int var4) {
         return (hash(var0, var2, var3, var4) >>> 11) * 2.220446E-16F - 1.0;
      }

      static long hash(long var0, int var2, int var3, int var4) {
         long var5 = var0 ^ var2 * -7046029254386353131L ^ var3 * -3335678366873096957L ^ var4 * -7723592293110705685L;
         var5 = (var5 ^ var5 >>> 30) * -4658895280553007687L;
         var5 = (var5 ^ var5 >>> 27) * -7723592293110705685L;
         return var5 ^ var5 >>> 31;
      }

      private static double fade(double var0) {
         return var0 * var0 * var0 * (var0 * (var0 * 6.0 - 15.0) + 10.0);
      }
   }
}
