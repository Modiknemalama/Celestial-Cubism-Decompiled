package dev.cubism.mixin.worldgen;

import dev.cubism.cube.SeamLayout;
import dev.cubism.debug.StructureAudit;
import dev.cubism.worldgen.structure.FeatureTransaction;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.WorldGenRegion;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.FluidState;
import net.minecraft.world.level.material.Fluids;
import org.jspecify.annotations.Nullable;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(WorldGenRegion.class)
public abstract class WorldGenRegionMixin {
   @Unique
   private @Nullable SeamLayout seamLayout;
   @Unique
   private boolean seamChecked;

   @Shadow
   public abstract ServerLevel getLevel();

   @Shadow
   public abstract ChunkPos getCenter();

   @Unique
   private @Nullable SeamLayout cubism$layout() {
      if (!this.seamChecked) {
         ChunkPos var1 = this.getCenter();
         this.seamLayout = SeamLayout.at(this.getLevel(), var1.getMiddleBlockX(), var1.getMiddleBlockZ());
         this.seamChecked = true;
      }

      return this.seamLayout;
   }

   @Unique
   private @Nullable BlockState cubism$outsideState(BlockPos var1) {
      SeamLayout var2 = this.cubism$layout();
      if (var2 != null && !var2.insideWedge(var1.getX(), var1.getY(), var1.getZ())) {
         return var2.belowCubeSurface(var1.getX(), var1.getY(), var1.getZ()) ? Blocks.STONE.defaultBlockState() : Blocks.AIR.defaultBlockState();
      } else {
         return null;
      }
   }

   @Inject(method = "getBlockState", at = @At("HEAD"), cancellable = true)
   private void cubism$outsideBlock(BlockPos var1, CallbackInfoReturnable<BlockState> var2) {
      BlockState var3 = this.cubism$outsideState(var1);
      if (var3 != null) {
         FeatureTransaction var4 = var3.is(Blocks.STONE) ? FeatureTransaction.open() : null;
         if (var4 != null) {
            var4.refused(var1);
         }

         var2.setReturnValue(var3);
      }
   }

   @Inject(method = "getFluidState", at = @At("HEAD"), cancellable = true)
   private void cubism$outsideFluid(BlockPos var1, CallbackInfoReturnable<FluidState> var2) {
      if (this.cubism$outsideState(var1) != null) {
         var2.setReturnValue(Fluids.EMPTY.defaultFluidState());
      }
   }

   @Inject(method = "setBlock", at = @At("HEAD"), cancellable = true)
   private void cubism$noWriteOutside(BlockPos var1, BlockState var2, int var3, int var4, CallbackInfoReturnable<Boolean> var5) {
      FeatureTransaction var6 = this.cubism$layout() == null ? null : FeatureTransaction.open();
      boolean var7 = this.cubism$outsideState(var1) != null;
      if (StructureAudit.ENABLED && this.cubism$layout() != null) {
         StructureAudit.write(var1, !var7);
      }

      if (var7) {
         if (var6 != null) {
            var6.refused(var1);
         }

         var5.setReturnValue(false);
      } else if (var6 != null) {
         var6.accepted(var1, ((WorldGenRegion)(Object)this).getBlockState(var1));
      }
   }
}
