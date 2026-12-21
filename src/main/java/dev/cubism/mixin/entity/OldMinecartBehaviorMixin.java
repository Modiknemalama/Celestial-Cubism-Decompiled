package dev.cubism.mixin.entity;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import dev.cubism.cube.SeamLayout;
import dev.cubism.seam.SeamCrossing;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.vehicle.AbstractMinecart;
import net.minecraft.world.level.block.BaseRailBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Constant;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyConstant;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(AbstractMinecart.class)
public abstract class OldMinecartBehaviorMixin {
   @ModifyExpressionValue(
      method = "moveAlongTrack",
      at = @At(value = "INVOKE", target = "Lnet/minecraft/world/entity/vehicle/AbstractMinecart;getSlopeAdjustment()D")
   )
   private double cubism$noStraightSlide(double var1) {
      return this.cubism$turned() ? 0.0 : var1;
   }

   @ModifyConstant(method = "moveAlongTrack", require = 1, constant = @Constant(doubleValue = 0.05))
   private double cubism$noStraightDrop(double var1) {
      return this.cubism$turned() ? 0.0 : var1;
   }

   @Unique
   private boolean cubism$turned() {
      AbstractMinecart var1 = (AbstractMinecart)(Object)this;
      SeamLayout var2 = SeamLayout.of(var1);
      if (var2 == null) {
         return false;
      }

      Vec3 var3 = var1.getBoundingBox().getCenter();
      return var2.gravity.airGravity(var3.x, var3.y, var3.z) != null;
   }

   @Inject(method = "moveAlongTrack", at = @At("HEAD"))
   private void cubism$turnedSlide(BlockPos var1, BlockState var2, CallbackInfo var3) {
      AbstractMinecart var4 = (AbstractMinecart)(Object)this;
      Block var6;
      if ((var6 = var2.getBlock()) instanceof BaseRailBlock) {
         BaseRailBlock var5 = (BaseRailBlock)var6;
         Vec3 var7 = SeamCrossing.slopePull(
            var4, var5.getRailDirection(var2, var4.level(), var1, var4), var4.isInWater() ? var4.getSlopeAdjustment() * 0.2 : var4.getSlopeAdjustment()
         );
         if (var7 != null) {
            var4.setDeltaMovement(var4.getDeltaMovement().add(var7));
         }
      }
   }
}
