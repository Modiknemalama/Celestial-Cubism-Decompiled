package dev.cubism.cube;

import dev.cubism.gravity.GravityStone;
import java.util.EnumSet;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.ChunkAccess;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.Heightmap.Types;

public final class HollowTerrain {
   public static final ResourceLocation ID = ResourceLocation.fromNamespaceAndPath("cubism", "hollow");
   public static final ResourceLocation DRIFT = ResourceLocation.fromNamespaceAndPath("cubism", "drift");
   public static final int CELL = 8;
   private static final int RELIEF = 12;
   private static final HollowTerrain.Shaft[] SHAFTS = new HollowTerrain.Shaft[]{
      HollowTerrain.Shaft.toward(0.5, 1.0, -0.42, 11.0),
      HollowTerrain.Shaft.toward(-0.47, 1.0, 0.45, 8.0),
      HollowTerrain.Shaft.toward(0.38, -1.0, 0.62, 14.0),
      HollowTerrain.Shaft.toward(-0.62, -1.0, -0.46, 10.0),
      HollowTerrain.Shaft.toward(1.0, 0.37, 0.49, 14.0),
      HollowTerrain.Shaft.toward(1.0, -0.64, -0.54, 9.0),
      HollowTerrain.Shaft.toward(-1.0, 0.39, 0.58, 12.0),
      HollowTerrain.Shaft.toward(-1.0, -0.55, -0.22, 14.0),
      HollowTerrain.Shaft.toward(0.72, 0.4, 1.0, 8.0),
      HollowTerrain.Shaft.toward(-0.53, -0.54, -1.0, 10.0)
   };
   private static final HollowTerrain.Shaft[] CRATERS = new HollowTerrain.Shaft[]{
      HollowTerrain.Shaft.toward(0.24, 1.0, 0.3, 26.0),
      HollowTerrain.Shaft.toward(1.0, 0.31, -0.5, 22.0),
      HollowTerrain.Shaft.toward(-1.0, 0.28, -0.36, 18.0),
      HollowTerrain.Shaft.toward(0.39, -0.17, 1.0, 26.0),
      HollowTerrain.Shaft.toward(-0.38, 0.42, -1.0, 31.0),
      HollowTerrain.Shaft.toward(-0.48, -1.0, 0.41, 21.0)
   };

   private HollowTerrain() {
   }

   public static boolean isHollow(SeamLayout var0) {
      return var0 != null && ID.equals(var0.gridId());
   }

   public static double outerHeight(double var0, double var2, double var4) {
      return 4.0 * PlanetTerrain.Relief.sample(8345L, var0 / 32.0, var2 / 32.0, var4 / 32.0)
         + 2.2 * PlanetTerrain.Relief.sample(9427L, var0 / 11.0, var2 / 11.0, var4 / 11.0);
   }

   public static boolean inBore(double var0, double var2, double var4) {
      double var6 = var0 - 6.0 * Math.sin(var4 * 0.055);
      double var8 = var2 - 4.0 * Math.cos(var4 * 0.042);
      double var10 = 17.0 + 4.0 * Math.sin(var4 * 0.043) + 2.0 * Math.cos(var2 * 0.16);
      return var6 * var6 + var8 * var8 < var10 * var10;
   }

   public static boolean hasMass(SeamLayout var0) {
      return isHollow(var0) || var0 != null && DRIFT.equals(var0.gridId());
   }

   public static double elevation(boolean var0, double var1, double var3, double var5) {
      double var7 = outerHeight(var1, var3, var5);
      if (!var0) {
         return var7;
      }

      double var9 = var1 * var1 + var3 * var3 + var5 * var5;
      HollowTerrain.Shaft[] var14 = CRATERS;
      int var13 = CRATERS.length;

      for (int var12 = 0; var12 < var13; var12++) {
         HollowTerrain.Shaft var11 = var14[var12];
         double var15 = Math.sqrt(var11.distanceSquared(var1, var3, var5, var9)) / var11.width;
         if (var15 < 1.2) {
            var7 -= 13.0 * Math.max(0.0, 1.0 - var15 * var15);
            var7 += 4.0 * Math.max(0.0, 1.0 - Math.abs(var15 - 1.0) * 5.0);
         }
      }

      return var7;
   }

   public static double cut(double var0, double var2, double var4, double var6) {
      if (inBore(var0, var2, var4)) {
         return -8.0;
      }

      double var8 = var0 * var0 + var2 * var2 + var4 * var4;
      double var10 = PlanetTerrain.Relief.sample(1763L, var0 / 12.0, var2 / 12.0, var4 / 12.0);
      HollowTerrain.Shaft[] var15 = SHAFTS;
      int var14 = SHAFTS.length;

      for (int var13 = 0; var13 < var14; var13++) {
         HollowTerrain.Shaft var12 = var15[var13];
         double var16 = var12.width + 4.2 * var10 + Math.max(0.0, 5.0 - var6) * 0.34;
         if (var12.distanceSquared(var0, var2, var4, var8) < var16 * var16) {
            return -5.0;
         }
      }

      double var22 = Math.abs(PlanetTerrain.Relief.sample(8472L, var0 / 38.0, var2 / 38.0, var4 / 38.0) + 0.23 * var10);
      double var23 = Math.abs(PlanetTerrain.Relief.sample(6019L, var0 / 55.0, var2 / 55.0, var4 / 55.0) - 0.18 * var10);
      double var24 = PlanetTerrain.Relief.sample(3819L, var0 / 28.0, var2 / 28.0, var4 / 28.0);
      double var18 = 5.0 + 22.0 * Math.clamp((var24 + 0.48) / 1.12, 0.0, 1.0);
      double var20 = Math.min(var22 - 0.066, var23 - 0.037);
      return Math.max(var20 * 52.0 + var6 * 0.16, var6 - var18);
   }

