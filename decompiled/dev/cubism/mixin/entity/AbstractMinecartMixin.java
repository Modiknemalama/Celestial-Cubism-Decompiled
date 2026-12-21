package dev.cubism.mixin.entity;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import dev.cubism.seam.SeamCrossing;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.vehicle.AbstractMinecart;
import net.minecraft.world.level.block.BaseRailBlock;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(AbstractMinecart.class)
public abstract class AbstractMinecartMixin {
   @Unique
   private static final double MIN_REST = 0.25;

   @WrapOperation(
      method = "tick",
      at = @At(
         value = "INVOKE",
         target = "Lnet/minecraft/world/entity/vehicle/AbstractMinecart;moveAlongTrack(Lnet/minecraft/core/BlockPos;Lnet/minecraft/world/level/block/state/BlockState;)V"
      )
   )
   private void cubism$guideOnTrack(AbstractMinecart var1, BlockPos var2, BlockState var3, Operation<Void> var4) {
      double var5 = SeamCrossing.guideAcross(var1);
      if (var5 < 0.0) {
         var4.call(new Object[]{var1, var2, var3});
      } else if (var5 >= 0.25) {
         var1.setDeltaMovement(var1.getDeltaMovement().scale(var5));
         BlockPos var7 = var1.blockPosition();
         BlockState var8 = var1.level().getBlockState(var7);
         if (!BaseRailBlock.isRail(var8)) {
            var7 = var7.below();
            var8 = var1.level().getBlockState(var7);
         }

         if (BaseRailBlock.isRail(var8)) {
            var4.call(new Object[]{var1, var7, var8});
         }

         var1.setDeltaMovement(var1.getDeltaMovement().scale(1.0 / var5));
      }
   }

   @WrapOperation(method = "tick", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/entity/vehicle/AbstractMinecart;comeOffTrack()V"))
   private void cubism$guideOffTrack(AbstractMinecart var1, Operation<Void> var2) {
      if (SeamCrossing.guideAcross(var1) < 0.0) {
         var2.call(new Object[]{var1});
      }
   }
}
