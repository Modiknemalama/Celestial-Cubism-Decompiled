package dev.cubism.cube;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import java.util.EnumSet;
import net.minecraft.util.Mth;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.ChunkAccess;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.Heightmap.Types;
import org.jspecify.annotations.Nullable;

public record IceShelfTerrain(int plateSize, int iceThickness, int oceanDepth) {
   public static final Codec<IceShelfTerrain> CODEC = RecordCodecBuilder.create(
      var0 -> var0.group(
            Codec.intRange(36, 192).fieldOf("plate_size").forGetter(IceShelfTerrain::plateSize),
            Codec.intRange(12, 28).fieldOf("ice_thickness").forGetter(IceShelfTerrain::iceThickness),
            Codec.intRange(48, 100).fieldOf("ocean_depth").forGetter(IceShelfTerrain::oceanDepth)
         )
         .apply(var0, IceShelfTerrain::new)
   );
   private static final double WATER_LEVEL = -9.0;
   public static final int OCEAN_COLOR = 1193041;
   public static final int SNOW_COLOR = 14281202;
   public static final int ICE_COLOR = 6659516;
   public static final int RIDGE_COLOR = 8961756;
   public static final int MAX_HEIGHT = 26;

   public void fill(ChunkAccess var1, SeamLayout var2, long var3, BlockState var5) {
      int var6 = var1.getPos().getMinBlockX();
      int var7 = var1.getPos().getMinBlockZ();
      int var8 = var2.faceIndexAt(var6 + 8);
      int var9 = var2.offsetY(var8);
      int var10 = var2.radius;
      int var11 = var2.edgeRounding();
      int var12 = var10 - var11;
      int var13 = Math.min(var1.getMaxBuildHeight() - 1, var2.surfaceY + 26);
      int[] var14 = new int[3];
      double[] var15 = new double[3];
      double var16 = var2.polarScale();

      for (int var18 = var6; var18 < var6 + 16; var18++) {
         for (int var19 = var7; var19 < var7 + 16; var19++) {
            int var20 = var18 - var2.offsetX(var8);
            if (var2.inRegion(var18, var19) && Math.abs(var20) <= var10 + 26 && Math.abs(var19) <= var10 + 26) {
               boolean var21 = Math.abs(var20) <= var12 && Math.abs(var19) <= var12;
               IceShelfTerrain.Column var22 = null;
               if (var21) {
                  var2.toCube(var8, var18, var9 + var10, var19, var14);
                  CubePlanetMath.roundedCubeSurfacePoint(var14[0], (var14[1] - var9) / var16, var14[2], var10, var11, var15);
                  var22 = this.sample(var3, var15[0], var15[1], var15[2]);
               }

               int var23 = var2.wedgeFloor(var8, var20, var19);

               for (int var24 = Math.max(var1.getMinBuildHeight(), var23); var24 <= var13; var24++) {
                  var2.toCube(var8, var18, var24, var19, var14);
                  double var25 = (var14[1] - var9) / var16;
                  double var27 = CubePlanetMath.roundedCubeDistance(var14[0], var25, var14[2], var10, var11);
                  if (!(var27 > 26.0)) {
                     if (var27 < -this.oceanDepth - 9) {
                        var1.getSection(var1.getSectionIndex(var24)).setBlockState(var18 & 15, var24 & 15, var19 & 15, var5, false);
                     } else {
                        if (!var21) {
                           CubePlanetMath.roundedCubeSurfacePoint(var14[0], var25, var14[2], var10, var11, var15);
                           var22 = this.sample(var3, var15[0], var15[1], var15[2]);
                        }

                        BlockState var29 = var22.block(var27, var5, var21);
                        if (var29 != null) {
                           var1.getSection(var1.getSectionIndex(var24)).setBlockState(var18 & 15, var24 & 15, var19 & 15, var29, false);
                        }
                     }
                  }
               }
            }
         }
      }

      Heightmap.primeHeightmaps(var1, EnumSet.of(Types.WORLD_SURFACE_WG, Types.OCEAN_FLOOR_WG));
   }

