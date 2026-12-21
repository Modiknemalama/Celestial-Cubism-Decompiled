package dev.cubism.mixin.mob;

import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import dev.cubism.seam.SeamInteraction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.ai.memory.MemoryModuleType;
import net.minecraft.world.entity.monster.breeze.Breeze;
import net.minecraft.world.entity.monster.breeze.Shoot;
import org.spongepowered.asm.mixin.Mixin;

@Mixin(Shoot.class)
public abstract class BreezeShootMixin {
   @WrapMethod(method = "tick(Lnet/minecraft/server/level/ServerLevel;Lnet/minecraft/world/entity/monster/breeze/Breeze;J)V")
   private void cubism$targetShown(ServerLevel var1, Breeze var2, long var3, Operation<Void> var5) {
      SeamInteraction.withTargetShown(
         var2, (Entity)var2.getBrain().getMemory(MemoryModuleType.ATTACK_TARGET).orElse(null), () -> var5.call(new Object[]{var1, var2, var3})
      );
   }
}
