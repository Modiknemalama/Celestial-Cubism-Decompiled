package dev.cubism.cube;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

public final class CubeGravity {
   private static final double SURFACE_FIELD_BLEND = 8.0;
   private static final double BOX_DIAGONAL = Math.sqrt(3.0);
   private final SeamLayout layout;
   private final SolarSystem solarSystem;
   private volatile CubeGravity.@Nullable TimedSystem recentSystem;
   private volatile CubeGravity.@Nullable FieldSnapshot recentField;
   public static final int MIN_TURN_RADIUS = 12;
   private static final double FLIGHT_RADIUS_RATE = 0.5;
   private static final double EXOSPHERE_CORNER_GAP = 20.0;

   CubeGravity(SeamLayout var1, SolarSystem var2) {
      this.layout = var1;
      this.solarSystem = var2;
   }

   public SolarSystem solarSystem() {
      return this.solarSystem;
   }

   public SolarSystem solarSystem(double var1) {
      MoonOrbit.Clock var3 = this.layout.moonClock();
      double var4 = this.layout.solarTicks(var1);
      CubeGravity.TimedSystem var6 = this.recentSystem;
      if (var6 != null && var6.ticks() == var1 && var6.solarTicks() == var4 && var6.clock() == var3) {
         return var6.system();
      }

      SolarSystem var7 = SolarSystem.at(this.layout, this.solarSystem, var1);
      this.recentSystem = new CubeGravity.TimedSystem(var1, var4, var3, var7);
      return var7;
   }

   public int turnRadius() {
      return Math.max(12, this.layout.edgeRounding());
   }

   public double exosphereRadius() {
      return Math.sqrt(3.0) * this.layout.stratosphereTop() + 20.0;
   }

   public double flightRadius(double var1) {
      return this.turnRadius() + 0.5 * Math.max(0.0, var1 - this.layout.radius);
   }

   public @Nullable Vec3 airGravity(double var1, double var3, double var5) {
      return this.airGravity(var1, var3, var5, this.turnRadius());
   }

   public @Nullable Vec3 airGravity(double var1, double var3, double var5, double var7) {
      int var9 = Mth.floor(var1);
      if (!this.layout.inRegion(var9, Mth.floor(var5))) {
         return null;
      }

      double var10 = var1 - this.layout.offsetX(this.layout.faceIndexAt(var9)) - 0.5;
      double var12 = var3 - this.layout.centerY - 0.5;
      double var14 = var5 - 0.5;
      double var16 = levelCore(Math.abs(var10), Math.abs(var12), Math.abs(var14), var7);
      double var18 = var10 - Math.clamp(var10, -var16, var16);
      double var20 = var12 - Math.clamp(var12, -var16, var16);
      double var22 = var14 - Math.clamp(var14, -var16, var16);
      return var20 > 0.0 && var18 * var18 + var22 * var22 < 1.0E-6 * var20 * var20 ? null : levelNormal(var18, var20, var22);
   }

   private static @Nullable Vec3 levelNormal(double var0, double var2, double var4) {
      double var6 = var0 * Math.sqrt(Math.abs(var0));
      double var8 = var2 * Math.sqrt(Math.abs(var2));
      double var10 = var4 * Math.sqrt(Math.abs(var4));
      double var12 = Math.sqrt(var6 * var6 + var8 * var8 + var10 * var10);
      return var12 < 1.0E-12 ? null : new Vec3(-var6 / var12, -var8 / var12, -var10 / var12);
   }

   private @Nullable Vec3 boxPull(double var1, double var3, double var5, double var7) {
      double var9 = levelCore(Math.abs(var1), Math.abs(var3), Math.abs(var5), var7);
      return levelNormal(var1 - Math.clamp(var1, -var9, var9), var3 - Math.clamp(var3, -var9, var9), var5 - Math.clamp(var5, -var9, var9));
   }

   public Vec3 spacePull(Vec3 var1) {
      return this.spacePull(var1, 0.0);
   }

