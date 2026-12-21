package dev.cubism.client.debug;

import dev.cubism.client.SeamClient;
import dev.cubism.cube.SeamLayout;
import dev.cubism.debug.LoadTrace;
import dev.cubism.seam.SeamInteraction;
import java.util.Locale;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.phys.Vec3;

public final class DebugTrace {
   private static final double SLOW_FACTOR = 2.0;
   private static final long SLOW_MIN_NANOS = 25000000L;
   private static final double ENTITY_JUMP = 6.0;
   private static final double PAST_DIAGONAL = 3.0;
   private static double averageNanos;

   private DebugTrace() {
   }

   public static void frame(long var0) {
      if (averageNanos > 0.0 && var0 > 25000000L && var0 > averageNanos * 2.0) {
         LocalPlayer var2 = Minecraft.getInstance().player;
         LoadTrace.event(
            String.format(
               Locale.ROOT,
               "slow frame %.1f ms (avg %.1f) player=%s face=%d",
               var0 / 1000000.0,
               averageNanos / 1000000.0,
               var2 == null ? "-" : vec(var2.position()),
               var2 == null ? -1 : face(var2.getX(), var2.getZ())
            )
         );
      }

      averageNanos = averageNanos == 0.0 ? var0 : averageNanos * 0.95 + var0 * 0.05;
   }

   public static void fall(LocalPlayer var0) {
      SeamLayout var1 = SeamClient.layout;
      if (LoadTrace.active() && var1 != null && !var0.onGround() && !var0.getAbilities().flying) {
         Vec3 var2 = var0.getBoundingBox().getCenter();
         Vec3 var3 = var1.gravity.airGravity(var2.x, var2.y, var2.z);
         Vec3 var4 = var0.getDeltaMovement();
         LoadTrace.event(
            String.format(
               Locale.ROOT,
               "fall pos=%s face=%d vel=%s speed=%.3f pull=%s fallFlying=%b",
               vec(var0.position()),
               face(var0.getX(), var0.getZ()),
               vec(var4),
               var4.length(),
               var3 == null ? "down" : vec(var3),
               var0.isFallFlying()
            )
         );
      }
   }

   public static void entity(Entity var0, float var1) {
      SeamLayout var2 = SeamClient.layout;
      if (LoadTrace.active() && var2 != null) {
         Vec3 var3 = var0.position();
         Vec3 var4 = var0.tickCount == 0 ? var3 : new Vec3(var0.xOld, var0.yOld, var0.zOld);
         int var5 = face(var3.x, var3.z);
         int var6 = face(var4.x, var4.z);
         Vec3 var7 = var0.getBoundingBox().getCenter();
         String var8 = var4.distanceTo(var3) > 6.0
            ? "jump"
            : (var5 != var6 ? "oldInOtherRegion" : (var5 < 0 ? "noRegion" : (var2.crossingFace(var7.x, var7.y, var7.z, 3.0) >= 0 ? "pastDiagonal" : null)));
         Vec3 var9 = Minecraft.getInstance().gameRenderer.getMainCamera().getPosition();
         boolean var10 = var5 >= 0 && var5 != face(var9.x, var9.z);
         if (var8 == null && var10 && var0.tickCount == 0 && var0.level().getGameTime() % 20L == 0L) {
            var8 = "notTicking";
         }

         if (var8 != null) {
            LoadTrace.event(
               String.format(
                  Locale.ROOT,
                  "entity %s %s id=%d pos=%s old=%s face=%d oldFace=%d age=%d partial=%.2f camera=%s cameraFace=%d",
                  var8,
                  EntityType.getKey(var0.getType()),
                  var0.getId(),
                  vec(var3),
                  vec(var4),
                  var5,
                  var6,
                  var0.tickCount,
                  var1,
                  vec(var9),
                  face(var9.x, var9.z)
               )
            );
         }
      }
   }

   private static int face(double var0, double var2) {
      SeamLayout var4 = SeamClient.layout;
      return var4 == null ? -1 : SeamInteraction.regionFace(var4, var0, var2);
   }

   private static String vec(Vec3 var0) {
      return String.format(Locale.ROOT, "(%.2f, %.2f, %.2f)", var0.x, var0.y, var0.z);
   }
}
