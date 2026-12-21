package dev.cubism.worldgen;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import dev.cubism.cube.CubePlanetMath;
import dev.cubism.cube.SeamLayout;
import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.util.StringRepresentable;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.chunk.ChunkGenerator;
import org.jspecify.annotations.Nullable;

public record CubeSettings(
   int diameterChunks,
   int edgeRounding,
   Direction spawnFace,
   CubeSettings.Pregen pregen,
   int temperature,
   int humidity,
   int land,
   boolean extraItemSources,
   int deepslateDepth,
   int coreDepth,
   CubeSettings.ClimateMode climate,
   Map<Direction, List<ResourceKey<Biome>>> faceBiomes,
   Optional<FlatLayers> flat
) {
   public static final int MIN_CLIMATE_SHIFT = -100;
   public static final int MAX_CLIMATE_SHIFT = 100;
   public static final CubeSettings DEFAULT = new CubeSettings(
      24, 16, Direction.UP, CubeSettings.Pregen.OFF, 0, 0, 0, false, 64, 128, CubeSettings.ClimateMode.EVEN, Map.of(), Optional.empty()
   );
   public static final Codec<Integer> CLIMATE_SHIFT_CODEC = Codec.intRange(-100, 100);
   public static final Codec<Map<Direction, List<ResourceKey<Biome>>>> FACE_BIOMES_CODEC = Codec.unboundedMap(
      Direction.CODEC, ResourceKey.codec(Registries.BIOME).listOf()
   );
   public static final Codec<CubeSettings> CODEC = RecordCodecBuilder.create(
      var0 -> var0.group(
            Codec.intRange(7, 62500).fieldOf("diameter_chunks").forGetter(CubeSettings::diameterChunks),
            Codec.intRange(2, 96).fieldOf("edge_rounding").forGetter(CubeSettings::edgeRounding),
            Direction.CODEC.fieldOf("spawn_face").forGetter(CubeSettings::spawnFace),
            CubeSettings.Pregen.CODEC.optionalFieldOf("pregen", CubeSettings.Pregen.OFF).forGetter(CubeSettings::pregen),
            CLIMATE_SHIFT_CODEC.optionalFieldOf("temperature", 0).forGetter(CubeSettings::temperature),
            CLIMATE_SHIFT_CODEC.optionalFieldOf("humidity", 0).forGetter(CubeSettings::humidity),
            CLIMATE_SHIFT_CODEC.optionalFieldOf("land", 0).forGetter(CubeSettings::land),
            Codec.BOOL.optionalFieldOf("extra_item_sources", false).forGetter(CubeSettings::extraItemSources),
            Codec.intRange(1, 512).optionalFieldOf("deepslate_depth", 64).forGetter(CubeSettings::deepslateDepth),
            Codec.intRange(1, 512).optionalFieldOf("core_depth", 128).forGetter(CubeSettings::coreDepth),
            CubeSettings.ClimateMode.CODEC.optionalFieldOf("climate", CubeSettings.ClimateMode.EVEN).forGetter(CubeSettings::climate),
            FACE_BIOMES_CODEC.optionalFieldOf("face_biomes", Map.of()).forGetter(CubeSettings::faceBiomes),
            FlatLayers.CODEC.optionalFieldOf("flat").forGetter(CubeSettings::flat)
         )
         .apply(var0, CubeSettings::new)
   );

   public CubeSettings(
      int diameterChunks,
      int edgeRounding,
      Direction spawnFace,
      CubeSettings.Pregen pregen,
      int temperature,
      int humidity,
      int land,
      boolean extraItemSources,
      int deepslateDepth,
      int coreDepth,
      CubeSettings.ClimateMode climate,
      Map<Direction, List<ResourceKey<Biome>>> faceBiomes,
      Optional<FlatLayers> flat
   ) {
      faceBiomes = Map.copyOf(faceBiomes);
      this.climate = climate;
      this.coreDepth = coreDepth;
      this.deepslateDepth = deepslateDepth;
      this.diameterChunks = diameterChunks;
      this.edgeRounding = edgeRounding;
      this.extraItemSources = extraItemSources;
      this.faceBiomes = faceBiomes;
      this.flat = flat;
      this.humidity = humidity;
      this.land = land;
      this.pregen = pregen;
      this.spawnFace = spawnFace;
      this.temperature = temperature;
   }

   public CubeSettings withDiameterChunks(int var1) {
      return new CubeSettings(
         var1,
         this.edgeRounding,
         this.spawnFace,
         this.pregen,
         this.temperature,
         this.humidity,
         this.land,
         this.extraItemSources,
         this.deepslateDepth,
         this.coreDepth,
         this.climate,
         this.faceBiomes,
         this.flat
      );
   }

   public CubeSettings withEdgeRounding(int var1) {
      return new CubeSettings(
         this.diameterChunks,
         var1,
         this.spawnFace,
         this.pregen,
         this.temperature,
         this.humidity,
         this.land,
         this.extraItemSources,
         this.deepslateDepth,
         this.coreDepth,
         this.climate,
         this.faceBiomes,
         this.flat
      );
   }

   public CubeSettings withPregen(CubeSettings.Pregen var1) {
      return new CubeSettings(
         this.diameterChunks,
         this.edgeRounding,
         this.spawnFace,
         var1,
         this.temperature,
         this.humidity,
         this.land,
         this.extraItemSources,
         this.deepslateDepth,
         this.coreDepth,
         this.climate,
         this.faceBiomes,
         this.flat
      );
   }

   public CubeSettings withTemperature(int var1) {
      return new CubeSettings(
         this.diameterChunks,
         this.edgeRounding,
         this.spawnFace,
         this.pregen,
         var1,
         this.humidity,
         this.land,
         this.extraItemSources,
         this.deepslateDepth,
         this.coreDepth,
         this.climate,
         this.faceBiomes,
         this.flat
      );
   }

   public CubeSettings withHumidity(int var1) {
      return new CubeSettings(
         this.diameterChunks,
         this.edgeRounding,
         this.spawnFace,
         this.pregen,
         this.temperature,
         var1,
         this.land,
         this.extraItemSources,
         this.deepslateDepth,
         this.coreDepth,
         this.climate,
         this.faceBiomes,
         this.flat
      );
   }

   public CubeSettings withLand(int var1) {
      return new CubeSettings(
         this.diameterChunks,
         this.edgeRounding,
         this.spawnFace,
         this.pregen,
         this.temperature,
         this.humidity,
         var1,
         this.extraItemSources,
         this.deepslateDepth,
         this.coreDepth,
         this.climate,
         this.faceBiomes,
         this.flat
      );
   }

   public CubeSettings withExtraItemSources(boolean var1) {
      return new CubeSettings(
         this.diameterChunks,
         this.edgeRounding,
         this.spawnFace,
         this.pregen,
         this.temperature,
         this.humidity,
         this.land,
         var1,
         this.deepslateDepth,
         this.coreDepth,
         this.climate,
         this.faceBiomes,
         this.flat
      );
   }

   public CubeSettings withLayerDepths(int var1, int var2) {
      return new CubeSettings(
         this.diameterChunks,
         this.edgeRounding,
         this.spawnFace,
         this.pregen,
         this.temperature,
         this.humidity,
         this.land,
         this.extraItemSources,
         var1,
         var2,
         this.climate,
         this.faceBiomes,
         this.flat
      );
   }

   public CubeSettings withClimate(CubeSettings.ClimateMode var1) {
      return new CubeSettings(
         this.diameterChunks,
         this.edgeRounding,
         this.spawnFace,
         this.pregen,
         this.temperature,
         this.humidity,
         this.land,
         this.extraItemSources,
         this.deepslateDepth,
         this.coreDepth,
         var1,
         this.faceBiomes,
         this.flat
      );
   }

   public CubeSettings withFlat(Optional<FlatLayers> var1) {
      return new CubeSettings(
         this.diameterChunks,
         this.edgeRounding,
         this.spawnFace,
         this.pregen,
         this.temperature,
         this.humidity,
         this.land,
         this.extraItemSources,
         this.deepslateDepth,
         this.coreDepth,
         this.climate,
         this.faceBiomes,
         var1
      );
   }

   public CubeSettings withFaceBiomes(Map<Direction, List<ResourceKey<Biome>>> var1) {
      return new CubeSettings(
         this.diameterChunks,
         this.edgeRounding,
         this.spawnFace,
         this.pregen,
         this.temperature,
         this.humidity,
         this.land,
         this.extraItemSources,
         this.deepslateDepth,
         this.coreDepth,
         this.climate,
         var1,
         this.flat
      );
   }

   public int[] layerDepths() {
      int var1 = CubePlanetMath.getRadiusBlocks(this.diameterChunks);
      int var2 = CubePlanetMath.getRadiusBlocks(24);
      int var3 = this.deepslateDepth;
      int var4 = this.coreDepth;
      if (var1 < var2 && var3 == 64 && var4 == 128) {
         var3 = Math.max(1, var3 * var1 / var2);
         var4 = var4 * var1 / var2;
      }

      int var5 = Math.clamp(var4, 2, var1 - 1);
      return new int[]{Math.clamp(var3, 1, var5 - 1), var5};
   }

   public int columnMinY() {
      return CubePlanetMath.columnMinY(this.layerDepths()[1]);
   }

   public boolean shiftsClimate() {
      return this.temperature != 0 || this.humidity != 0;
   }

   public int spawnFaceIndex() {
      return Arrays.asList(SeamLayout.FACES).indexOf(this.spawnFace);
   }

   public static CubeSettings of(ChunkGenerator var0) {
      CubeSettings var1 = var0 instanceof CubeSettings.Holder var2 ? var2.cubism$settings() : null;
      return var1 != null ? var1 : DEFAULT;
   }

   public enum ClimateMode implements StringRepresentable {
      EVEN("even"),
      POLES("poles");

      public static final Codec<CubeSettings.ClimateMode> CODEC = StringRepresentable.fromEnum(CubeSettings.ClimateMode::values);
      private final String name;

      ClimateMode(String var3) {
         this.name = var3;
      }

      public String getSerializedName() {
         return this.name;
      }
   }

   public interface Holder {
      @Nullable CubeSettings cubism$settings();

      void cubism$setSettings(@Nullable CubeSettings var1);

      @Nullable SeamLayout cubism$layout();

      void cubism$setLayout(@Nullable SeamLayout var1);
   }

   public enum Pregen implements StringRepresentable {
      OFF("off"),
      SPAWN_FACE("spawn_face"),
      WHOLE_CUBE("whole_cube");

      public static final Codec<CubeSettings.Pregen> CODEC = StringRepresentable.fromEnum(CubeSettings.Pregen::values);
      private final String name;

      Pregen(String var3) {
         this.name = var3;
      }

      public String getSerializedName() {
         return this.name;
      }
   }
}
