package dev.cubism.client.mixin.render;

import dev.cubism.client.SeamClient;
import dev.cubism.cube.SeamLayout;
import dev.cubism.seam.SeamStates;
import net.minecraft.client.renderer.chunk.RenderChunkRegion;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.BlockAndTintGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LightLayer;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.FluidState;
import org.jspecify.annotations.Nullable;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(RenderChunkRegion.class)
public abstract class RenderSectionRegionMixin implements BlockAndTintGetter {
   @Shadow
   @Final
   protected Level level;

   @Inject(method = "getBlockState", at = @At("HEAD"), cancellable = true)
   private void cubism$readBlockAcrossSeam(BlockPos var1, CallbackInfoReturnable<BlockState> var2) {
      BlockPos var3 = cubism$ownerPos(var1);
      if (var3 != null) {
         SeamLayout var4 = SeamClient.layout;
         var2.setReturnValue(SeamStates.turnForMesh(var4, this.level.getBlockState(var3), var4.faceIndexAt(var3.getX()), var4.faceIndexAt(var1.getX())));
      }
   }

   @Inject(method = "getFluidState", at = @At("HEAD"), cancellable = true)
   private void cubism$readFluidAcrossSeam(BlockPos var1, CallbackInfoReturnable<FluidState> var2) {
      BlockPos var3 = cubism$ownerPos(var1);
      if (var3 != null) {
         var2.setReturnValue(this.level.getFluidState(var3));
      }
   }

   public int getBrightness(LightLayer var1, BlockPos var2) {
      BlockPos var3 = cubism$ownerPos(var2);
      return this.level.getLightEngine().getLayerListener(var1).getLightValue(var3 != null ? var3 : var2);
   }

   public int getRawBrightness(BlockPos var1, int var2) {
      BlockPos var3 = cubism$ownerPos(var1);
      return this.level.getLightEngine().getRawBrightness(var3 != null ? var3 : var1, var2);
   }

   @Unique
   private static @Nullable BlockPos cubism$ownerPos(BlockPos var0) {
      SeamLayout var1 = SeamClient.layout;
      if (var1 != null && !var1.insideWedge(var0.getX(), var0.getY(), var0.getZ())) {
         int[] var2 = new int[3];
         return var1.ownerStorage(var0.getX(), var0.getY(), var0.getZ(), var2) ? new BlockPos(var2[0], var2[1], var2[2]) : null;
      } else {
         return null;
      }
   }
}