   private static boolean vein(int var0, int var1, int var2) {
      int var3 = Math.floorDiv(var0, 8);
      int var4 = Math.floorDiv(var1, 8);
      int var5 = Math.floorDiv(var2, 8);
      long var6 = PlanetTerrain.Relief.hash(28051L, var3, var4, var5);
      int var8 = Math.floorMod(var0, 8) - 3 - (int)(var6 & 1L);
      int var9 = Math.floorMod(var1, 8) - 3 - (int)(var6 >> 1 & 1L);
      int var10 = Math.floorMod(var2, 8) - 3 - (int)(var6 >> 2 & 1L);
      return var8 * var8 + var9 * var9 + var10 * var10 <= 5L + (var6 >> 3 & 7L);
   }

   public static boolean naturalStone(boolean var0, int var1, int var2, int var3, int var4) {
      if (!vein(var2, var3, var4)) {
         return false;
      }

      double var5 = var1 + elevation(var0, var2, var3, var4) - Math.sqrt((double)var2 * var2 + (double)var3 * var3 + (double)var4 * var4);
      return var5 >= 6.0 && var5 <= 15.0 && (var0 || cut(var2, var3, var4, var5) >= 0.0);
   }

   public static void fill(ChunkAccess var0, SeamLayout var1) {
      int var2 = var0.getPos().getMinBlockX();
      int var3 = var0.getPos().getMinBlockZ();
      int var4 = var1.faceIndexAt(var2 + 8);
      int var5 = var1.offsetY(var4);
      int var6 = var1.radius;
      boolean var7 = DRIFT.equals(var1.gridId());
      int var8 = Math.max(var5, var0.getMinBuildHeight());
      int var9 = Math.min(var1.surfaceY + 12, var0.getMaxBuildHeight() - 1);
      int[] var10 = new int[3];

      for (int var11 = var2; var11 < var2 + 16; var11++) {
         for (int var12 = var3; var12 < var3 + 16; var12++) {
            int var13 = var11 - var1.offsetX(var4);
            if (var13 * var13 + var12 * var12 <= (var6 + 12) * (var6 + 12)) {
               for (int var14 = Math.max(var8, var1.wedgeFloor(var4, var13, var12)); var14 <= var9; var14++) {
                  var1.toCube(var4, var11, var14, var12, var10);
                  int var15 = var10[0];
                  int var16 = var10[1] - var5;
                  int var17 = var10[2];
                  double var18 = Math.sqrt(var15 * var15 + var16 * var16 + var17 * var17);
                  if (!(var18 > var6 + 12) && (var7 || !(var18 < var6 - 34))) {
                     double var20 = var6 + elevation(var7, var15, var16, var17) - var18;
                     if (!(var20 < 0.0) && (var7 || !(cut(var15, var16, var17, var20) < 0.0))) {
                        double var22 = 22.0 + 4.0 * PlanetTerrain.Relief.sample(51983L, var10[0] / 29.0, (var10[1] - var5) / 29.0, var10[2] / 29.0);
                        if (var7 || !(var20 > var22)) {
                           BlockState var24;
                           if (var20 >= 6.0 && var20 <= 15.0 && vein(var10[0], var10[1] - var5, var10[2])) {
                              var24 = GravityStone.state();
                           } else if (!(var20 < 2.5)) {
                              if (!var7 && var20 > var22 - 2.5) {
                                 var24 = Blocks.SMOOTH_BASALT.defaultBlockState();
                              } else {
                                 var24 = Blocks.DEEPSLATE.defaultBlockState();
                              }
                           } else {
                              var24 = (var7 && var16 > 0 && var18 > var6 - 4 ? Blocks.PACKED_ICE : Blocks.TUFF).defaultBlockState();
                           }

                           var0.getSection(var0.getSectionIndex(var14)).setBlockState(var11 & 15, var14 & 15, var12 & 15, var24, false);
                        }
                     }
                  }
               }
            }
         }
      }

      Heightmap.primeHeightmaps(var0, EnumSet.of(Types.WORLD_SURFACE_WG, Types.OCEAN_FLOOR_WG));
   }

   private record Shaft(double x, double y, double z, double width) {
      private static HollowTerrain.Shaft toward(double var0, double var2, double var4, double var6) {
         double var8 = Math.sqrt(var0 * var0 + var2 * var2 + var4 * var4);
         return new HollowTerrain.Shaft(var0 / var8, var2 / var8, var4 / var8, var6);
      }

      double distanceSquared(double var1, double var3, double var5, double var7) {
         double var9 = this.x * var1 + this.y * var3 + this.z * var5;
         return var9 > 0.0 ? var7 - var9 * var9 : Double.POSITIVE_INFINITY;
      }
   }
}
