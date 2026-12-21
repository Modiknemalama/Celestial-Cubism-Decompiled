package dev.cubism.client;

import net.minecraft.world.phys.Vec3;
import org.joml.Quaternionf;
import org.joml.Vector3f;

final class SpaceGravityFrame {
   private static final double MIN_PULL = 0.003;
   private static final double FULL_PULL = 0.12;
   static final float MAX_RADIANS_PER_TICK = (float)Math.toRadians(3.5);

   private SpaceGravityFrame() {
   }

   static float authority(Vec3 var0) {
      double var1 = Math.clamp((var0.length() - 0.003) / 0.11699999999999999, 0.0, 1.0);
      return (float)(var1 * var1 * (3.0 - 2.0 * var1));
   }

   static void align(Quaternionf var0, Vec3 var1, float var2) {
      if (!(var2 <= 0.0F)) {
         Vector3f var3 = var0.transform(new Vector3f(0.0F, 1.0F, 0.0F));
         Vector3f var4 = new Vector3f((float)(-var1.x), (float)(-var1.y), (float)(-var1.z)).normalize();
         float var5 = (float)Math.acos(Math.clamp(var3.dot(var4), -1.0F, 1.0F));
         if (!(var5 < 1.0E-4F)) {
            Vector3f var6 = var3.cross(var4, new Vector3f());
            if (var6.lengthSquared() < 1.0E-8F) {
               var0.transform(var6.set(1.0F, 0.0F, 0.0F));
            } else {
               var6.normalize();
            }

            float var7 = Math.min(var5, Math.min(MAX_RADIANS_PER_TICK, var5 * 0.2F) * var2);
            var0.premul(new Quaternionf().rotationAxis(var7, var6)).normalize();
         }
      }
   }

   static boolean approach(Quaternionf var0, Quaternionf var1) {
      float var2 = angleBetween(var0, var1);
      if (var2 <= MAX_RADIANS_PER_TICK) {
         var0.set(var1);
         return true;
      } else {
         var0.slerp(var1, MAX_RADIANS_PER_TICK / var2).normalize();
         return false;
      }
   }

   static boolean sameRotation(Quaternionf var0, Quaternionf var1) {
      return angleBetween(var0, var1) <= 0.001F;
   }

   private static float angleBetween(Quaternionf var0, Quaternionf var1) {
      return 2.0F * (float)Math.acos(Math.min(1.0F, Math.abs(var0.dot(var1))));
   }

   static void alignScreenUp(Vector3f var0, Vector3f var1, Vector3f var2) {
      float var3 = screenAngle(var0, var1, var2);
      if (var3 != 0.0F) {
         float var4 = Math.clamp((0.985F - Math.abs(var2.dot(var1))) / 0.055F, 0.0F, 1.0F);
         float var5 = Math.clamp(var3, -MAX_RADIANS_PER_TICK, MAX_RADIANS_PER_TICK) * var4;
         new Quaternionf().rotationAxis(var5, var1).transform(var0);
         var0.fma(-var0.dot(var1), var1).normalize();
      }
   }

   static boolean screenSettled(Vector3f var0, Vector3f var1, Vector3f var2) {
      return Math.abs(screenAngle(var0, var1, var2)) < 0.001F;
   }

   private static float screenAngle(Vector3f var0, Vector3f var1, Vector3f var2) {
      if (Math.abs(var2.dot(var1)) >= 0.985F) {
         return 0.0F;
      }

      Vector3f var3 = new Vector3f(var2).fma(-var2.dot(var1), var1).normalize();
      return (float)Math.atan2(new Vector3f(var0).cross(var3).dot(var1), var0.dot(var3));
   }

   static boolean prefersFace(Quaternionf var0, int[] var1) {
      Vector3f var2 = var0.transform(new Vector3f(0.0F, 1.0F, 0.0F));
      return var1[3] * var2.x + var1[4] * var2.y + var1[5] * var2.z > var2.y + 0.08F;
   }
}
