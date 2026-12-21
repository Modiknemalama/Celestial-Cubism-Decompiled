package dev.cubism.time;

import dev.cubism.cube.CelestialPose;
import dev.cubism.cube.CelestialWorlds;
import dev.cubism.cube.SeamLayout;
import it.unimi.dsi.fastutil.ints.Int2IntOpenHashMap;
import java.util.function.Supplier;
import net.minecraft.util.Mth;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix3f;

public final class CubeTime {
   public static final int DAY_TICKS = 24000;
   private static final int NOON = 6000;
   public static final int EDGE_BLEND = 32;
   private static final int DARKEN_STEP = 20;
   private static final double[] AXIS = new double[]{1.0 / Math.sqrt(3.0), 1.0 / Math.sqrt(3.0), 1.0 / Math.sqrt(3.0)};
   private static final double[] U = new double[]{-1.0 / Math.sqrt(6.0), 2.0 / Math.sqrt(6.0), -1.0 / Math.sqrt(6.0)};
   private static final double[] V = new double[]{-1.0 / Math.sqrt(2.0), 0.0, 1.0 / Math.sqrt(2.0)};

   private CubeTime() {
   }

   public static int offsetTicks(SeamLayout var0, double var1, double var3, double var5) {
      return offsetTicks(var0, var1, var3, var5, 0.0);
   }

   public static int offsetTicks(SeamLayout var0, double var1, double var3, double var5, double var7) {
      int var9 = var0.regionOrFace(Mth.floor(var1), Mth.floor(var5));
      double[] var10 = surfaceNormal(var0, var1, var3, var5);
      double var11 = var10[0];
      double var13 = var10[1];
      double var15 = var10[2];
      int[] var17 = var0.rotation(var9);
      Vec3 var18 = new Vec3(
         var17[0] * var11 + var17[1] * var13 + var17[2] * var15,
         var17[3] * var11 + var17[4] * var13 + var17[5] * var15,
         var17[6] * var11 + var17[7] * var13 + var17[8] * var15
      );
      if (!var0.isCompanion()) {
         double var26 = Math.atan2(var18.x * V[0] + var18.y * V[1] + var18.z * V[2], var18.x * U[0] + var18.y * U[1] + var18.z * U[2]);
         return (int)Math.round(-var26 / (Math.PI * 2) * 24000.0);
      } else {
         CelestialPose var19 = var0.pose(var7);
         Vec3 var20 = var19.toSpaceDirection(var18).normalize();
         Vec3 var21 = sunDirection(var0, var7);
         double var22 = Math.acos(Math.clamp(var20.dot(var21) * Math.sqrt(1.5), -1.0, 1.0)) * 24000.0 / (Math.PI * 2);
         double var24 = var21.cross(new Vec3(AXIS[0], AXIS[1], AXIS[2])).dot(var20) >= 0.0 ? -1.0 : 1.0;
         return (int)Math.round(6000.0 + var24 * var22 - var0.solarTicks(var7) % 24000.0);
      }
   }

   public static double[] surfaceNormal(SeamLayout var0, double var1, double var3, double var5) {
      int var7 = var0.regionOrFace(Mth.floor(var1), Mth.floor(var5));
      double var8 = var0.radius - 32;
      double var10 = beyond(var1 - var0.offsetX(var7) - 0.5, var8);
      double var12 = beyond(var3 - var0.offsetY(var7) - 0.5, var8);
      double var14 = beyond(var5 - var0.offsetZ(var7) - 0.5, var8);
      if (var10 == 0.0 && var12 == 0.0 && var14 == 0.0) {
         var12 = 1.0;
      }

      return new double[]{var10, var12, var14};
   }

   private static double beyond(double var0, double var2) {
      return var0 - Mth.clamp(var0, -var2, var2);
   }

   public static Matrix3f celestial(SeamLayout var0, int var1, double var2) {
      CelestialPose var4 = var0.pose(var2);
      Vec3 var5 = sunDirection(var0, var2);
      Vec3 var6 = var5.cross(new Vec3(AXIS[0], AXIS[1], AXIS[2])).normalize();
      Vec3 var7 = var6.cross(var5);
      Vec3 var8 = var4.toLocalDirection(var6);
      Vec3 var9 = var4.toLocalDirection(var5);
      Vec3 var10 = var4.toLocalDirection(var7);
      int[] var11 = var0.rotation(var1);
      Matrix3f var12 = new Matrix3f();

      for (int var13 = 0; var13 < 3; var13++) {
         var12.setRowColumn(var13, 0, (float)(var11[var13] * var8.x + var11[3 + var13] * var8.y + var11[6 + var13] * var8.z));
         var12.setRowColumn(var13, 1, (float)(var11[var13] * var9.x + var11[3 + var13] * var9.y + var11[6 + var13] * var9.z));
         var12.setRowColumn(var13, 2, (float)(var11[var13] * var10.x + var11[3 + var13] * var10.y + var11[6 + var13] * var10.z));
      }

      return var12;
   }

