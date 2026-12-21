package dev.cubism.cube;

public final class CubePlanetMath {
   public static final int MIN_DIAMETER_CHUNKS = 7;
   public static final int TINY_DIAMETER_CHUNKS = 24;
   public static final int MAX_DIAMETER_CHUNKS = 62500;
   public static final int TOP_SURFACE_Y = 64;
   public static final int CRUST_THICKNESS = 128;
   public static final int COLUMN_MIN_Y = -64;
   public static final int COLUMN_STEP = 64;
   public static final int MAX_CRUST_DEPTH = 512;
   public static final int DEFAULT_DEEPSLATE_DEPTH = 64;
   public static final int DEFAULT_CORE_DEPTH = 128;
   public static final int BUILD_TOP_Y = 320;
   private static final float KEPT_DEPTH = 16.0F;
   public static final int MIN_EDGE_ROUNDING = 2;
   public static final int MAX_EDGE_ROUNDING = 96;
   public static final int DEFAULT_EDGE_ROUNDING = 16;
   private static volatile int edgeRounding = 16;

   private CubePlanetMath() {
   }

   public static int getRadiusBlocks(int var0) {
      return Math.max(7, var0) * 8;
   }

   public static int getCenterY(int var0) {
      return 64 - getRadiusBlocks(var0);
   }

   public static int columnMinY(int var0) {
      int var1 = var0 - 128;
      return var1 <= 0 ? -64 : -64 - 64 * Math.ceilDiv(var1, 64);
   }

   public static int getInnerBedrockRadius(int var0, int var1) {
      int var2 = getRadiusBlocks(var0);
      return Math.max(1, var2 - var1);
   }

   private static float keptDepth(int var0) {
      return Math.min(16.0F, var0 / 2.0F);
   }

   public static float vanillaDepth(float var0, int var1, int var2) {
      float var3 = keptDepth(var1);
      if (var0 <= var3) {
         return var0;
      } else if (var0 <= var1) {
         return var3 + (var0 - var3) * (64.0F - var3) / (var1 - var3);
      } else {
         return var0 <= var2 ? 64.0F + (var0 - var1) * 64.0F / (var2 - var1) : 128.0F + var0 - var2;
      }
   }

   public static float crustDepth(float var0, int var1, int var2) {
      float var3 = keptDepth(var1);
      if (var0 <= var3) {
         return var0;
      } else if (var0 <= 64.0F) {
         return var3 + (var0 - var3) * (var1 - var3) / (64.0F - var3);
      } else {
         return var0 <= 128.0F ? var1 + (var0 - 64.0F) * (var2 - var1) / 64.0F : var2 + var0 - 128.0F;
      }
   }

   public static int edgeRounding() {
      return edgeRounding;
   }

   public static void setEdgeRounding(int var0) {
      edgeRounding = Math.clamp(var0, 2, 96);
   }

   public static double roundedCubeDistance(double var0, double var2, double var4, double var6, int var8) {
      double var9 = var6 - var8;
      double var11 = Math.abs(var0) - var9;
      double var13 = Math.abs(var2) - var9;
      double var15 = Math.abs(var4) - var9;
      double var17 = Math.max(var11, 0.0);
      double var19 = Math.max(var13, 0.0);
      double var21 = Math.max(var15, 0.0);
      return Math.sqrt(var17 * var17 + var19 * var19 + var21 * var21) + Math.min(Math.max(var11, Math.max(var13, var15)), 0.0) - var8;
   }

   public static void roundedCubeSurfacePoint(double var0, double var2, double var4, double var6, int var8, double[] var9) {
      double var10 = var6 - var8;
      double var12 = Math.clamp(var0, -var10, var10);
      double var14 = Math.clamp(var2, -var10, var10);
      double var16 = Math.clamp(var4, -var10, var10);
      double var18 = var0 - var12;
      double var20 = var2 - var14;
      double var22 = var4 - var16;
      double var24 = Math.sqrt(var18 * var18 + var20 * var20 + var22 * var22);
      if (var24 > 1.0E-6) {
         double var32 = var8 / var24;
         var9[0] = var12 + var18 * var32;
         var9[1] = var14 + var20 * var32;
         var9[2] = var16 + var22 * var32;
      } else {
         var9[0] = var0;
         var9[1] = var2;
         var9[2] = var4;
         double var26 = Math.abs(var0);
         double var28 = Math.abs(var2);
         double var30 = Math.abs(var4);
         if (var28 >= var26 && var28 >= var30) {
            var9[1] = Math.copySign(var6, var2);
         } else if (var26 >= var30) {
            var9[0] = Math.copySign(var6, var0);
         } else {
            var9[2] = Math.copySign(var6, var4);
         }
      }
   }
}
