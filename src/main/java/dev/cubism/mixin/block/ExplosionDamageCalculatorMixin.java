package dev.cubism.mixin.block;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import dev.cubism.cube.SeamLayout;
import dev.cubism.seam.SeamInteraction;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.ExplosionDamageCalculator;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(ExplosionDamageCalculator.class)
public abstract class ExplosionDamageCalculatorMixin {
   @WrapOperation(
      method = "getEntityDamageAmount",
      at = @At(value = "INVOKE", target = "Lnet/minecraft/world/entity/Entity;distanceToSqr(Lnet/minecraft/world/phys/Vec3;)D")
   )
   private double cubism$damageDistanceAcrossSeam(Entity var1, Vec3 var2, Operation<Double> var3) {
      SeamLayout var4 = SeamLayout.at(var1.level(), BlockPos.containing(var2));
      return (Double)var3.call(new Object[]{var1, var4 == null ? var2 : SeamInteraction.intoRegionOf(var4, var2, var1.getX(), var1.getZ())});
   }
}
