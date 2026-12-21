package dev.cubism.cube;

import com.google.gson.JsonElement;
import com.mojang.serialization.Codec;
import com.mojang.serialization.DataResult;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import java.util.Optional;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.ExtraCodecs;

public record PlanetDefinition(
   int slot,
   int radius,
   int rounding,
   double polarScale,
   PlanetDefinition.Orbit orbit,
   double gravity,
   double gravityRange,
   ResourceLocation noiseSettings,
   JsonElement biomeSource,
   Optional<PlanetDefinition.Atmosphere> atmosphere,
   Optional<PlanetTerrain> terrain,
   Optional<PlanetDefinition.Rings> rings
) {
   public static final int MAX_PLANETS = 33;
   public static final Codec<PlanetDefinition> CODEC = RecordCodecBuilder.create(
      var0 -> var0.group(
            Codec.intRange(0, 32).fieldOf("storage_slot").forGetter(PlanetDefinition::slot),
            Codec.intRange(32, 4096).fieldOf("radius").forGetter(PlanetDefinition::radius),
            Codec.intRange(0, 192).optionalFieldOf("rounding", 8).forGetter(PlanetDefinition::rounding),
            Codec.doubleRange(0.35, 1.0).optionalFieldOf("polar_scale", 1.0).forGetter(PlanetDefinition::polarScale),
            PlanetDefinition.Orbit.CODEC.fieldOf("orbit").forGetter(PlanetDefinition::orbit),
            Codec.doubleRange(0.0, 8.0).optionalFieldOf("gravity", 1.0).forGetter(PlanetDefinition::gravity),
            Codec.doubleRange(512.0, 3000000.0).optionalFieldOf("gravity_range", 2048.0).forGetter(PlanetDefinition::gravityRange),
            ResourceLocation.CODEC.fieldOf("noise_settings").forGetter(PlanetDefinition::noiseSettings),
            ExtraCodecs.JSON.fieldOf("biome_source").forGetter(PlanetDefinition::biomeSource),
            PlanetDefinition.Atmosphere.CODEC.optionalFieldOf("atmosphere").forGetter(PlanetDefinition::atmosphere),
            PlanetTerrain.CODEC.optionalFieldOf("terrain").forGetter(PlanetDefinition::terrain),
            PlanetDefinition.Rings.CODEC.optionalFieldOf("rings").forGetter(PlanetDefinition::rings)
         )
         .apply(var0, PlanetDefinition::new)
   );

   public int storageX() {
      return 12000000 + 500000 * this.slot;
   }

   public record Atmosphere(int color, float density, int height, boolean clouds) {
      public static final PlanetDefinition.Atmosphere EARTH = new PlanetDefinition.Atmosphere(16777215, 1.0F, 256, true);
      public static final Codec<PlanetDefinition.Atmosphere> CODEC = RecordCodecBuilder.create(
         var0 -> var0.group(
               Codec.intRange(0, 16777215).optionalFieldOf("color", 16777215).forGetter(PlanetDefinition.Atmosphere::color),
               Codec.floatRange(0.01F, 4.0F).optionalFieldOf("density", 1.0F).forGetter(PlanetDefinition.Atmosphere::density),
               Codec.intRange(16, 256).optionalFieldOf("height", 128).forGetter(PlanetDefinition.Atmosphere::height),
               Codec.BOOL.optionalFieldOf("clouds", false).forGetter(PlanetDefinition.Atmosphere::clouds)
            )
            .apply(var0, PlanetDefinition.Atmosphere::new)
      );
   }

   public record Orbit(
      ResourceLocation parent, double radius, double earthOrbitScale, int period, double phase, double inclination, int rotationPeriod, double eccentricity
   ) {
      public static final ResourceLocation SUN = ResourceLocation.withDefaultNamespace("sun");
      public static final ResourceLocation EARTH = ResourceLocation.withDefaultNamespace("overworld");
      public static final Codec<PlanetDefinition.Orbit> CODEC = RecordCodecBuilder.create(
         var0 -> var0.group(
               ResourceLocation.CODEC.optionalFieldOf("parent", SUN).forGetter(PlanetDefinition.Orbit::parent),
               Codec.doubleRange(0.0, 3000000.0).optionalFieldOf("radius", 0.0).forGetter(PlanetDefinition.Orbit::radius),
               Codec.doubleRange(0.0, 4.0).optionalFieldOf("earth_orbit_scale", 0.0).forGetter(PlanetDefinition.Orbit::earthOrbitScale),
               Codec.intRange(1200, Integer.MAX_VALUE).fieldOf("period_ticks").forGetter(PlanetDefinition.Orbit::period),
               Codec.doubleRange(-360.0, 360.0).optionalFieldOf("phase_degrees", 0.0).forGetter(PlanetDefinition.Orbit::phase),
               Codec.doubleRange(-90.0, 90.0).optionalFieldOf("inclination_degrees", 0.0).forGetter(PlanetDefinition.Orbit::inclination),
               Codec.intRange(0, Integer.MAX_VALUE).optionalFieldOf("rotation_ticks", 0).forGetter(PlanetDefinition.Orbit::rotationPeriod),
               Codec.doubleRange(0.0, 0.75).optionalFieldOf("eccentricity", 0.0).forGetter(PlanetDefinition.Orbit::eccentricity)
            )
            .apply(var0, PlanetDefinition.Orbit::new)
      );
   }

   public record Rings(float innerRadius, float outerRadius, float tiltDegrees, int color) {
      public static final Codec<PlanetDefinition.Rings> CODEC = RecordCodecBuilder.<PlanetDefinition.Rings>create(
            var0 -> var0.group(
                  Codec.floatRange(1.6F, 5.0F).fieldOf("inner_radius").forGetter(PlanetDefinition.Rings::innerRadius),
                  Codec.floatRange(1.7F, 6.0F).fieldOf("outer_radius").forGetter(PlanetDefinition.Rings::outerRadius),
                  Codec.floatRange(-90.0F, 90.0F).optionalFieldOf("tilt_degrees", 0.0F).forGetter(PlanetDefinition.Rings::tiltDegrees),
                  Codec.intRange(0, 16777215).optionalFieldOf("color", 14469538).forGetter(PlanetDefinition.Rings::color)
               )
               .apply(var0, PlanetDefinition.Rings::new)
         )
         .validate(var0 -> var0.outerRadius > var0.innerRadius ? DataResult.success(var0) : DataResult.error(() -> "outer_radius must exceed inner_radius"));
   }
}
