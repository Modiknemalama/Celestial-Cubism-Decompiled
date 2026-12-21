package dev.cubism.cube;

import java.util.ArrayList;
import java.util.List;
import java.util.stream.Stream;
import net.minecraft.world.phys.Vec3;

public record SolarSystem(CelestialBody home, List<CelestialBody> companions) {
   static final double RADIAL_TRANSITION_SPAN = 96.0;

   public SolarSystem(CelestialBody home, List<CelestialBody> companions) {
      companions = List.copyOf(companions);
      this.companions = companions;
      this.home = home;
   }

   static SolarSystem forLayout(SeamLayout var0, List<CelestialWorlds.Definition> var1) {
      double var2 = var0.stratosphereTop();
      double var4 = var2 + 96.0;
      List<CelestialBody> var6 = var0.hasSpace() ? var1.stream().map(var1x -> var1x.body(var0)).toList() : List.of();
      double var7 = var6.stream().mapToDouble(var0x -> var0x.center().length()).max().orElse(3.5 * var2 + 640.0);
      int var9 = var6.stream().mapToInt(CelestialBody::radius).max().orElse(96);
      CelestialBody var10 = new CelestialBody("home", Vec3.ZERO, var0.radius, 1.0, var4, var7, var7 + 6.0 * var9);
      return new SolarSystem(var10, var6);
   }

   static SolarSystem fromCompanion(CelestialWorlds.Definition var0, SeamLayout var1) {
      SolarSystem var2 = var1.gravity.solarSystem();
      CelestialBody var3 = var0.body(var1);
      List<CelestialBody> var4 = Stream.concat(Stream.of(var2.home()), var2.companions().stream())
         .filter(var1x -> !var1x.id().equals(var3.id()))
         .map(var1x -> var1x.at(var1x.center().subtract(var3.center())))
         .toList();
      return new SolarSystem(var3.at(Vec3.ZERO), var4);
   }

   static SolarSystem at(SeamLayout var0, SolarSystem var1, double var2) {
      SeamLayout var4 = var0.systemRoot();
      if (var4.hasSpace() && (!var4.grids().isEmpty() || CelestialWorlds.SUN != null)) {
         CelestialPose var5 = var0.pose(var2);
         SolarSystem var6 = var4.gravity.solarSystem();
         ArrayList<CelestialBody> var7 = new ArrayList<>();
         if (var0 != var4) {
            var7.add(var6.home().at(var5.toLocal(var4.pose(var2).center())));
         }

         for (int var8 = 0; var8 < var4.grids().size(); var8++) {
            SeamLayout var9 = var4.grids().get(var8);
            if (!var9.gridId().equals(var0.gridId())) {
               var7.add(var6.companions().get(var8).at(var5.toLocal(var9.pose(var2).center())));
            }
         }

         if (CelestialWorlds.SUN != null) {
            var7.add(CelestialWorlds.SUN.body(var5.toLocal(Vec3.ZERO), var4.pose(var2).center().length()));
         }

         return new SolarSystem(var1.home(), var7);
      } else {
         return var1;
      }
   }
}
