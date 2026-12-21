package dev.cubism.mixin.end;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import dev.cubism.cube.SeamLayout;
import dev.cubism.end.EndPlanet;
import dev.cubism.end.OrbitalCrystal;
import dev.cubism.end.OrbitalPillars;
import net.minecraft.core.BlockPos;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.network.syncher.SynchedEntityData.Builder;
import net.minecraft.world.entity.boss.enderdragon.EndCrystal;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(EndCrystal.class)
public abstract class EndCrystalMixin implements OrbitalCrystal {
   @Unique
   private static final EntityDataAccessor<Integer> cubism$SLOT = SynchedEntityData.defineId(EndCrystal.class, EntityDataSerializers.INT);

   @Inject(method = "defineSynchedData", at = @At("TAIL"))
   private void cubism$defineSlot(Builder var1, CallbackInfo var2) {
      var1.define(cubism$SLOT, -1);
   }

   @Override
   public int cubism$orbitalSlot() {
      return (Integer)((EndCrystal)(Object)this).getEntityData().get(cubism$SLOT);
   }

   @Override
   public void cubism$orbitalSlot(int var1) {
      ((EndCrystal)(Object)this).getEntityData().set(cubism$SLOT, var1);
   }

   @Inject(method = "tick", at = @At("HEAD"))
   private void cubism$positionBeforeCombat(CallbackInfo var1) {
      int var2 = this.cubism$orbitalSlot();
      if (var2 >= 0) {
         EndCrystal var3 = (EndCrystal)(Object)this;
         SeamLayout var4 = SeamLayout.of(var3);
         if (var4 != null && var4.gridId().equals(EndPlanet.ID)) {
            var3.setPos(OrbitalPillars.position(var4, var2, var3.level().getGameTime()));
         }
      }
   }

   @WrapOperation(
      method = "tick",
      at = @At(
         value = "INVOKE",
         target = "Lnet/minecraft/world/level/Level;setBlockAndUpdate(Lnet/minecraft/core/BlockPos;Lnet/minecraft/world/level/block/state/BlockState;)Z"
      )
   )
   private boolean cubism$noFireTrail(Level var1, BlockPos var2, BlockState var3, Operation<Boolean> var4) {
      return !OrbitalPillars.isOrbital((EndCrystal)(Object)this) && (Boolean)var4.call(new Object[]{var1, var2, var3});
   }
}