   public static Vec3 sunDirection(SeamLayout var0, double var1) {
      if (CelestialWorlds.SUN != null) {
         return CelestialWorlds.SUN.directionFrom(var0.pose(var1));
      }

      double var3 = (var0.solarTicks(var1) - 6000.0) * 2.0 * Math.PI / 24000.0;
      double var5 = Math.cos(var3);
      double var7 = Math.sin(var3);
      return new Vec3(var5 * U[0] + var7 * V[0], var5 * U[1] + var7 * V[1], var5 * U[2] + var7 * V[2]);
   }

   public static int ticksToMorning(SeamLayout var0, long var1, Vec3 var3, long var4) {
      return Math.floorMod(-(var1 + offsetTicks(var0, var3.x, var3.y, var3.z, var4)), 24000);
   }

   public static void at(Level var0, double var1, double var3, double var5, Runnable var7) {
      at(var0, var1, var3, var5, () -> {
         var7.run();
         return null;
      });
   }

   public static <T> T at(Level var0, double var1, double var3, double var5, Supplier<T> var7) {
      CubeTimeLevel var8 = (CubeTimeLevel)var0;
      CubeTime.State var9 = var8.cubism$cubeTime();
      SeamLayout var10 = var9 == null ? null : SeamLayout.at(var0, Mth.floor(var1), Mth.floor(var5));
      if (var10 == null) {
         return (T)var7.get();
      }

      int var11 = offsetTicks(var10, var1, var3, var5, var0.getGameTime());
      int var12 = var8.cubism$skyDarken();
      var8.cubism$setSkyDarken(var9.darken(var11));

      try {
         return var9.sampleAt(var0.getLevelData().getDayTime() + var11, var7);
      } finally {
         var8.cubism$setSkyDarken(var12);
      }
   }

   public static int darkenAt(Level var0, double var1, double var3, double var5) {
      CubeTime.State var7 = ((CubeTimeLevel)var0).cubism$cubeTime();
      SeamLayout var8 = var7 == null ? null : SeamLayout.at(var0, Mth.floor(var1), Mth.floor(var5));
      return var8 == null ? var0.getSkyDarken() : var7.darken(offsetTicks(var8, var1, var3, var5, var0.getGameTime()));
   }

   public static final class State {
      private final Level level;
      private final Int2IntOpenHashMap darkenByOffset = new Int2IntOpenHashMap();
      private long darkenTick = Long.MIN_VALUE;
      private long baseDayTime = Long.MIN_VALUE;
      private long forcedTicks;
      private boolean forced;

      public State(Level var1) {
         this.level = var1;
      }

      public long dayTime(long var1) {
         return this.forced ? this.forcedTicks : var1;
      }

      public <T> T sampleAt(long var1, Supplier<T> var3) {
         long var4 = this.forcedTicks;
         boolean var6 = this.forced;
         this.forcedTicks = var1;
         this.forced = true;

         try {
            return (T)var3.get();
         } finally {
            this.forcedTicks = var4;
            this.forced = var6;
         }
      }

      private int darken(int var1) {
         long var2 = this.level.getLevelData().getDayTime();
         if (this.level.getGameTime() != this.darkenTick || var2 != this.baseDayTime) {
            this.darkenTick = this.level.getGameTime();
            this.baseDayTime = var2;
            this.darkenByOffset.clear();
         }

         int var4 = Math.floorMod(Math.round(var1 / 20.0F) * 20, 24000);
         return this.darkenByOffset.computeIfAbsent(var4, var3 -> {
            double var4x = 1.0 - this.level.getRainLevel(1.0F) * 5.0 / 16.0;
            double var6 = 1.0 - this.level.getThunderLevel(1.0F) * 5.0 / 16.0;
            float var8 = this.level.dimensionType().timeOfDay(var2 + var3) * (float) (Math.PI * 2);
            double var9 = 0.5 + 2.0 * Mth.clamp(Mth.cos(var8), -0.25, 0.25);
            return (int)((1.0 - var9 * var4x * var6) * 11.0);
         });
      }
   }
}
