package dev.cubism.cube;

import com.google.gson.JsonElement;
import com.google.gson.JsonParser;
import com.mojang.serialization.JsonOps;
import dev.cubism.extended.CubismExtended;
import io.netty.buffer.ByteBuf;
import java.util.List;
import java.util.Objects;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.levelgen.NoiseBasedChunkGenerator;
import net.minecraft.world.level.levelgen.NoiseGeneratorSettings;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

public final class CelestialWorlds {
   public static final @Nullable CelestialExtension EXTENSION = new CubismExtended();
   public static final List<CelestialWorlds.Definition> COMPANIONS = EXTENSION == null ? List.of() : List.copyOf(EXTENSION.companions());
   public static final @Nullable SolarPrimary SUN = EXTENSION == null ? null : EXTENSION.sun();

   private CelestialWorlds() {
   }

   public static CelestialWorlds.@Nullable Definition forGenerator(NoiseBasedChunkGenerator var0) {
      for (CelestialWorlds.Definition var1 : COMPANIONS) {
         if (var0.generatorSettings().is(var1.noiseSettings())) {
            return var1;
         }
      }

      return null;
   }

   public record Definition(
      String name,
      int radius,
      int rounding,
      int storageX,
      String biomeName,
      boolean atmosphere,
      Vec3 direction,
      double distanceScale,
      int orbitalPeriod,
      ResourceLocation id,
      @Nullable PlanetDefinition custom
   ) {
      private static final StreamCodec<ByteBuf, PlanetDefinition> SETTINGS_CODEC = ByteBufCodecs.stringUtf8(32768)
         .map(
            var0 -> (PlanetDefinition)PlanetDefinition.CODEC.parse(JsonOps.INSTANCE, JsonParser.parseString(var0)).getOrThrow(),
            var0 -> ((JsonElement)PlanetDefinition.CODEC.encodeStart(JsonOps.INSTANCE, var0).getOrThrow()).toString()
         );
      public static final StreamCodec<ByteBuf, CelestialWorlds.Definition> STREAM_CODEC = StreamCodec.composite(
         ResourceLocation.STREAM_CODEC,
         CelestialWorlds.Definition::id,
         SETTINGS_CODEC,
         var0 -> Objects.requireNonNull(var0.custom()),
         CelestialWorlds.Definition::custom
      );

      public Definition(
         String name, int radius, int rounding, int storageX, String biomeName, boolean atmosphere, Vec3 direction, double distanceScale, int orbitalPeriod
      ) {
         this(
            namex,
            radiusx,
            roundingx,
            storageXx,
            biomeNamex,
            atmospherex,
            directionx,
            distanceScalex,
            orbitalPeriodx,
            ResourceLocation.fromNamespaceAndPath("cubism", namex),
            null
         );
      }

      public static CelestialWorlds.Definition custom(ResourceLocation var0, PlanetDefinition var1) {
         return new CelestialWorlds.Definition(
            var0.toString(),
            var1.radius(),
            var1.rounding(),
            var1.storageX(),
            "",
            var1.atmosphere().isPresent(),
            Vec3.ZERO,
            0.0,
            var1.orbit().period(),
            var0,
            var1
         );
      }

      public ResourceKey<Level> dimension() {
         return ResourceKey.create(Registries.DIMENSION, this.id());
      }

      public ResourceKey<Biome> biome() {
         return ResourceKey.create(Registries.BIOME, ResourceLocation.fromNamespaceAndPath("cubism", this.biomeName));
      }

      public ResourceKey<NoiseGeneratorSettings> noiseSettings() {
         return ResourceKey.create(Registries.NOISE_SETTINGS, this.custom == null ? this.id : this.custom.noiseSettings());
      }

      public CelestialPose pose(SeamLayout var1, double var2, MoonOrbit.Clock var4) {
         if (this.custom != null) {
            PlanetDefinition.Orbit var9 = this.custom.orbit();
            double var6 = var9.radius() + var9.earthOrbitScale() * var1.pose(var2).center().length();
            CelestialPose var8 = CelestialPose.orbit(var9, var6, var2);
            return var9.parent().equals(PlanetDefinition.Orbit.SUN) ? var8 : var8.around(var1.orbitParent(var9.parent()).pose(var2));
         } else {
            double var5 = this.name.equals("moon") ? var4.phaseAt(var2) : var2;
            double var7 = this.name.equals("moon") ? var4.speed() : 1.0;
            return CelestialPose.lockedOrbit(this.body(var1).center(), this.orbitalPeriod, var5, var7).around(var1.pose(var2));
         }
      }

      public CelestialBody body(SeamLayout var1) {
         if (this.custom != null) {
            double var10 = this.custom.gravityRange();
            return new CelestialBody(this.name, Vec3.ZERO, this.radius, this.custom.gravity(), this.radius + 48.0, var10 * 0.75, var10);
         } else {
            double var2 = var1.stratosphereTop();
            double var4 = (3.5 * var2 + 640.0) * this.distanceScale;
            double var6 = var4 - Math.sqrt(3.0) * (var2 + 96.0);
            Vec3 var8 = this.direction.normalize().scale(var4);
            Vec3 var9 = new Vec3(Math.round(var8.x), Math.round(var8.y), Math.round(var8.z));
            return new CelestialBody(this.name, var9, this.radius, 1.0, this.radius, var6 * 0.65, var6);
         }
      }
   }
}
