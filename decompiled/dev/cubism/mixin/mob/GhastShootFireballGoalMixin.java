package dev.cubism.mixin.mob;

import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import dev.cubism.seam.SeamInteraction;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.monster.Ghast;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(targets = "net.minecraft.world.entity.monster.Ghast$GhastShootFireballGoal")
public abstract class GhastShootFireballGoalMixin {
   @Shadow
   @Final
   private Ghast ghast;
   @Unique
   private boolean cubism$seesTarget;

   @WrapMethod(method = "tick")
   private void cubism$targetShown(Operation<Void> var1) {
      LivingEntity var2 = this.ghast.getTarget();
      this.cubism$seesTarget = var2 != null && this.ghast.hasLineOfSight(var2);
      SeamInteraction.withTargetShown(this.ghast, var2, () -> var1.call(new Object[0]));
   }

   @WrapOperation(
      method = "tick",
      at = @At(value = "INVOKE", target = "Lnet/minecraft/world/entity/monster/Ghast;hasLineOfSight(Lnet/minecraft/world/entity/Entity;)Z")
   )
   private boolean cubism$seesTarget(Ghast var1, Entity var2, Operation<Boolean> var3) {
      return this.cubism$seesTarget;
   }
}
