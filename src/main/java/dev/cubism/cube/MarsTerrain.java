package dev.cubism.cube;

import java.awt.image.BufferedImage;
import java.io.IOException;
import java.io.InputStream;
import java.io.UncheckedIOException;
import java.util.Arrays;
import javax.imageio.ImageIO;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;

public final class MarsTerrain {
   public static final ResourceLocation ID = ResourceLocation.fromNamespaceAndPath("cubism", "mars");
   private static final int[][] ROTATIONS = Arrays.stream(SeamLayout.FACES).map(SeamLayout::rotation).toArray(int[][]::new);

   private MarsTerrain() {
   }

   public static boolean isMars(SeamLayout var0) {
      return ID.equals(var0.gridId());
   }

   public static int color(int var0, int var1, int var2, int var3) {
      int[] var4 = ROTATIONS[var0];
      double var5 = var4[0] * var1 + var4[1] * var3 + var4[2] * var2;
      double var7 = var4[3] * var1 + var4[4] * var3 + var4[5] * var2;
      double var9 = var4[6] * var1 + var4[7] * var3 + var4[8] * var2;
      BufferedImage var11 = MarsTerrain.Atlas.IMAGE;
      int var12 = var11.getWidth();
      int var13 = var11.getHeight();
      double var14 = (0.5 + Math.atan2(var9, var5) / (Math.PI * 2)) * var12 - 0.5;
      double var16 = Math.clamp((0.5 - Math.atan2(var7, Math.hypot(var5, var9)) / Math.PI) * var13 - 0.5, 0.0, var13 - 1);
      int var18 = Mth.floor(var14);
      int var19 = Mth.floor(var16);
      int var20 = var11.getRGB(Math.floorMod(var18, var12), var19);
      int var21 = var11.getRGB(Math.floorMod(var18 + 1, var12), var19);
      int var22 = var11.getRGB(Math.floorMod(var18, var12), Math.min(var19 + 1, var13 - 1));
      int var23 = var11.getRGB(Math.floorMod(var18 + 1, var12), Math.min(var19 + 1, var13 - 1));
      return channel(var20, var21, var22, var23, var14 - var18, var16 - var19, 16) << 16
         | channel(var20, var21, var22, var23, var14 - var18, var16 - var19, 8) << 8
         | channel(var20, var21, var22, var23, var14 - var18, var16 - var19, 0);
   }

   private static int channel(int var0, int var1, int var2, int var3, double var4, double var6, int var8) {
      return (int)Math.round(Mth.lerp(var6, Mth.lerp(var4, var0 >> var8 & 0xFF, var1 >> var8 & 0xFF), Mth.lerp(var4, var2 >> var8 & 0xFF, var3 >> var8 & 0xFF)));
   }

   public static MarsTerrain.Region region(int var0) {
      int var1 = var0 >> 16 & 0xFF;
      int var2 = var0 & 0xFF;
      if (var2 > 130 && var1 - var2 < 38) {
         return MarsTerrain.Region.POLAR;
      } else {
         return var1 >= 135 && var1 - var2 >= 37 ? MarsTerrain.Region.DUNES : MarsTerrain.Region.BASALT;
      }
   }

   static double height(long var0, double var2, double var4, double var6) {
      double var8 = noise(var0, var2, var4, var6, 73.0);
      double var10 = CelestialBody.smoothstep((var8 + 0.05) / 0.42) * 19.0;
      double var12 = 4.0 * noise(var0 + 2L, var2, var4, var6, 14.0) + 2.0 * noise(var0 + 3L, var2, var4, var6, 5.0);
      double var14 = Math.abs(noise(var0 + 4L, var2, var4, var6, 102.0) + 0.17 * noise(var0 + 5L, var2, var4, var6, 28.0));
      double var16 = 23.0 * (1.0 - CelestialBody.smoothstep(var14 / 0.2));
      return var10 + var12 - var16;
   }

   public static double relief(long var0, double[] var2) {
      return height(var0, var2[0], var2[1], var2[2]);
   }

   public static boolean cave(long var0, int var2, int var3, int var4, double var5, boolean var7) {
      if (!(var5 < 1.0) && !(var5 > (var7 ? 83 : 64))) {
         double var8 = Math.abs(noise(var0 + 101L, var2, var3 * 0.2, var4, 39.0));
         double var10 = 1.0 - CelestialBody.smoothstep(var8 / 0.11);
         double var12 = CelestialBody.smoothstep((var5 - 5.0 + var10 * 9.0) / 13.0);
         double var14 = CelestialBody.smoothstep(((var7 ? 83 : 64) - var5) / 18.0);
         double var16 = noise(var0 + 106L, var2, var3, var4, var7 ? 30 : 37);
         double var18 = noise(var0 + 112L, var2, var3, var4, var7 ? 23 : 28);
         double var20 = (var7 ? 0.27 : 0.24) * var12 * var14;
         return var16 * var16 + var18 * var18 < var20 * var20 ? true : var7 && var5 > 14.0 && var5 < 72.0 && noise(var0 + 115L, var2, var3, var4, 22.0) > 0.62;
      } else {
         return false;
      }
   }

   public static boolean hematite(long var0, int var2, int var3, int var4, double var5) {
      if (!(var5 < 4.0) && !(var5 > 49.0)) {
         double var7 = noise(var0 + 421L, var2, var3 * 2.4, var4, 18.0);
         return Math.abs(var7) > 0.14 ? false : noise(var0 + 436L, var2, var3, var4, 12.0) > 0.5;
      } else {
         return false;
      }
   }

   private static double noise(long var0, double var2, double var4, double var6, double var8) {
      return PlanetTerrain.Relief.sample(var0, var2 / var8, var4 / var8, var6 / var8);
   }

   private static final class Atlas {
      private static final BufferedImage IMAGE = read();

      // $VF: Could not inline inconsistent finally blocks
      // Please report this to the Vineflower issue tracker, at https://github.com/Vineflower/vineflower/issues with a copy of the class file (if you have the rights to distribute it!)
      private static BufferedImage read() {
         try {
            Throwable var0 = null;
            Object var1 = null;

            try {
               InputStream var2 = MarsTerrain.class.getResourceAsStream("/assets/cubism/textures/environment/martian_surface.png");

               BufferedImage var10000;
               try {
                  if (var2 == null) {
                     throw new IOException("Missing Martian colour map");
                  }

                  BufferedImage var3 = ImageIO.read(var2);
                  if (var3 == null) {
                     throw new IOException("Invalid Martian colour map");
                  }

                  var10000 = var3;
               } finally {
                  if (var2 != null) {
                     var2.close();
                  }
               }

               return var10000;
            } catch (Throwable var11) {
               if (var0 == null) {
                  var0 = var11;
               } else if (var0 != var11) {
                  var0.addSuppressed(var11);
               }

               throw var0;
            }
         } catch (IOException var12) {
            throw new UncheckedIOException(var12);
         }
      }
   }

   public enum Region {
      DUNES("martian_dunes"),
      BASALT("martian_basalt_plains"),
      POLAR("martian_polar_desert");

      public final ResourceLocation biome;

      Region(String var3) {
         this.biome = ResourceLocation.fromNamespaceAndPath("cubism", var3);
      }
   }
}
