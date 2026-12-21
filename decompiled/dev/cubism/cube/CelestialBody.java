package dev.cubism.cube;

import net.minecraft.world.phys.Vec3;

public record CelestialBody(String id, Vec3 center, int radius, double gravity, double referenceDistance, double fadeStart, double fadeEnd) {
   CelestialBody at(Vec3 var1) {
      return new CelestialBody(this.id, var1, this.radius, this.gravity, this.referenceDistance, this.fadeStart, this.fadeEnd);
   }

   public Vec3 radialPull(Vec3 var1) {
      Vec3 var2 = this.center.subtract(var1);
      double var3 = var2.lengthSqr();
      if (var3 != 0.0 && !(var3 >= this.fadeEnd * this.fadeEnd)) {
         double var5 = Math.sqrt(var3);
         double var7 = var5 / this.referenceDistance;
         double var9 = var7 < 1.0 ? var7 : 1.0 / (var7 * var7);
         double var11 = smoothstep((var5 - this.fadeStart) / (this.fadeEnd - this.fadeStart));
         return var2.scale(this.gravity * var9 * (1.0 - var11) / var5);
      } else {
         return Vec3.ZERO;
      }
   }

   static double smoothstep(double var0) {
      double var2 = Math.clamp(var0, 0.0, 1.0);
      return var2 * var2 * (3.0 - 2.0 * var2);
   }
}
