package dev.cubism.extended;

import dev.cubism.cube.CelestialExtension;
import dev.cubism.cube.CelestialPose;
import dev.cubism.cube.CelestialWorlds;
import dev.cubism.cube.MoonOrbit;
import dev.cubism.cube.PlanetTeleport;
import dev.cubism.cube.SeamLayout;
import dev.cubism.cube.SolarPrimary;
import dev.cubism.cube.TerminusTerrain;
import dev.cubism.end.EndPlanet;
import java.util.List;
import net.minecraft.core.Holder.Reference;
import net.minecraft.core.HolderLookup.Provider;
import net.minecraft.core.HolderLookup.RegistryLookup;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.biome.BiomeSource;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.RegisterEvent;

public final class CubismExtended implements CelestialExtension {
   private static final int EARTH_YEAR = 2400000;
   private static final CelestialWorlds.Definition MOON = new CelestialWorlds.Definition(
      "moon", 96, 8, 1048576, "lunar_highlands", false, new Vec3(1.0, 0.75, 0.5), 1.0, 48000
   );
   private static final SolarPrimary SUN = new SolarPrimary(384, 2048.0, 96.0, 2.0);

   public static void register(IEventBus var0) {
      PlanetMaterials.register(var0);
      TerminusTerrain.register(var0);
      var0.addListener((RegisterEvent var0x) -> var0x.register(
         Registries.BIOME_SOURCE, var0xx -> var0xx.register(ResourceLocation.fromNamespaceAndPath("cubism", "lunar_surface"), LunarBiomeSource.CODEC)
      ));
      MoonOrbit.register();
      PlanetTeleport.register();
      EndPlanet.register();
   }

   @Override
   public List<CelestialWorlds.Definition> companions() {
      return List.of(MOON);
   }

   @Override
   public BiomeSource companionBiomes(SeamLayout var1, Provider var2) {
      RegistryLookup var3 = var2.lookupOrThrow(Registries.BIOME);
      Reference var4 = var3.getOrThrow(MOON.biome());
      Reference var5 = var3.getOrThrow(ResourceKey.create(Registries.BIOME, ResourceLocation.fromNamespaceAndPath("cubism", "lunar_maria")));
      return new LunarBiomeSource(var4, var5, var1.offsetX(0), var1.spacing, var1.radius);
   }

   @Override
   public CelestialPose homePose(SeamLayout var1, double var2, double var4, double var6) {
      return CelestialPose.orbitingEarth(8192.0 + 2.0 * var1.stratosphereTop(), var2, var4, var6, 2400000);
   }

   @Override
   public SolarPrimary sun() {
      return SUN;
   }
}