   public Vec3 spacePull(Vec3 var1, double var2) {
      CelestialPose var4 = this.layout.pose(var2);
      Vec3 var5 = var4.toSpace(var1);
      Vec3 var6 = Vec3.ZERO;

      for (CubeGravity.Source var7 : this.sources(var2)) {
         Vec3 var9 = var7.pull(var5);
         if (var9 != Vec3.ZERO) {
            var6 = var6.add(var9);
         }
      }

      return var4.toLocalDirection(var6);
   }

   public List<CubeGravity.Contribution> contributions(Vec3 var1, double var2) {
      CelestialPose var4 = this.layout.pose(var2);
      Vec3 var5 = var4.toSpace(var1);
      ArrayList var6 = new ArrayList();

      for (CubeGravity.Source var7 : this.sources(var2)) {
         var6.add(new CubeGravity.Contribution(var7.body(), var4.toLocalDirection(var7.pull(var5)), var5.distanceTo(var7.body().center())));
      }

      return var6;
   }

   private List<CubeGravity.Source> sources(double var1) {
      SeamLayout var3 = this.layout.systemRoot();
      CubeGravity var4 = var3.gravity;
      CelestialPose var5 = var3.pose(var1);
      CubeGravity.FieldSnapshot var6 = var4.recentField;
      if (var6 != null && var6.rootPose() == var5) {
         return var6.sources();
      }

      ArrayList var7 = new ArrayList(var3.grids().size() + 2);
      var7.add(var4.source(var5));

      for (SeamLayout var8 : var3.grids()) {
         if (var8.gravity.solarSystem.home().gravity() != 0.0) {
            var7.add(var8.gravity.source(var8.pose(var1)));
         }
      }

      if (var3.hasSpace() && CelestialWorlds.SUN != null) {
         var7.add(new CubeGravity.Source(null, CelestialPose.IDENTITY, CelestialWorlds.SUN.body(Vec3.ZERO, var5.center().length())));
      }

      CubeGravity.FieldSnapshot var10 = new CubeGravity.FieldSnapshot(var5, List.copyOf(var7));
      var4.recentField = var10;
      return var10.sources();
   }

   private CubeGravity.Source source(CelestialPose var1) {
      return new CubeGravity.Source(this, var1, this.solarSystem.home().at(var1.center()));
   }

   public Vec3 homePull(Vec3 var1) {
      return this.homePull(var1, this.turnRadius(), this.radialBlend(var1));
   }

   public double radialBlend(Vec3 var1) {
      return CelestialBody.smoothstep((boxLevel(var1) - this.radialTransitionStart()) / (this.radialTransitionEnd() - this.radialTransitionStart()));
   }

   public double radialTransitionStart() {
      return this.layout.isCompanion() ? this.layout.radius + 48.0 : this.layout.stratosphereTop();
   }

   public double radialTransitionEnd() {
      return this.radialTransitionStart() + 96.0;
   }

   private Vec3 homePull(Vec3 var1, double var2, double var4) {
      if (var4 >= 1.0) {
         return this.solarSystem.home().radialPull(var1);
      }

      Vec3 var6 = this.boxPull(var1.x, var1.y, var1.z, var2);
      if (var6 == null) {
         return Vec3.ZERO;
      }

      if (var4 <= 0.0) {
         return var6.scale(this.solarSystem.home().gravity());
      }

      Vec3 var7 = this.solarSystem.home().radialPull(var1);
      Vec3 var8 = var6.lerp(var1.normalize().reverse(), var4).normalize();
      double var9 = this.solarSystem.home().gravity();
      return var8.scale(var9 + var4 * (var7.length() - var9));
   }

   private static double boxLevel(Vec3 var0) {
      return Math.max(Math.abs(var0.x), Math.max(Math.abs(var0.y), Math.abs(var0.z)));
   }

