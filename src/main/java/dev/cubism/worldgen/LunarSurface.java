package dev.cubism.worldgen;

import dev.cubism.cube.SeamLayout;
import java.awt.image.BufferedImage;
import java.io.IOException;
import java.io.InputStream;
import java.io.UncheckedIOException;
import java.util.Arrays;
import javax.imageio.ImageIO;
import net.minecraft.world.phys.Vec3;

public final class LunarSurface {
   private static final String MAP = "/assets/cubism/textures/environment/lunar_surface.png";
   private static final int WIDTH = 256;
   private static final int HEIGHT = 128;
   private static final int[][] ROTATIONS = Arrays.stream(SeamLayout.FACES).map(SeamLayout::rotation).toArray(int[][]::new);
   private static final Vec3 NEAR = new Vec3(-1.0, -0.75, -0.5).normalize();
   private static final Vec3 EAST = new Vec3(0.0, 1.0, 0.0).cross(NEAR).normalize();
   private static final Vec3 NORTH = NEAR.cross(EAST);

   private LunarSurface() {
   }

   public static int light(SeamLayout var0, int var1, int var2) {
      int var3 = var0.faceIndexAt(var1);
      return light(var3, var1 - var0.offsetX(var3), var2, var0.radius);
   }

   public static int light(int var0, int var1, int var2, int var3) {
      int[] var4 = ROTATIONS[var0];
      int var5 = var4[0] * var1 + var4[1] * var3 + var4[2] * var2;
      int var6 = var4[3] * var1 + var4[4] * var3 + var4[5] * var2;
      int var7 = var4[6] * var1 + var4[7] * var3 + var4[8] * var2;
      double var8 = NEAR.x * var5 + NEAR.y * var6 + NEAR.z * var7;
      double var10 = EAST.x * var5 + EAST.y * var6 + EAST.z * var7;
      double var12 = NORTH.x * var5 + NORTH.y * var6 + NORTH.z * var7;
      double var14 = Math.atan2(var10, var8);
      double var16 = Math.atan2(var12, Math.hypot(var8, var10));
      int var18 = Math.floorMod((int)Math.floor((0.5 + var14 / (Math.PI * 2)) * 256.0), 256);
      int var19 = Math.clamp((int)((0.5 - var16 / Math.PI) * 128.0), 0, 127);
      return LunarSurface.Atlas.LIGHT[var19 * 256 + var18];
   }

   public static int orbitalColor(int var0) {
      return rgb(Math.max(0, var0 - 5), var0, Math.min(255, var0 + 12));
   }

   public static int dustTint(int var0) {
      int var1 = Math.clamp(Math.round(var0 * 1.1383928F), 0, 255);
      return 0xFF000000 | rgb(var1, var1, var1);
   }

   private static int rgb(int var0, int var1, int var2) {
      return var0 << 16 | var1 << 8 | var2;
   }

   private static final class Atlas {
      private static final int[] LIGHT = load();

      // $VF: Could not inline inconsistent finally blocks
      // Please report this to the Vineflower issue tracker, at https://github.com/Vineflower/vineflower/issues with a copy of the class file (if you have the rights to distribute it!)
      private static int[] load() {
         try (InputStream input = LunarSurface.class.getResourceAsStream(MAP)) {
            if (input == null) {
               throw new IOException("Missing lunar surface map " + MAP);
            }

            BufferedImage image = ImageIO.read(input);
            if (image == null || image.getWidth() != WIDTH || image.getHeight() != HEIGHT) {
               throw new IOException("Invalid lunar surface map dimensions");
            }

            return image.getRaster().getSamples(0, 0, WIDTH, HEIGHT, 0, (int[])null);
         } catch (IOException exception) {
            throw new UncheckedIOException(exception);
         }
      }
   }
}
