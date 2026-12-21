package dev.cubism.mixin.entity;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import dev.cubism.cube.SeamLayout;
import dev.cubism.seam.SeamInteraction;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.FallingBlock;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(FallingBlock.class)
public abstract class FallingBlockMixin {
   @Inject(method = "tick", at = @At("HEAD"), cancellable = true)
   private void cubism$waitForEntityTicking(BlockState var1, ServerLevel var2, BlockPos var3, RandomSource var4, CallbackInfo var5) {
      if (SeamLayout.at(var2, var3) != null && !var2.isPositionEntityTicking(var3)) {
         var2.scheduleTick(var3, (Block)(Object)this, 20);
         var5.cancel();
      }
   }

   @WrapOperation(
      method = "tick",
      at = @At(
         value = "INVOKE",
         target = "Lnet/minecraft/server/level/ServerLevel;getBlockState(Lnet/minecraft/core/BlockPos;)Lnet/minecraft/world/level/block/state/BlockState;"
      )
   )
   private BlockState cubism$supportAcrossSeam(ServerLevel var1, BlockPos var2, Operation<BlockState> var3) {
      SeamLayout var4 = SeamLayout.at(var1, var2);
      return var4 == null ? (BlockState)var3.call(new Object[]{var1, var2}) : SeamInteraction.stateAcrossSeam(var1, var4, var2);
   }
}
