package dev.cubism.cube;

import net.minecraft.world.phys.Vec3;
import org.joml.Matrix4f;

public final class CelestialPose {
   public static final CelestialPose IDENTITY = new CelestialPose(Vec3.ZERO, Vec3.ZERO, new Vec3(0.0, 1.0, 0.0), 0.0, 0.0);
   private final Vec3 center;
   private final Vec3 velocity;
   private final Vec3 axis;
   private final double sin;
   private final double cos;
   private final double rate;

   private CelestialPose(Vec3 var1, Vec3 var2, Vec3 var3, double var4, double var6) {
      this.center = var1;
      this.velocity = var2;
      this.axis = var3;
      this.sin = Math.sin(var4);
      this.cos = Math.cos(var4);
      this.rate = var6;
   }

   static CelestialPose lockedOrbit(Vec3 var0, int var1, double var2, double var4) {
      if (var1 <= 0) {
         return new CelestialPose(var0, Vec3.ZERO, new Vec3(0.0, 1.0, 0.0), 0.0, 0.0);
      }

      Vec3 var6 = var0.normalize();
      Vec3 var7 = Math.abs(var6.y) < 0.99 ? new Vec3(0.0, 1.0, 0.0) : new Vec3(1.0, 0.0, 0.0);
      Vec3 var8 = var7.subtract(var6.scale(var7.dot(var6))).normalize();
      double var9 = (Math.PI * 2) / var1;
      double var11 = var2 % var1 * var9;
      var9 *= var4;
      Vec3 var13 = rotate(var0, var8, Math.sin(var11), Math.cos(var11));
      return new CelestialPose(var13, var8.cross(var13).scale(var9), var8, var11, var9);
   }

   static CelestialPose orbit(PlanetDefinition.Orbit var0, double var1, double var3) {
      double var5 = Math.toRadians(var0.inclination());
      Vec3 var7 = new Vec3(0.0, Math.cos(var5), Math.sin(var5));
      double var8 = (Math.PI * 2) / var0.period();
      double var10 = Math.toRadians(var0.phase()) + var3 % var0.period() * var8;
      double var12 = var0.eccentricity();
      double var14 = var10;

      for (int var16 = 0; var16 < 8 && var12 != 0.0; var16++) {
         var14 -= (var14 - var12 * Math.sin(var14) - var10) / (1.0 - var12 * Math.cos(var14));
      }

      double var33 = Math.sin(var14);
      double var18 = Math.cos(var14);
      double var20 = Math.sqrt(1.0 - var12 * var12);
      Vec3 var22 = new Vec3(1.0, 0.0, 0.0);
      Vec3 var23 = var7.cross(var22);
      Vec3 var24 = var22.scale(var1 * (var18 - var12)).add(var23.scale(var1 * var20 * var33));
      double var25 = var8 / (1.0 - var12 * var18);
      Vec3 var27 = var22.scale(-var1 * var33 * var25).add(var23.scale(var1 * var20 * var18 * var25));
      int var28 = var0.rotationPeriod();
      double var29 = var28 == 0 ? var8 : (Math.PI * 2) / var28;
      double var31 = var28 == 0 ? var10 : var3 % var28 * var29;
      return new CelestialPose(var24, var27, var7, var31, var29);
   }

   public static CelestialPose orbitingEarth(double var0, double var2, double var4, double var6, int var8) {
      Vec3 var9 = new Vec3(1.0, 1.0, 1.0).normalize();
      Vec3 var10 = new Vec3(-1.0, 2.0, -1.0).normalize();
      double var11 = (Math.PI * 2) / var8;
      double var13 = var2 % var8 * var11;
      Vec3 var15 = rotate(var10.scale(-var0), var9, Math.sin(var13), Math.cos(var13));
      double var16 = (var4 - 6000.0) % 24000.0 * 2.617993877991494E-4;
      return new CelestialPose(var15, var9.cross(var15).scale(var11), var9, var13 - var16, var11 - var6 * 2.617993877991494E-4);
   }

   CelestialPose around(CelestialPose var1) {
      return new CelestialPose(this.center.add(var1.center), this.velocity.add(var1.velocity), this.axis, Math.atan2(this.sin, this.cos), this.rate);
   }

   public Vec3 center() {
      return this.center;
   }

   public Vec3 toSpaceDirection(Vec3 var1) {
      return rotate(var1, this.axis, this.sin, this.cos);
   }

   public Vec3 toLocalDirection(Vec3 var1) {
      return rotate(var1, this.axis, -this.sin, this.cos);
   }

   public Matrix4f localFrom(CelestialPose var1) {
      Vec3 var2 = this.toLocalDirection(var1.toSpaceDirection(new Vec3(1.0, 0.0, 0.0)));
      Vec3 var3 = this.toLocalDirection(var1.toSpaceDirection(new Vec3(0.0, 1.0, 0.0)));
      Vec3 var4 = this.toLocalDirection(var1.toSpaceDirection(new Vec3(0.0, 0.0, 1.0)));
      return new Matrix4f(
         (float)var2.x,
         (float)var2.y,
         (float)var2.z,
         0.0F,
         (float)var3.x,
         (float)var3.y,
         (float)var3.z,
         0.0F,
         (float)var4.x,
         (float)var4.y,
         (float)var4.z,
         0.0F,
         0.0F,
         0.0F,
         0.0F,
         1.0F
      );
   }

   public Vec3 toSpace(Vec3 var1) {
      return this.center.add(this.toSpaceDirection(var1));
   }

   public Vec3 toLocal(Vec3 var1) {
      return this.toLocalDirection(var1.subtract(this.center));
   }

   public Vec3 toSpaceVelocity(Vec3 var1, Vec3 var2) {
      return this.toSpaceDirection(var2).add(this.frameVelocity(var1));
   }

   public Vec3 toLocalVelocity(Vec3 var1, Vec3 var2) {
      return this.toLocalDirection(var2.subtract(this.frameVelocity(var1)));
   }

   private Vec3 frameVelocity(Vec3 var1) {
      return this.velocity.add(this.axis.cross(this.toSpaceDirection(var1)).scale(this.rate));
   }

   private static Vec3 rotate(Vec3 var0, Vec3 var1, double var2, double var4) {
      return var2 == 0.0 && var4 == 1.0 ? var0 : var0.scale(var4).add(var1.cross(var0).scale(var2)).add(var1.scale(var1.dot(var0) * (1.0 - var4)));
   }
}
