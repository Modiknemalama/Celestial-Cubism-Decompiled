package dev.cubism.mixin.block;

import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import dev.cubism.cube.SeamLayout;
import dev.cubism.seam.SeamContact;
import dev.cubism.seam.SeamInteraction;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Direction.Axis;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.FlowingFluid;
import net.minecraft.world.level.material.Fluid;
import net.minecraft.world.level.material.FluidState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(FlowingFluid.class)
public abstract class FlowingFluidMixin {
   @Unique
   private static final Direction[] WAIT_DIRECTIONS = new Direction[]{Direction.DOWN, Direction.NORTH, Direction.SOUTH, Direction.WEST, Direction.EAST};

   @Shadow
   protected abstract FluidState getNewLiquid(Level var1, BlockPos var2, BlockState var3);

   @Shadow
   protected abstract int getDropOff(LevelReader var1);

   @Shadow
   private void spreadToSides(Level var1, BlockPos var2, FluidState var3, BlockState var4) {
      throw new AssertionError();
   }

   @Shadow
   private boolean canPassThrough(BlockGetter var1, Fluid var2, BlockPos var3, BlockState var4, Direction var5, BlockPos var6, BlockState var7, FluidState var8) {
      throw new AssertionError();
   }

   @Shadow
   protected abstract void spreadTo(LevelAccessor var1, BlockPos var2, BlockState var3, Direction var4, FluidState var5);

   @WrapOperation(
      method = {"spread", "spreadToSides", "getNewLiquid", "lambda$getSpread$4"},
      at = @At(
         value = "INVOKE",
         target = "Lnet/minecraft/world/level/Level;getBlockState(Lnet/minecraft/core/BlockPos;)Lnet/minecraft/world/level/block/state/BlockState;"
      )
   )
   private BlockState cubism$readAcrossSeam(Level var1, BlockPos var2, Operation<BlockState> var3) {
      return cubism$fluidBlockState(var1, var2, var3);
   }

   @WrapOperation(
      method = "lambda$getSpread$3",
      at = @At(
         value = "INVOKE",
         target = "Lnet/minecraft/world/level/Level;getBlockState(Lnet/minecraft/core/BlockPos;)Lnet/minecraft/world/level/block/state/BlockState;"
      )
   )
   private static BlockState cubism$readSpreadCacheAcrossSeam(Level var0, BlockPos var1, Operation<BlockState> var2) {
      return cubism$fluidBlockState(var0, var1, var2);
   }

   @Unique
   private static BlockState cubism$fluidBlockState(Level var0, BlockPos var1, Operation<BlockState> var2) {
      SeamLayout var3 = var0 instanceof ServerLevel var4 ? SeamLayout.at(var4, var1) : null;
      return var3 == null ? (BlockState)var2.call(new Object[]{var0, var1}) : SeamInteraction.stateAcrossSeam((ServerLevel)var0, var3, var1);
   }

   @Inject(method = "spreadTo", at = @At("HEAD"), cancellable = true)
   private void cubism$flowAcrossSeam(LevelAccessor var1, BlockPos var2, BlockState var3, Direction var4, FluidState var5, CallbackInfo var6) {
      if (var1 instanceof ServerLevel var7) {
         SeamLayout var8 = SeamLayout.at(var7, var2);
         if (var8 != null) {
            BlockPos var9 = SeamInteraction.owner(var8, var2);
            if (var9 != var2) {
               var6.cancel();
               if (SeamInteraction.loadedOwner(var7, var8, var2) != null) {
                  BlockState var10 = var7.getBlockState(var9);
                  FluidState var11 = this.getNewLiquid(var7, var9, var10);
                  if (!var11.isEmpty() && !var11.equals(var10.getFluidState())) {
                     this.spreadTo(var1, var9, var10, SeamContact.turned(var7, var2, var9, var4), var11);
                  }
               }
            }
         }
      }
   }

   @ModifyReturnValue(method = "getNewLiquid", at = @At("RETURN"))
   private FluidState cubism$pouredAcrossSeam(FluidState var1, Level var2, BlockPos var3, BlockState var4) {
      if (!var1.isSource() && var1.getAmount() != 8) {
         SeamLayout var5 = SeamLayout.at(var2, var3);
         if (var5 != null && SeamInteraction.owner(var5, var3) == var3) {
            FlowingFluid var6 = (FlowingFluid)(Object)(Object)this;
            int var7 = var1.getAmount();
            Direction[] var11;
            int var10 = (var11 = Direction.values()).length;

            for (int var9 = 0; var9 < var10; var9++) {
               Direction var8 = var11[var9];
               BlockPos var12 = var3.relative(var8);
               BlockPos var13 = SeamInteraction.loadedOwner(var2, var5, var12);
               if (var13 != null && var13 != var12) {
                  FluidState var14 = var2.getFluidState(var13);
                  if (var14.getType().isSame(var6)) {
                     if (var13.getY() > var3.getY()) {
                        return var6.getFlowing(8, true);
                     }

                     if (var13.getY() == var3.getY() && var8.getAxis() == Axis.Y) {
                        var7 = Math.max(var7, var14.getAmount() - this.getDropOff(var2));
                     }
                  }
               }
            }

            return var7 == var1.getAmount() ? var1 : (var7 <= 0 ? var1 : var6.getFlowing(var7, false));
         } else {
            return var1;
         }
      } else {
         return var1;
      }
   }

