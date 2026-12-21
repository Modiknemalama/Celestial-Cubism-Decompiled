package dev.cubism.cube;

import java.util.List;
import java.util.Objects;
import net.minecraft.core.HolderLookup.Provider;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.level.biome.BiomeSource;
import net.minecraft.world.level.biome.FixedBiomeSource;

public interface CelestialExtension {
   List<CelestialWorlds.Definition> companions();

   default BiomeSource companionBiomes(SeamLayout var1, Provider var2) {
      CelestialWorlds.Definition var3 = Objects.requireNonNull(var1.celestialDefinition());
      return new FixedBiomeSource(var2.lookupOrThrow(Registries.BIOME).getOrThrow(var3.biome()));
   }

   CelestialPose homePose(SeamLayout var1, double var2, double var4, double var6);

   SolarPrimary sun();
}
