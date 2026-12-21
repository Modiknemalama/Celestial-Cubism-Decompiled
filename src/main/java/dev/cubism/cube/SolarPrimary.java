package dev.cubism.cube;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.phys.Vec3;

public record SolarPrimary(int radius, double heatRange, double ignitionDistance, double gravity) {
   public Vec3 directionFrom(CelestialPose var1) {
      return var1.center().reverse().normalize();
   }

   CelestialBody body(Vec3 var1, double var2) {
      return new CelestialBody("sun", var1, this.radius, this.gravity, this.radius, var2, 2.0 * var2);
   }

   public double surfaceDistance(Vec3 var1) {
      double var2 = Math.max(0.0, Math.abs(var1.x) - this.radius);
      double var4 = Math.max(0.0, Math.abs(var1.y) - this.radius);
      double var6 = Math.max(0.0, Math.abs(var1.z) - this.radius);
      return Math.sqrt(var2 * var2 + var4 * var4 + var6 * var6);
   }

   public float exposure(Vec3 var1) {
      double var2 = Math.clamp(1.0 - this.surfaceDistance(var1) / this.heatRange, 0.0, 1.0);
      return (float)(var2 * var2);
   }

   public void heatPlayers(ServerLevel var1) {
      if (var1 == var1.getServer().overworld()) {
         SeamLayout var2 = SeamLayout.of(var1);
         if (var2 != null) {
            for (ServerPlayer var3 : var1.players()) {
               if (var3.isAlive() && !var3.isSpectator()) {
                  SeamLayout var5 = var2.gridAt(var3.getBlockX(), var3.getBlockZ());
                  int var6 = var5.regionAt(var3.getBlockX(), var3.getBlockZ());
                  if (var6 == SeamLayout.SPACE
                     && this.surfaceDistance(var5.pose(var1.getGameTime()).toSpace(var5.cubeOffset(var6, var3.getX(), var3.getY(), var3.getZ())))
                        <= this.ignitionDistance) {
                     var3.igniteForSeconds(4.0F);
                  }
               }
            }
         }
      }
   }
}
