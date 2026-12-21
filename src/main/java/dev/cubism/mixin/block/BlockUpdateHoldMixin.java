package dev.cubism.mixin.block;

import dev.cubism.cube.SeamLayout;
import dev.cubism.seam.SeamInteraction;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.BlockBehaviour.BlockStateBase;
import net.minecraft.world.phys.AABB;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(BlockStateBase.class)
public abstract class BlockUpdateHoldMixin {
   @Inject(method = "handleNeighborChanged", at = @At("HEAD"), cancellable = true)
   private void cubism$holdNeighborChange(Level var1, BlockPos var2, Block var3, BlockPos var4, boolean var5, CallbackInfo var6) {
      if (cubism$ownerMissing(var1, var2)) {
         var6.cancel();
      }
   }

   @Inject(method = "updateShape", at = @At("HEAD"), cancellable = true)
   private void cubism$holdShapeUpdate(
      Direction var1, BlockState var2, LevelAccessor var3, BlockPos var4, BlockPos var5, CallbackInfoReturnable<BlockState> var6
   ) {
      if (cubism$ownerMissing(var3, var4)) {
         var6.setReturnValue((BlockState)(Object)(Object)this);
      }
   }

   @Unique
   private static boolean cubism$ownerMissing(LevelReader var0, BlockPos var1) {
      if (var0 instanceof ServerLevel var2) {
         SeamLayout var3 = SeamLayout.at(var2, var1);
         return var3 != null && SeamInteraction.ownerMissing(var2, var3, new AABB(var1).inflate(1.0));
      } else {
         return false;
      }
   }
}
