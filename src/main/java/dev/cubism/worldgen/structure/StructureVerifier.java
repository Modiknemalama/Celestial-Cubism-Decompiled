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

   // $VF: Could not inline inconsistent finally blocks
   // $VF: Could not verify finally blocks. A semaphore variable has been added to preserve control flow.
   // Please report this to the Vineflower issue tracker, at https://github.com/Vineflower/vineflower/issues with a copy of the class file (if you have the rights to distribute it!)
   public static StructureTemplateManager templates(RegistryAccess var0) throws IOException {
      Path var1 = Files.createTempDirectory("cubism-verify");
      boolean var46 = false /* VF: Semaphore variable */;

      StructureTemplateManager var7;
      try {
         var46 = true;
         Throwable var2 = null;
         Object var3 = null;

         try {
            LevelStorageAccess var4 = LevelStorageSource.createDefault(var1).createAccess("verify");

            try {
               FallbackResourceManager var5 = new FallbackResourceManager(PackType.SERVER_DATA, "minecraft");
               var5.push(ServerPacksSource.createVanillaPackSource());
               var7 = new StructureTemplateManager(var5, var4, DataFixers.getDataFixer(), var0.lookupOrThrow(Registries.BLOCK));
            } finally {
               if (var4 != null) {
                  var4.close();
               }
            }

            var46 = false;
         } catch (Throwable var64) {
            if (var2 == null) {
               var2 = var64;
            } else if (var2 != var64) {
               var2.addSuppressed(var64);
            }

            throw var2;
         }
      } finally {
         if (var46) {
            Throwable var8 = null;
            Object var9 = null;

            try {
               Stream<Path> var10 = Files.walk(var1);

               try {
                  var10.sorted(Comparator.reverseOrder()).forEach(var0x -> var0x.toFile().delete());
               } finally {
                  if (var10 != null) {
                     var10.close();
                  }
               }
            } catch (Throwable var62) {
               if (var8 == null) {
                  var8 = var62;
               } else if (var8 != var62) {
                  var8.addSuppressed(var62);
               }

               throw var8;
            }
         }
      }

      Throwable var68 = null;
      Object var69 = null;

      try {
         Stream<Path> var70 = Files.walk(var1);

         try {
            var70.sorted(Comparator.reverseOrder()).forEach(var0x -> var0x.toFile().delete());
         } finally {
            if (var70 != null) {
               var70.close();
            }
         }

         return var7;
      } catch (Throwable var67) {
         if (var68 == null) {
            var68 = var67;
         } else if (var68 != var67) {
            var68.addSuppressed(var67);
         }

         throw var68;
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
