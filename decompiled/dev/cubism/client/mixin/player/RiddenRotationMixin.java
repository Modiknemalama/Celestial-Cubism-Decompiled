package dev.cubism.client.mixin.player;

import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import dev.cubism.client.CubeFlight;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.animal.horse.AbstractHorse;
import net.minecraft.world.phys.Vec2;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(AbstractHorse.class)
public abstract class RiddenRotationMixin {
   @ModifyReturnValue(method = "getRiddenRotation", at = @At("RETURN"))
   private Vec2 cubism$screenHeading(Vec2 var1, LivingEntity var2) {
      return var2 instanceof LocalPlayer var3 ? new Vec2(var1.x, CubeFlight.moveYaw(var3)) : var1;
   }
}