   public @Nullable Vec3 sharedPullAt(int var1, double var2, double var4, double var6, double var8) {
      if (var1 >= 0 && this.layout.hasSpace()) {
         Vec3 var10 = this.layout.cubeOffset(var1, var2, var4, var6);
         if (var1 == SeamLayout.SPACE) {
            return this.spacePull(var10, var8);
         }

         double var11 = boxLevel(var10) - this.radialTransitionStart();
         boolean var13 = HollowTerrain.hasMass(this.layout);
         if (var11 <= 0.0 && !var13) {
            return null;
         }

         Vec3 var14 = this.spacePull(var10, var8);
         if (!var13 && var11 < 8.0) {
            int[] var15 = this.layout.rotation(var1);
            Vec3 var16 = new Vec3(-var15[1], -var15[4], -var15[7]);
            var14 = var16.lerp(var14, CelestialBody.smoothstep(var11 / 8.0));
         }

         int[] var17 = this.layout.rotation(var1);
         return new Vec3(
            var17[0] * var14.x + var17[3] * var14.y + var17[6] * var14.z,
            var17[1] * var14.x + var17[4] * var14.y + var17[7] * var14.z,
            var17[2] * var14.x + var17[5] * var14.y + var17[8] * var14.z
         );
      } else {
         return null;
      }
   }

   public @Nullable Vec3 pullAt(double var1, double var3, double var5, double var7, double var9) {
      int var11 = this.layout.regionAt(Mth.floor(var1), Mth.floor(var5));
      Vec3 var12 = this.sharedPullAt(var11, var1, var3, var5, var9);
      if (var12 != null) {
         return var12.lengthSqr() < 1.0E-6 ? null : var12.normalize();
      } else {
         return this.airGravity(var1, var3, var5, var7);
      }
   }

   private static double levelCore(double var0, double var2, double var4, double var6) {
      double var8 = Math.max(var0, Math.max(var2, var4));
      if (var6 <= 0.0) {
         return var8 - 1.0E-6;
      }

      double var10 = Math.max(Math.min(var0, var2), Math.min(Math.max(var0, var2), var4));
      if (var10 <= var8 - var6) {
         return var8 - var6;
      }

      if (power(var0) + power(var2) + power(var4) <= power(var6)) {
         return 0.0;
      }

      double var12 = Math.max(0.0, var8 - var6);
      double var14 = var8;

      for (int var16 = 0; var16 < 40; var16++) {
         double var17 = (var12 + var14) * 0.5;
         if (boxPower(var0, var2, var4, var17) > power(var6)) {
            var12 = var17;
         } else {
            var14 = var17;
         }
      }

      return (var12 + var14) * 0.5;
   }

   private static double boxPower(double var0, double var2, double var4, double var6) {
      return power(Math.max(var0 - var6, 0.0)) + power(Math.max(var2 - var6, 0.0)) + power(Math.max(var4 - var6, 0.0));
   }

   private static double power(double var0) {
      return var0 * var0 * Math.sqrt(var0);
   }

   public record Contribution(CelestialBody body, Vec3 pull, double distance) {
   }

   private record FieldSnapshot(CelestialPose rootPose, List<CubeGravity.Source> sources) {
   }

   private record Source(@Nullable CubeGravity gravity, CelestialPose pose, CelestialBody body) {
      Vec3 pull(Vec3 var1) {
         Vec3 var2 = var1.subtract(this.body.center());
         if (var2.lengthSqr() >= this.body.fadeEnd() * this.body.fadeEnd()) {
            return Vec3.ZERO;
         } else {
            return this.gravity != null && !(CubeGravity.boxLevel(var2) >= this.gravity.radialTransitionEnd() * CubeGravity.BOX_DIAGONAL)
               ? this.pose.toSpaceDirection(this.gravity.homePull(this.pose.toLocalDirection(var2)))
               : this.body.radialPull(var1);
         }
      }
   }

   private record TimedSystem(double ticks, double solarTicks, MoonOrbit.Clock clock, SolarSystem system) {
   }
}
