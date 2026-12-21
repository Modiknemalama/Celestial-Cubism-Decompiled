package dev.cubism.mixin.mob;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import dev.cubism.cube.SeamLayout;
import dev.cubism.seam.SeamInteraction;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.phys.AABB;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(Mob.class)
public abstract class MobMixin {
   @ModifyExpressionValue(
      method = "isWithinMeleeAttackRange",
      at = @At(value = "INVOKE", target = "Lnet/minecraft/world/entity/LivingEntity;getHitbox()Lnet/minecraft/world/phys/AABB;")
   )
   private AABB cubism$targetHitboxAcrossSeam(AABB var1) {
      Mob var2 = (Mob)(Object)this;
      SeamLayout var3 = SeamLayout.of(var2.level());
      return var3 == null ? var1 : SeamInteraction.intoRegionOf(var3, var1, var2.getX(), var2.getZ());
   }
}
