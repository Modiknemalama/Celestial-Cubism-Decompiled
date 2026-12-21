package dev.cubism.mixin.mob;

import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import dev.cubism.seam.SeamInteraction;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.monster.Blaze;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;

@Mixin(targets = "net.minecraft.world.entity.monster.Blaze$BlazeAttackGoal")
public abstract class BlazeAttackGoalMixin {
   @Shadow
   @Final
   private Blaze blaze;

   @WrapMethod(method = "tick")
   private void cubism$targetShown(Operation<Void> var1) {
      LivingEntity var2 = this.blaze.getTarget();
      if (var2 != null) {
         this.blaze.getSensing().hasLineOfSight(var2);
      }

      SeamInteraction.withTargetShown(this.blaze, var2, () -> var1.call(new Object[0]));
   }
}