   public IceShelfTerrain.Column sample(long var1, double var3, double var5, double var7) {
      double var9 = (2.0 * var3 - var5 + 2.0 * var7) / 3.0;
      double var11 = (2.0 * var3 + 2.0 * var5 - var7) / 3.0;
      double var13 = (-var3 + 2.0 * var5 + 2.0 * var7) / 3.0;
      double var15 = (var9 + displacement(var1 + 11L, var9, var11, var13)) / this.plateSize;
      double var17 = (var11 + displacement(var1 + 12L, var9, var11, var13)) / this.plateSize;
      double var19 = (var13 + displacement(var1 + 13L, var9, var11, var13)) / this.plateSize;
      double var21 = faultDistance(var1, var15, var17, var19) * this.plateSize;
      double var23 = noise(var1 + 21L, var3, var5, var7, 71.0);
      double var25 = noise(var1 + 22L, var3, var5, var7, 29.0);
      double var27 = 4.6 + 3.2 * var23 + 1.7 * var25;
      double var29 = var21 - var27;
      double var31 = Math.max(0.0, 1.0 - Math.abs(var29 - 7.0 - 2.0 * var25) / 8.0);
      double var33 = 0.72 * noise(var1 + 31L, var3, var5, var7, 41.0) + 0.28 * noise(var1 + 32L, var3, var5, var7, 13.0);
      double var35 = 4.0 + 4.0 * var33 + var31 * (9.0 - 5.0 * var23 + 3.0 * var25);
      double var37 = Mth.lerp(smooth((var29 + 1.0) / 6.0), -14.0, var35);
      double var39 = -9.0 - this.iceThickness * (0.52 + 0.23 * var33);
      boolean var41 = var31 > 0.26 || var29 < 12.0 || var33 < -0.08;
      double var42 = noise(var1 + 52L, var3, var5, var7, 51.0);
      double var44 = noise(var1 + 53L, var3, var5, var7, 22.0);
      double var46 = smooth((var44 - 0.31) / 0.58);
      double var48 = smooth((var44 - 0.14) / 0.53) * smooth(var29 / 10.0);
      double var50 = Mth.lerp(var48, var39, -3.0);
      double var52 = -this.oceanDepth + 6.0 * var42 + 14.0 * var46;
      int var54 = var42 > -0.12
            && var46 < 0.25
            && noise(var1 + 54L, var3, var5, var7, 17.0) > 0.13
            && PlanetTerrain.Relief.hash(var1 + 55L, Mth.floor(var3), Mth.floor(var5), Mth.floor(var7)) % 7L == 0L
         ? 5 + (int)(6.0 * (var42 + 1.0))
         : 0;
      return new IceShelfTerrain.Column(var37, var50, var52, var41, var46, var54);
   }

   private static double faultDistance(long var0, double var2, double var4, double var6) {
      int var8 = Mth.floor(var2);
      int var9 = Mth.floor(var4);
      int var10 = Mth.floor(var6);
      double var11 = Double.POSITIVE_INFINITY;
      double var13 = Double.POSITIVE_INFINITY;
      double var15 = 0.0;
      double var17 = 0.0;
      double var19 = 0.0;
      double var21 = 0.0;
      double var23 = 0.0;
      double var25 = 0.0;

      for (int var27 = var10 - 2; var27 <= var10 + 2; var27++) {
         double var28 = latticeGap(var6 - var27);

         for (int var30 = var9 - 2; var30 <= var9 + 2; var30++) {
            double var31 = latticeGap(var4 - var30);

            for (int var33 = var8 - 2; var33 <= var8 + 2; var33++) {
               double var34 = latticeGap(var2 - var33);
               if (!(squared(var34, var31, var28) >= var13)) {
                  long var36 = PlanetTerrain.Relief.hash(var0, var33, var30, var27);
                  double var38 = var33 + jitter(var36);
                  double var40 = var30 + jitter(var36 >>> 16);
                  double var42 = var27 + jitter(var36 >>> 32);
                  double var44 = squared(var38 - var2, var40 - var4, var42 - var6);
                  if (var44 < var11) {
                     var13 = var11;
                     var21 = var15;
                     var23 = var17;
                     var25 = var19;
                     var11 = var44;
                     var15 = var38;
                     var17 = var40;
                     var19 = var42;
                  } else if (var44 < var13) {
                     var13 = var44;
                     var21 = var38;
                     var23 = var40;
                     var25 = var42;
                  }
               }
            }
         }
      }

      return (var13 - var11) / (2.0 * Math.sqrt(squared(var21 - var15, var23 - var17, var25 - var19)));
   }

