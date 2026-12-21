package dev.cubism.mixin.mob;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import dev.cubism.seam.SeamInteraction;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.behavior.CrossbowAttack;
import net.minecraft.world.entity.ai.goal.RangedAttackGoal;
import net.minecraft.world.entity.ai.goal.RangedBowAttackGoal;
import net.minecraft.world.entity.ai.goal.RangedCrossbowAttackGoal;
import net.minecraft.world.entity.monster.RangedAttackMob;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin({RangedAttackGoal.class, RangedBowAttackGoal.class, RangedCrossbowAttackGoal.class, CrossbowAttack.class})
public abstract class RangedAttackMixin {
   @WrapOperation(
      method = "tick",
      at = @At(
         value = "INVOKE",
         target = "Lnet/minecraft/world/entity/monster/RangedAttackMob;performRangedAttack(Lnet/minecraft/world/entity/LivingEntity;F)V"
      ),
      require = 0
   )
   private void cubism$aimAcrossSeam(RangedAttackMob var1, LivingEntity var2, float var3, Operation<Void> var4) {
      SeamInteraction.withTargetShown((Entity)var1, var2, () -> var4.call(new Object[]{var1, var2, var3}));
   }
}