   @Inject(method = "spread", at = @At("HEAD"), cancellable = true)
   private void cubism$containSideAndBottomFaceFluids(Level var1, BlockPos var2, FluidState var3, CallbackInfo var4) {
      SeamLayout var5 = SeamLayout.at(var1, var2);
      if (var5 != null && var1 instanceof ServerLevel var6) {
         if (!var5.insideWedge(var2.getX(), var2.getY(), var2.getZ())) {
            var4.cancel();
         } else if (this.cubism$waitForNeighborFace(var6, var5, var2, var3)) {
            var4.cancel();
         } else if (this.cubism$spreadOnDiagonal(var6, var5, var2, var1.getBlockState(var2), var3)) {
            var4.cancel();
         }
      }
   }

   @Unique
   private boolean cubism$waitForNeighborFace(ServerLevel var1, SeamLayout var2, BlockPos var3, FluidState var4) {
      Direction[] var8 = WAIT_DIRECTIONS;
      int var7 = WAIT_DIRECTIONS.length;

      for (int var6 = 0; var6 < var7; var6++) {
         Direction var5 = var8[var6];
         if (SeamInteraction.loadedOwner(var1, var2, var3.relative(var5)) == null) {
            var1.scheduleTick(var3, var4.getType(), 20);
            return true;
         }
      }

      return false;
   }

   @Unique
   private boolean cubism$spreadOnDiagonal(ServerLevel var1, SeamLayout var2, BlockPos var3, BlockState var4, FluidState var5) {
      BlockPos var6 = var3.below();
      BlockPos var7 = SeamInteraction.owner(var2, var6);
      if (var7 == var6 || var7.getY() != var3.getY()) {
         return false;
      }

      if (var5.isEmpty()) {
         return true;
      }

      this.spreadToSides(var1, var3, var5, var4);
      int var8 = var5.getValue(FlowingFluid.FALLING) ? 7 : var5.getAmount() - this.getDropOff(var1);
      BlockState var9 = SeamInteraction.stateAcrossSeam(var1, var2, var6);
      if (var8 > 0 && this.canPassThrough(var1, var5.getType(), var3, var4, Direction.DOWN, var6, var9, var9.getFluidState())) {
         this.spreadTo(var1, var6, var9, Direction.DOWN, var5);
      }

      return true;
   }

   @Inject(method = "isWaterHole", at = @At("HEAD"), cancellable = true)
   private void cubism$holeByAltitude(
      BlockGetter var1, Fluid var2, BlockPos var3, BlockState var4, BlockPos var5, BlockState var6, CallbackInfoReturnable<Boolean> var7
   ) {
      SeamLayout var8 = var1 instanceof ServerLevel var9 ? SeamLayout.at(var9, var3) : null;
      if (var8 != null && SeamInteraction.owner(var8, var5).getY() >= SeamInteraction.owner(var8, var3).getY()) {
         var7.setReturnValue(false);
      }
   }

   @WrapOperation(
      method = {"getSpread", "getSlopeDistance"},
      at = @At(
         value = "INVOKE",
         target = "Lnet/minecraft/world/level/material/FlowingFluid;canPassThrough(Lnet/minecraft/world/level/BlockGetter;Lnet/minecraft/world/level/material/Fluid;Lnet/minecraft/core/BlockPos;Lnet/minecraft/world/level/block/state/BlockState;Lnet/minecraft/core/Direction;Lnet/minecraft/core/BlockPos;Lnet/minecraft/world/level/block/state/BlockState;Lnet/minecraft/world/level/material/FluidState;)Z"
      )
   )
   private boolean cubism$searchInFace(
      FlowingFluid var1,
      BlockGetter var2,
      Fluid var3,
      BlockPos var4,
      BlockState var5,
      Direction var6,
      BlockPos var7,
      BlockState var8,
      FluidState var9,
      Operation<Boolean> var10
   ) {
      return (Boolean)var10.call(new Object[]{var1, var2, var3, var4, var5, var6, var7, var8, var9}) && !this.cubism$climbs(var2, var4, var7);
   }

   @Unique
   private boolean cubism$climbs(BlockGetter var1, BlockPos var2, BlockPos var3) {
      SeamLayout var4 = var1 instanceof ServerLevel var5 ? SeamLayout.at(var5, var2) : null;
      return var4 != null && SeamInteraction.owner(var4, var3).getY() != SeamInteraction.owner(var4, var2).getY();
   }
}
