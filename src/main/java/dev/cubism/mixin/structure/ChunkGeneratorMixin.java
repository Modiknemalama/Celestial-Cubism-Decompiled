package dev.cubism.mixin.structure;

import dev.cubism.CubismMod;
import dev.cubism.cube.CelestialWorlds;
import dev.cubism.cube.CubePlanetMath;
import dev.cubism.cube.PlanetCatalog;
import dev.cubism.cube.SeamLayout;
import dev.cubism.worldgen.CubeSettings;
import dev.cubism.worldgen.SeamRandomState;
import dev.cubism.worldgen.structure.FoldedStarts;
import dev.cubism.worldgen.structure.StructureMargins;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.RegistryAccess;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.StructureManager;
import net.minecraft.world.level.chunk.ChunkAccess;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.chunk.ChunkGeneratorStructureState;
import net.minecraft.world.level.levelgen.NoiseBasedChunkGenerator;
import net.minecraft.world.level.levelgen.NoiseGeneratorSettings;
import net.minecraft.world.level.levelgen.RandomState;
import net.minecraft.world.level.levelgen.structure.StructureSet;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructureTemplateManager;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(ChunkGenerator.class)
public abstract class ChunkGeneratorMixin {
   @Inject(method = "createState", at = @At("HEAD"))
   private void cubism$enableSeams(HolderLookup<StructureSet> var1, RandomState var2, long var3, CallbackInfoReturnable<ChunkGeneratorStructureState> var5) {
      ChunkGeneratorMixin var7 = this;
      if ((Object)this instanceof NoiseBasedChunkGenerator) {
         NoiseBasedChunkGenerator var6 = (NoiseBasedChunkGenerator)(Object)var7;
         if (SeamLayout.isNether(var6)) {
            SeamLayout var15 = SeamLayout.ofServerLevel(Level.OVERWORLD);
            SeamLayout var16 = SeamLayout.nether(var15 != null ? var15 : new SeamLayout(CubeSettings.DEFAULT.diameterChunks()));
            ((CubeSettings.Holder)var6).cubism$setLayout(var16);
            ((SeamRandomState)(Object)var2).cubism$enableSeams(var16);
            return;
         }
      }

      ChunkGeneratorMixin var9 = this;
      if ((Object)this instanceof NoiseBasedChunkGenerator) {
         NoiseBasedChunkGenerator var8 = (NoiseBasedChunkGenerator)(Object)var9;
         if (var8.generatorSettings().is(CubismMod.SEAM_SETTINGS)) {
            CubeSettings var17 = CubeSettings.of(var8);
            CubePlanetMath.setEdgeRounding(var17.edgeRounding());
            SeamLayout var18 = SeamLayout.of(var17, PlanetCatalog.serverPlanets());
            ((CubeSettings.Holder)var8).cubism$setLayout(var18);
            SeamRandomState.setUp(var2, var17, var18, (NoiseGeneratorSettings)var8.generatorSettings().value(), var8.getBiomeSource());
            return;
         }
      }

      ChunkGeneratorMixin var11 = this;
      if ((Object)this instanceof NoiseBasedChunkGenerator) {
         NoiseBasedChunkGenerator var10 = (NoiseBasedChunkGenerator)(Object)var11;
         CelestialWorlds.Definition var12 = CelestialWorlds.forGenerator(var10);
         if (var12 != null) {
            SeamLayout var13 = SeamLayout.ofServerLevel(Level.OVERWORLD);
            if (var13 == null) {
               var13 = new SeamLayout(CubeSettings.DEFAULT.diameterChunks());
            }

            SeamLayout var14 = SeamLayout.companion(var12, var13);
            ((CubeSettings.Holder)var10).cubism$setLayout(var14);
            ((SeamRandomState)(Object)var2).cubism$enableSeams(var14);
         }
      }
   }

   @Inject(method = "createState", at = @At("RETURN"))
   private void cubism$registerMargins(HolderLookup<StructureSet> var1, RandomState var2, long var3, CallbackInfoReturnable<ChunkGeneratorStructureState> var5) {
      ChunkGeneratorMixin var7 = this;
      if ((Object)this instanceof NoiseBasedChunkGenerator) {
         NoiseBasedChunkGenerator var6 = (NoiseBasedChunkGenerator)(Object)var7;
         if (SeamLayout.isSeam(var6)) {
            StructureMargins.register((ChunkGeneratorStructureState)var5.getReturnValue(), SeamLayout.of(var6));
         }
      }
   }

   @Inject(method = "createStructures", at = @At("TAIL"))
   private void cubism$foldStarts(
      RegistryAccess var1, ChunkGeneratorStructureState var2, StructureManager var3, ChunkAccess var4, StructureTemplateManager var5, CallbackInfo var6
   ) {
      ChunkGeneratorMixin var8 = this;
      if ((Object)this instanceof NoiseBasedChunkGenerator) {
         NoiseBasedChunkGenerator var7 = (NoiseBasedChunkGenerator)(Object)var8;
         if (SeamLayout.isSeam(var7)) {
            FoldedStarts.addTo(var7, var1, var2, var3, var4, var5);
         }
      }
   }
}
