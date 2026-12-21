package dev.cubism.client;

import dev.cubism.cube.SeamLayout;
import dev.cubism.seam.SeamInteraction;
import java.util.Map;
import java.util.WeakHashMap;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.vehicle.AbstractMinecart;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

public final class CrossingCarts {
   private static final Map<AbstractMinecart, CrossingCarts.Easing> EASING = new WeakHashMap<>();
   private static final int MAX_TICKS = 200;
   private static final int MAX_COAST = 2;

   private CrossingCarts() {
   }

   public static boolean overGap(AbstractMinecart var0) {
      CrossingCarts.Easing var1 = EASING.get(var0);
      return var1 != null && !var1.onRail && var0.tickCount - var1.since <= 200;
   }

   public static void easing(AbstractMinecart var0, @Nullable Vec3 var1) {
      CrossingCarts.Easing var2 = new CrossingCarts.Easing(var0.tickCount);
      var1 = var1 == null ? null : acrossEdge(var0, var1);
      if (var1 != null && var1.lengthSqr() >= 1.0E-6) {
         var2.point(var1.normalize());
      }

      EASING.put(var0, var2);
   }

   public static void coast(AbstractMinecart var0) {
      CrossingCarts.Easing var1 = EASING.get(var0);
      if (var1 != null) {
         if (var0.tickCount - var1.since > 200) {
            EASING.remove(var0);
         } else {
            Vec3 var2 = new Vec3(var0.lerpTargetX(), var0.lerpTargetY(), var0.lerpTargetZ());
            boolean var3 = var2.distanceToSqr(var0.position()) > 1.0E-8;
            if (var1.stopped) {
               if (!var3 || var2.equals(var1.beforeCoast)) {
                  return;
               }

               var1.stopped = false;
            }

            Vec3 var4 = var0.position().subtract(new Vec3(var0.xo, var0.yo, var0.zo));
            if (var4.lengthSqr() >= 1.0E-6 && var1.coasted == 0) {
               var1.step = var4;
            } else if (var3) {
               var1.coasted = 0;
            } else if (var1.coasted < 2 && var1.step.lengthSqr() >= 1.0E-6) {
               if (var1.coasted++ == 0) {
                  var1.beforeCoast = var0.position();
               }

               var0.setPos(var0.position().add(var1.step));
            } else if (var1.coasted == 2) {
               var1.coasted = 0;
               var1.step = Vec3.ZERO;
               var1.stopped = true;
               var0.lerpTo(var1.beforeCoast.x, var1.beforeCoast.y, var1.beforeCoast.z, var0.getYRot(), var0.getXRot(), 1);
            }
         }
      }
   }

   private static Vec3 acrossEdge(AbstractMinecart var0, Vec3 var1) {
      SeamLayout var2 = SeamLayout.of(var0);
      Vec3 var3 = var0.getBoundingBox().getCenter();
      int var4 = var2 == null ? -1 : SeamInteraction.regionFace(var2, var3.x, var3.z);
      Vec3 var5 = var4 >= 0 && var4 != SeamLayout.SPACE ? var2.gravity.airGravity(var3.x, var3.y, var3.z, var2.edgeRounding()) : null;
      Vec3 var6 = var5 == null ? Vec3.ZERO : var5.cross(new Vec3(0.0, 1.0, 0.0));
      if (var6.lengthSqr() < 1.0E-4) {
         return var1;
      }

      Vec3 var7 = var6.cross(var5).normalize();
      double var8 = var1.dot(var7);
      if (Math.abs(var8) < 1.0E-4) {
         return var1;
      }

      var7 = var7.scale(Math.signum(var8));
      Vec3 var10 = new Vec3(var5.x, 0.0, var5.z).normalize().scale(-Math.signum(var7.y));
      return var7.add(var10.scale(0.001));
   }

   public static void updatePose(AbstractMinecart var0, boolean var1) {
      CrossingCarts.Easing var2 = EASING.get(var0);
      if (var2 != null) {
         var2.onRail |= var1;
         if (!var2.onRail && var0.tickCount - var2.since <= 200) {
            Vec3 var3 = acrossEdge(var0, var0.position().subtract(new Vec3(var0.xOld, var0.yOld, var0.zOld)));
            if (var3.lengthSqr() >= 1.0E-6) {
               var3 = var3.normalize();
               if (var2.way != null && var3.dot(var2.way) < 0.0) {
                  var3 = var3.scale(-1.0);
               }

               var2.point(var3);
            }
         }
      }
   }

   public static float yaw(AbstractMinecart var0, float var1) {
      CrossingCarts.Easing var2 = EASING.get(var0);
      return overGap(var0) && !Float.isNaN(var2.yRot) ? var2.yRot : var1;
   }

   public static float pitch(AbstractMinecart var0, float var1) {
      CrossingCarts.Easing var2 = EASING.get(var0);
      return overGap(var0) && !Float.isNaN(var2.yRot) ? var2.xRot : var1;
   }

   private static final class Easing {
      private final int since;
      private float yRot = Float.NaN;
      private float xRot;
      private Vec3 step = Vec3.ZERO;
      private int coasted;
      private Vec3 beforeCoast = Vec3.ZERO;
      private boolean stopped;
      private boolean onRail;
      private @Nullable Vec3 way;

      private Easing(int var1) {
         this.since = var1;
      }

      private void point(Vec3 var1) {
         this.way = var1;
         this.yRot = (float)Math.toDegrees(Math.atan2(var1.z, var1.x));
         this.xRot = (float)Math.toDegrees(Math.asin(Mth.clamp(var1.y, -1.0, 1.0)));
      }
   }
}
