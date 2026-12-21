package dev.cubism.worldgen;

import com.mojang.serialization.JsonOps;
import dev.cubism.cube.CelestialWorlds;
import dev.cubism.cube.MarsTerrain;
import dev.cubism.cube.SeamLayout;
import dev.cubism.cube.TerminusTerrain;
import java.util.Map;
import java.util.Objects;
import java.util.concurrent.ConcurrentHashMap;
import net.minecraft.core.RegistryAccess;
import net.minecraft.core.Holder.Reference;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.RegistryOps;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.biome.BiomeSource;
import net.minecraft.world.level.levelgen.NoiseBasedChunkGenerator;
import net.minecraft.world.level.levelgen.NoiseGeneratorSettings;
import net.minecraft.world.level.levelgen.RandomState;
import org.jspecify.annotations.Nullable;

public record GridWorldgen(NoiseBasedChunkGenerator generator, RandomState randomState, long seed) {
   private static final Map<SeamLayout, GridWorldgen> GENERATORS = new ConcurrentHashMap<>();

   public static void register(ServerLevel var0, SeamLayout var1) {
      RegistryAccess var2 = var0.registryAccess();

      for (SeamLayout var3 : var1.grids()) {
         CelestialWorlds.Definition var5 = Objects.requireNonNull(var3.celestialDefinition());
         Reference var6 = var2.lookupOrThrow(Registries.NOISE_SETTINGS).getOrThrow(var5.noiseSettings());
         BiomeSource var7 = TerminusTerrain.isTerminus(var3)
            ? new TerminusBiomeSource(var3, var0.getSeed(), var2.lookupOrThrow(Registries.BIOME))
            : (
               MarsTerrain.isMars(var3)
                  ? new MarsBiomeSource(var3, var2.lookupOrThrow(Registries.BIOME))
                  : (
                     var5.custom() == null
                        ? Objects.requireNonNull(CelestialWorlds.EXTENSION).companionBiomes(var3, var2)
                        : (BiomeSource)BiomeSource.CODEC
                           .parse(RegistryOps.create(JsonOps.INSTANCE, var2), var5.custom().biomeSource())
                           .getOrThrow(var1x -> new IllegalArgumentException("Invalid biome_source for " + var5.id() + ": " + var1x))
                  )
            );
         NoiseBasedChunkGenerator var8 = new NoiseBasedChunkGenerator(var7, var6);
         RandomState var9 = RandomState.create((NoiseGeneratorSettings)var6.value(), var2.lookupOrThrow(Registries.NOISE), var0.getSeed());
         ((CubeSettings.Holder)var8).cubism$setLayout(var3);
         ((SeamRandomState)(Object)var9).cubism$enableSeams(var3);
         GENERATORS.put(var3, new GridWorldgen(var8, var9, var0.getSeed()));
      }
   }

   public static @Nullable GridWorldgen of(SeamLayout var0) {
      return GENERATORS.get(var0);
   }

   public static void clear() {
      GENERATORS.clear();
   }
}