   private static double squared(double var0, double var2, double var4) {
      return var0 * var0 + var2 * var2 + var4 * var4;
   }

   private static double latticeGap(double var0) {
      return Math.max(Math.abs(var0 - 0.5) - 0.36, 0.0);
   }

   private static double jitter(long var0) {
      return 0.14 + 0.72 * (var0 & 65535L) / 65535.0;
   }

   private static double displacement(long var0, double var2, double var4, double var6) {
      return 28.0 * noise(var0, var2, var4, var6, 110.0) + 10.0 * noise(var0 + 101L, var2, var4, var6, 49.0) + 3.0 * noise(var0 + 102L, var2, var4, var6, 19.0);
   }

   private static double noise(long var0, double var2, double var4, double var6, double var8) {
      return PlanetTerrain.Relief.sample(var0, var2 / var8, var4 / var8, var6 / var8);
   }

   private static double smooth(double var0) {
      double var2 = Math.clamp(var0, 0.0, 1.0);
      return var2 * var2 * (3.0 - 2.0 * var2);
   }

   public record Column(double iceTop, double iceBottom, double floor, boolean bareIce, double chimney, int kelp) {
      public int mapHeight() {
         return (int)Math.floor(Math.max(this.iceTop, -9.0));
      }

      public int mapColor() {
         if (this.iceTop < -9.0) {
            return 1193041;
         } else if (this.iceTop < 0.0) {
            return 4027543;
         } else if (this.bareIce) {
            return this.iceTop > 7.0 ? 8961756 : 6659516;
         } else {
            return 14281202;
         }
      }

      public @Nullable BlockState block(double var1, BlockState var3, boolean var4) {
         if (var1 <= this.floor) {
            if (this.floor - var1 < 3.0) {
               if (this.chimney > 0.75 && this.floor - var1 < 1.0) {
                  return Blocks.MAGMA_BLOCK.defaultBlockState();
               }

               if (this.chimney > 0.26) {
                  return Blocks.BASALT.defaultBlockState();
               }

               if (this.floor - var1 < 1.0) {
                  return Blocks.GRAVEL.defaultBlockState();
               }
            }

            return var3;
         } else if (var1 >= this.iceBottom && var1 <= this.iceTop) {
            if ((!this.bareIce || !(this.iceTop - var1 < 3.0)) && !(var1 - this.iceBottom < 2.0)) {
               return this.iceTop - var1 < 1.0 && this.iceTop > 0.0 ? Blocks.SNOW_BLOCK.defaultBlockState() : Blocks.PACKED_ICE.defaultBlockState();
            } else {
               return Blocks.BLUE_ICE.defaultBlockState();
            }
         } else if (var1 <= -9.0) {
            if (var4 && var1 <= this.floor + this.kelp) {
               return var1 + 1.0 > this.floor + this.kelp ? Blocks.KELP.defaultBlockState() : Blocks.KELP_PLANT.defaultBlockState();
            } else {
               return Blocks.WATER.defaultBlockState();
            }
         } else {
            return null;
         }
      }
   }
}
