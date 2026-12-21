package dev.cubism.mixin.structure;

import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import dev.cubism.cube.SeamLayout;
import dev.cubism.worldgen.structure.StructureMargins;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.chunk.ChunkGeneratorStructureState;
import net.minecraft.world.level.levelgen.structure.placement.RandomSpreadStructurePlacement;
import org.jspecify.annotations.Nullable;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(RandomSpreadStructurePlacement.class)
public abstract class RandomSpreadStructurePlacementMixin {
   @ModifyReturnValue(method = "getPotentialStructureChunk", at = @At("RETURN"))
   private ChunkPos cubism$moveInward(ChunkPos var1) {
      SeamLayout var2 = SeamLayout.active();
      int var3 = var2 == null ? -1 : StructureMargins.of((RandomSpreadStructurePlacement)(Object)this);
      return var3 == -1 ? var1 : StructureMargins.squeeze(var2, var3, var1);
   }

   @WrapMethod(method = "isPlacementChunk")
   private boolean cubism$isMovedChunk(ChunkGeneratorStructureState var1, int var2, int var3, Operation<Boolean> var4) {
      SeamLayout var5 = StructureMargins.layout(var1);
      return SeamLayout.withActive(var5, () -> this.cubism$isMovedChunk(var5, var1, var2, var3, var4));
   }

   @Unique
   private boolean cubism$isMovedChunk(@Nullable SeamLayout var1, ChunkGeneratorStructureState var2, int var3, int var4, Operation<Boolean> var5) {
      RandomSpreadStructurePlacement var6 = (RandomSpreadStructurePlacement)(Object)this;
      int var7 = var1 == null ? -1 : StructureMargins.of(var6);
      if (var7 == -1) {
         return (Boolean)var5.call(new Object[]{var2, var3, var4});
      }

      int var8 = var6.spacing();
      int var9 = Math.floorDiv(var3, var8);
      int var10 = Math.floorDiv(var4, var8);
      int var11 = Math.ceilDiv(StructureMargins.maxSqueeze(var1, var7) / 16 + 2, var8);

      for (int var12 = -var11; var12 <= var11; var12++) {
         for (int var13 = -var11; var13 <= var11; var13++) {
            ChunkPos var14 = var6.getPotentialStructureChunk(var2.getLevelSeed(), (var9 + var12) * var8, (var10 + var13) * var8);
            if (var14.x == var3 && var14.z == var4) {
               return true;
            }
         }
      }

      return false;
   }
}
