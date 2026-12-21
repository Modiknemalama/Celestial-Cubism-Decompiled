package dev.cubism.mixin.end;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.boss.enderdragon.EnderDragon;
import net.minecraft.world.entity.boss.enderdragon.phases.AbstractDragonPhaseInstance;
import net.minecraft.world.entity.boss.enderdragon.phases.DragonLandingApproachPhase;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(DragonLandingApproachPhase.class)
public abstract class DragonLandingApproachMixin extends AbstractDragonPhaseInstance {
   protected DragonLandingApproachMixin(EnderDragon var1) {
      super(var1);
   }

   @ModifyExpressionValue(method = "findNewTarget", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/entity/player/Player;getX()D"))
   private double cubism$localPlayerX(double var1) {
      return var1 - this.dragon.getFightOrigin().getX();
   }

   @ModifyExpressionValue(method = "findNewTarget", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/entity/player/Player;getZ()D"))
   private double cubism$localPlayerZ(double var1) {
      return var1 - this.dragon.getFightOrigin().getZ();
   }

   @WrapOperation(
      method = "findNewTarget",
      at = @At(value = "INVOKE", target = "Lnet/minecraft/world/entity/boss/enderdragon/EnderDragon;findClosestNode(DDD)I")
   )
   private int cubism$findApproachNode(EnderDragon var1, double var2, double var4, double var6, Operation<Integer> var8) {
      BlockPos var9 = var1.getFightOrigin();
      return (Integer)var8.call(new Object[]{var1, var2 + var9.getX(), var4, var6 + var9.getZ()});
   }
}
