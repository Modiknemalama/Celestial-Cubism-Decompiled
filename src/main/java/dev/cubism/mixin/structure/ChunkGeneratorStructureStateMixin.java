package dev.cubism.mixin.structure;

import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import com.llamalad7.mixinextras.sugar.Local;
import dev.cubism.cube.SeamLayout;
import dev.cubism.worldgen.structure.NetherComplexes;
import dev.cubism.worldgen.structure.StrongholdPositions;
import dev.cubism.worldgen.structure.StructureMargins;
import java.util.List;
import java.util.concurrent.CompletableFuture;
import net.minecraft.core.Holder;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.biome.BiomeSource;
import net.minecraft.world.level.chunk.ChunkGeneratorStructureState;
import net.minecraft.world.level.levelgen.structure.BuiltinStructureSets;
import net.minecraft.world.level.levelgen.structure.StructureSet;
import org.jspecify.annotations.Nullable;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(ChunkGeneratorStructureState.class)
public abstract class ChunkGeneratorStructureStateMixin {
   @Shadow
   @Final
   private BiomeSource biomeSource;
   @Unique
   private volatile @Nullable List<Holder<StructureSet>> cubism$netherSets;

   @ModifyReturnValue(method = "generateRingPositions", at = @At("RETURN"))
   private CompletableFuture<List<ChunkPos>> cubism$onePerFace(CompletableFuture<List<ChunkPos>> var1, @Local(argsOnly = true) Holder<StructureSet> var2) {
      ChunkGeneratorStructureState var3 = (ChunkGeneratorStructureState)(Object)this;
      SeamLayout var4 = StructureMargins.layout(var3);
      if (var4 != null && var4.nether && NetherComplexes.isComplex((StructureSet)var2.value())) {
         return CompletableFuture.completedFuture(
            NetherComplexes.positions(var4, var3.getLevelSeed(), (StructureSet)var2.value(), this.biomeSource, var3.randomState().sampler())
         );
      } else {
         return var4 != null && var2.is(BuiltinStructureSets.STRONGHOLDS)
            ? CompletableFuture.completedFuture(StrongholdPositions.positions(var4, var3.getLevelSeed()))
            : var1;
      }
   }

   @ModifyReturnValue(method = "possibleStructureSets", at = @At("RETURN"))
   private List<Holder<StructureSet>> cubism$netherComplexes(List<Holder<StructureSet>> var1) {
      List var2 = this.cubism$netherSets;
      if (var2 == null) {
         SeamLayout var3 = StructureMargins.layout((ChunkGeneratorStructureState)(Object)this);
         if (var3 == null || !var3.nether) {
            return var1;
         }

         var2 = NetherComplexes.split(var1, StrongholdPositions.count(var3.overworldRadius() / 8) > StrongholdPositions.smallCount(var3.overworldRadius() / 8));
         this.cubism$netherSets = var2;
      }

      return var2;
   }
}
