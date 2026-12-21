package dev.cubism.worldgen.structure;

import com.mojang.logging.LogUtils;
import dev.cubism.cube.CubePlanetMath;
import dev.cubism.cube.SeamLayout;
import dev.cubism.worldgen.CubeSettings;
import dev.cubism.worldgen.SeamRandomState;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Comparator;
import java.util.stream.Stream;
import net.minecraft.core.Holder;
import net.minecraft.core.HolderGetter;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.RegistryAccess;
import net.minecraft.core.registries.Registries;
import net.minecraft.server.packs.PackType;
import net.minecraft.server.packs.repository.ServerPacksSource;
import net.minecraft.server.packs.resources.FallbackResourceManager;
import net.minecraft.util.datafix.DataFixers;
import net.minecraft.world.level.LevelHeightAccessor;
import net.minecraft.world.level.biome.MultiNoiseBiomeSource;
import net.minecraft.world.level.chunk.ChunkGeneratorStructureState;
import net.minecraft.world.level.levelgen.NoiseBasedChunkGenerator;
import net.minecraft.world.level.levelgen.NoiseGeneratorSettings;
import net.minecraft.world.level.levelgen.RandomState;
import net.minecraft.world.level.levelgen.structure.StructureSet;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructureTemplateManager;
import net.minecraft.world.level.levelgen.synth.NormalNoise.NoiseParameters;
import net.minecraft.world.level.storage.LevelStorageSource;
import net.minecraft.world.level.storage.LevelStorageSource.LevelStorageAccess;
import org.slf4j.Logger;

public final class StructureVerifier {
   private static final Logger LOGGER = LogUtils.getLogger();
   private final SeamLayout layout;
   private final NoiseBasedChunkGenerator generator;
   private final ChunkGeneratorStructureState state;
   private final RegistryAccess registries;
   private final StructureTemplateManager templates;
   private final LevelHeightAccessor heights;
   private volatile boolean failed;

   public StructureVerifier(
      RegistryAccess var1,
      Holder<NoiseGeneratorSettings> var2,
      HolderGetter<NoiseParameters> var3,
      MultiNoiseBiomeSource var4,
      HolderLookup<StructureSet> var5,
      CubeSettings var6,
      long var7,
      StructureTemplateManager var9,
      LevelHeightAccessor var10
   ) {
      this.layout = SeamLayout.of(var6);
      this.registries = var1;
      this.templates = var9;
      this.heights = var10;
      this.generator = new NoiseBasedChunkGenerator(var4, var2);
      CubePlanetMath.setEdgeRounding(var6.edgeRounding());
      RandomState var11 = RandomState.create((NoiseGeneratorSettings)var2.value(), var3, var7);
      SeamRandomState.setUp(var11, var6, this.layout, (NoiseGeneratorSettings)var2.value(), var4);
      this.state = ChunkGeneratorStructureState.createForNormal(var11, var7, var4, var5);
      StructureMargins.register(this.state, this.layout);
   }

   public static StructureTemplateManager templates(RegistryAccess registries) throws IOException {
      Path directory = Files.createTempDirectory("cubism-verify");
      try {
         StructureTemplateManager templates;
         try (LevelStorageAccess access = LevelStorageSource.createDefault(directory).createAccess("verify")) {
            FallbackResourceManager resources = new FallbackResourceManager(PackType.SERVER_DATA, "minecraft");
            resources.push(ServerPacksSource.createVanillaPackSource());
            templates = new StructureTemplateManager(resources, access, DataFixers.getDataFixer(), registries.lookupOrThrow(Registries.BLOCK));
         }

         return templates;
      } finally {
         try (Stream<Path> paths = Files.walk(directory)) {
            for (Path path : paths.sorted(Comparator.reverseOrder()).toList()) {
               Files.deleteIfExists(path);
            }
         }
      }
   }

   public boolean generates(Holder<StructureSet> var1, int var2, int var3) {
      if (this.failed) {
         return true;
      }

      try {
         return SeamLayout.withActive(
            this.layout, () -> FoldedStarts.startOf(var1, this.generator, this.registries, this.state, this.templates, this.heights, var2, var3) != null
         );
      } catch (RuntimeException var5) {
         LOGGER.error("Cannot check structures with the generator, so the map shows where they can start", var5);
         this.failed = true;
         return true;
      }
   }
}
