package dev.cubism.mixin.entity;

import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import dev.cubism.cube.SeamLayout;
import dev.cubism.end.EndPlanet;
import dev.cubism.seam.SeamInteraction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import org.spongepowered.asm.mixin.Mixin;

@Mixin(ServerLevel.class)
public abstract class EntityTickHoldMixin {
   @WrapMethod(method = "tickNonPassenger")
   private void cubism$holdNearMissingSeam(Entity var1, Operation<Void> var2) {
      SeamLayout var3 = var1 instanceof Player ? null : SeamLayout.of(var1);
      if (var3 == null || EndPlanet.isFightEntity(var3, var1) || !SeamInteraction.ownerMissing((ServerLevel)(Object)this, var3, var1.getBoundingBox().inflate(1.0))) {
         var2.call(new Object[]{var1});
      }
   }
}
