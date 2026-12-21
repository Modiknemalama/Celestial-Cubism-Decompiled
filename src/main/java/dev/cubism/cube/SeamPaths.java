package dev.cubism.cube;

import net.minecraft.core.Direction;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

public final class SeamPaths {
   private SeamPaths() {
   }

   public static Vec3 aim(SeamLayout var0, Vec3 var1, Vec3 var2) {
      Vec3 var3 = unfold(var0, var1, var2, false);
      return var3 == null ? var2 : var3;
   }

   public static Vec3 aimOnMap(SeamLayout var0, Vec3 var1, Vec3 var2) {
      Vec3 var3 = unfold(var0, var1, var2, true);
      return var3 == null ? var2 : var3;
   }

   public static float aimYaw(SeamLayout var0, Vec3 var1, Vec3 var2, float var3) {
      double var4 = Math.toRadians(var3);
      Vec3 var6 = var2.add(-Math.sin(var4), 0.0, Math.cos(var4));
      Vec3 var7 = aim(var0, var1, var2);
      Vec3 var8 = aim(var0, var1, var6);
      return (float)Math.toDegrees(Math.atan2(-(var8.x - var7.x), var8.z - var7.z));
   }

   public static double distance(SeamLayout var0, Vec3 var1, Vec3 var2) {
      Vec3 var3 = unfold(var0, var1, var2, false);
      return var3 == null ? -1.0 : Math.hypot(var3.x - var1.x, var3.z - var1.z);
   }

   private static @Nullable Vec3 unfold(SeamLayout var0, Vec3 var1, Vec3 var2, boolean var3) {
      int var4 = Mth.floor(var1.x);
      int var5 = Mth.floor(var2.x);
      if (var0.inRegion(var4, Mth.floor(var1.z)) && var0.inRegion(var5, Mth.floor(var2.z))) {
         int var6 = var0.faceIndexAt(var4);
         int var7 = var0.faceIndexAt(var5);
         if (var3) {
            Vec3 var8 = var0.storageToCube(var7, var2.x, var2.y, var2.z);
            var2 = var0.cubeToStorage(var8.x, var8.y, var8.z);
            var7 = var0.faceIndexAt(Mth.floor(var2.x));
         }

         if (var6 == var7) {
            return var2;
         }

         Vec3 var28 = var0.storageToCube(var6, var1.x, var1.y, var1.z);
         Vec3 var9 = var0.storageToCube(var7, var2.x, var2.y, var2.z);
         double var10 = var0.radius;
         double[] var12 = normal(var6);
         double[] var13 = normal(var7);
         double[] var14 = onPlane(centered(var28), var12, var10);
         double[] var15 = onPlane(centered(var9), var13, var10);
         double[] var16;
         if (dot(var12, var13) == 0.0) {
            var16 = unfold(var12, var13, var15, var10);
            if (var3) {
               double var17 = var0.edgeRounding();
               double var19 = dot(centered(var9), var12) - var10;
               double var21 = dot(centered(var9), var13) - var10;
               double var23 = Math.clamp(1.0 - (var21 - var19) / var17, 0.0, 1.0);
               double var25 = Math.max(var10, var10 - var19 + 2.0 * var21 * var23) - (var10 - var19);

               for (int var27 = 0; var27 < 3; var27++) {
                  var16[var27] += var25 * var13[var27];
               }
            }
         } else {
            var16 = null;
            double var29 = Double.MAX_VALUE;

            for (int var31 = 0; var31 < SeamLayout.FACES.length; var31++) {
               double[] var20 = normal(var31);
               if (dot(var12, var20) == 0.0) {
                  double[] var33 = unfold(var12, var20, unfold(var20, var13, var15, var10), var10);
                  double var22 = Math.hypot(var33[0] - var14[0], Math.hypot(var33[1] - var14[1], var33[2] - var14[2]));
                  if (var22 < var29) {
                     var29 = var22;
                     var16 = var33;
                  }
               }
            }
         }

         int[] var30 = var0.rotation(var6);
         double var18 = var16[0] - var14[0];
         double var32 = var16[1] - var14[1];
         double var34 = var16[2] - var14[2];
         double var24 = var30[0] * var18 + var30[3] * var32 + var30[6] * var34;
         double var26 = var30[2] * var18 + var30[5] * var32 + var30[8] * var34;
         return new Vec3(var1.x + var24, var2.y, var1.z + var26);
      } else {
         return null;
      }
   }

   private static double[] unfold(double[] var0, double[] var1, double[] var2, double var3) {
      double var5 = dot(var2, var0);
      double[] var7 = new double[3];

      for (int var8 = 0; var8 < 3; var8++) {
         double var9 = var2[var8] - var5 * var0[var8] - var3 * var1[var8];
         var7[var8] = var9 + var3 * var0[var8] + (2.0 * var3 - var5) * var1[var8];
      }

      return var7;
   }

   private static double[] centered(Vec3 var0) {
      return new double[]{var0.x - 0.5, var0.y - 0.5, var0.z - 0.5};
   }

   private static double[] onPlane(double[] var0, double[] var1, double var2) {
      double var4 = dot(var0, var1);
      return new double[]{var0[0] + (var2 - var4) * var1[0], var0[1] + (var2 - var4) * var1[1], var0[2] + (var2 - var4) * var1[2]};
   }

   private static double[] normal(int var0) {
      Direction var1 = SeamLayout.FACES[var0];
      return new double[]{var1.getStepX(), var1.getStepY(), var1.getStepZ()};
   }

   private static double dot(double[] var0, double[] var1) {
      return var0[0] * var1[0] + var0[1] * var1[1] + var0[2] * var1[2];
   }
}
