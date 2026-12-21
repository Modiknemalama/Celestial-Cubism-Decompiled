package dev.cubism.mixin.block;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import dev.cubism.seam.SeamUpdates;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.redstone.InstantNeighborUpdater;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(InstantNeighborUpdater.class)
public abstract class InstantNeighborUpdaterMixin {
   @WrapOperation(
      method = "neighborChanged(Lnet/minecraft/world/level/block/state/BlockState;Lnet/minecraft/core/BlockPos;Lnet/minecraft/world/level/block/Block;Lnet/minecraft/core/BlockPos;Z)V",
      at = @At(
         value = "INVOKE",
         target = "Lnet/minecraft/world/level/redstone/NeighborUpdater;executeUpdate(Lnet/minecraft/world/level/Level;Lnet/minecraft/world/level/block/state/BlockState;Lnet/minecraft/core/BlockPos;Lnet/minecraft/world/level/block/Block;Lnet/minecraft/core/BlockPos;Z)V"
      )
   )
   private void cubism$updateAcrossSeam(Level var1, BlockState var2, BlockPos var3, Block var4, BlockPos var5, boolean var6, Operation<Void> var7) {
      SeamUpdates.neighborChanged(var1, var2, var3, var4, var5, var6, var7);
   }

   @WrapOperation(
      method = "shapeUpdate",
      at = @At(
         value = "INVOKE",
         target = "Lnet/minecraft/world/level/redstone/NeighborUpdater;executeShapeUpdate(Lnet/minecraft/world/level/LevelAccessor;Lnet/minecraft/core/Direction;Lnet/minecraft/world/level/block/state/BlockState;Lnet/minecraft/core/BlockPos;Lnet/minecraft/core/BlockPos;II)V"
      )
   )
   private void cubism$shapeAcrossSeam(
      LevelAccessor var1, Direction var2, BlockState var3, BlockPos var4, BlockPos var5, int var6, int var7, Operation<Void> var8
   ) {
      SeamUpdates.shapeUpdate(var1, var2, var3, var4, var5, var6, var7, var8);
   }
}
