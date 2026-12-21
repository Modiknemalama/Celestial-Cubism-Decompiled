package dev.cubism.mixin.entity;

import dev.cubism.cube.SeamLayout;
import dev.cubism.gravity.GravityEntityAccess;
import dev.cubism.seam.SeamCrossing;
import net.minecraft.core.BlockPos;
import net.minecraft.tags.FluidTags;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.vehicle.Boat;
import net.minecraft.world.entity.vehicle.Boat.Status;
import net.minecraft.world.level.material.FluidState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(Boat.class)
public abstract class AbstractBoatMixin {
   @Shadow
   private Status status;

   @Inject(method = "floatBoat", at = @At("TAIL"))
   private void cubism$edgeGravity(CallbackInfo var1) {
      Boat var2 = (Boat)(Object)this;
      if (this.status == Status.IN_AIR) {
         SeamLayout var3 = SeamLayout.of(var2);
         Vec3 var4 = var3 == null ? null : SeamCrossing.spacePull(var3, var2);
         if (var4 == null) {
            var4 = ((GravityEntityAccess)var2).cubism$edgePull();
         }

         if (var4 != null) {
            double var5 = var2.getGravity();
            var2.setDeltaMovement(var2.getDeltaMovement().add(var4.x * var5, (var4.y + 1.0) * var5, var4.z * var5));
         }
      }
   }

   @Inject(method = "isUnderwater", at = @At("HEAD"), cancellable = true)
   private void cubism$underwaterOnCurve(CallbackInfoReturnable<Status> var1) {
      Boat var2 = (Boat)(Object)this;
      SeamLayout var3 = SeamLayout.of(var2);
      if (var3 != null && var3.inRoundedEdgeBand(Mth.floor(var2.getX()), Mth.floor(var2.getZ()))) {
         AABB var4 = var2.getBoundingBox();
         BlockPos var5 = BlockPos.containing(var2.getX(), var4.maxY, var2.getZ());
         FluidState var6 = var2.level().getFluidState(var5);
         if (var6.is(FluidTags.WATER) && var4.maxY + 0.001 < var5.getY() + var6.getHeight(var2.level(), var5)) {
            var1.setReturnValue(var6.isSource() ? Status.UNDER_WATER : Status.UNDER_FLOWING_WATER);
         } else {
            var1.setReturnValue(null);
         }
      }
   }
}
