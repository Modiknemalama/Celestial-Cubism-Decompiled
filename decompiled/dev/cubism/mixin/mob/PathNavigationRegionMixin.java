package dev.cubism.mixin.mob;

import dev.cubism.cube.SeamLayout;
import dev.cubism.seam.SeamInteraction;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.PathNavigationRegion;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.ChunkAccess;
import net.minecraft.world.level.chunk.EmptyLevelChunk;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.level.material.FluidState;
import org.jspecify.annotations.Nullable;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(PathNavigationRegion.class)
public abstract class PathNavigationRegionMixin {
   @Shadow
   @Final
   protected Level level;

   @Shadow
   public abstract BlockState getBlockState(BlockPos var1);

   @Shadow
   public abstract FluidState getFluidState(BlockPos var1);

   @Inject(method = "getBlockState", at = @At("HEAD"), cancellable = true)
   private void cubism$blockAcrossSeam(BlockPos var1, CallbackInfoReturnable<BlockState> var2) {
      BlockPos var3 = this.cubism$owner(var1);
      if (var3 != null) {
         var2.setReturnValue(this.getBlockState(var3));
      }
   }

   @Inject(method = "getFluidState", at = @At("HEAD"), cancellable = true)
   private void cubism$fluidAcrossSeam(BlockPos var1, CallbackInfoReturnable<FluidState> var2) {
      BlockPos var3 = this.cubism$owner(var1);
      if (var3 != null) {
         var2.setReturnValue(this.getFluidState(var3));
      }
   }

   @Inject(method = "getChunk(II)Lnet/minecraft/world/level/chunk/ChunkAccess;", at = @At("RETURN"), cancellable = true)
   private void cubism$loadedChunkOutsideRegion(int var1, int var2, CallbackInfoReturnable<ChunkAccess> var3) {
      if (var3.getReturnValue() instanceof EmptyLevelChunk && SeamLayout.of(this.level) != null) {
         LevelChunk var4 = this.level.getChunkSource().getChunkNow(var1, var2);
         if (var4 != null) {
            var3.setReturnValue(var4);
         }
      }
   }

   @Unique
   private @Nullable BlockPos cubism$owner(BlockPos var1) {
      SeamLayout var2 = SeamLayout.of(this.level);
      BlockPos var3 = var2 == null ? var1 : SeamInteraction.owner(var2, var1);
      return var3 == var1 ? null : var3;
   }
}
