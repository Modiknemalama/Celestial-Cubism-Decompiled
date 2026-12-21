package dev.cubism.mixin.worldgen;

import dev.cubism.cube.CelestialWorlds;
import dev.cubism.cube.SeamLayout;
import dev.cubism.cube.TerminusTerrain;
import dev.cubism.worldgen.GridWorldgen;
import dev.cubism.worldgen.MoonDust;
import java.util.Objects;
import net.minecraft.core.RegistryAccess;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.StructureManager;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.chunk.ChunkAccess;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.chunk.ChunkGeneratorStructureState;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructureTemplateManager;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(ChunkGenerator.class)
public abstract class SpaceChunksMixin {
   @Inject(method = "applyBiomeDecoration", at = @At("HEAD"), cancellable = true)
   private void cubism$noFeaturesInSpace(WorldGenLevel var1, ChunkAccess var2, StructureManager var3, CallbackInfo var4) {
      if (this.cubism$alternateGenerator(var2.getPos())) {
         SeamLayout var5 = SeamLayout.of((ChunkGenerator)(Object)this);
         ChunkPos var6 = var2.getPos();
         SeamLayout var7 = Objects.requireNonNull(var5).gridAt(var6.getMiddleBlockX(), var6.getMiddleBlockZ());
         CelestialWorlds.Definition var8 = var7.celestialDefinition();
         GridWorldgen var9 = GridWorldgen.of(var7);
         if (var9 != null
            && !var7.emptyChunk(var6)
            && var8 != null
            && (MoonDust.MOON.equals(var7.gridId()) || var8.custom() != null && (var7.planetTerrain() == null || TerminusTerrain.isTerminus(var7)))) {
            var9.generator().applyBiomeDecoration(var1, var2, var3);
         }

         var4.cancel();
      }
   }

   @Inject(method = "createStructures", at = @At("HEAD"), cancellable = true)
   private void cubism$noStructuresInEmptyChunks(
      RegistryAccess var1, ChunkGeneratorStructureState var2, StructureManager var3, ChunkAccess var4, StructureTemplateManager var5, CallbackInfo var6
   ) {
      if (this.cubism$alternateGenerator(var4.getPos())) {
         var6.cancel();
      }
   }

   @Inject(method = "createReferences", at = @At("HEAD"), cancellable = true)
   private void cubism$noReferencesInSpace(WorldGenLevel var1, StructureManager var2, ChunkAccess var3, CallbackInfo var4) {
      if (this.cubism$alternateGenerator(var3.getPos())) {
         var4.cancel();
      }
   }

   private boolean cubism$alternateGenerator(ChunkPos var1) {
      SeamLayout var2 = SeamLayout.of((ChunkGenerator)(Object)this);
      int var3 = var1.getMiddleBlockX();
      int var4 = var1.getMiddleBlockZ();
      return var2 != null && (var2.gridAt(var3, var4) != var2 || var2.emptyChunk(var1));
   }
}
