package dev.cubism.mixin.mob;

import dev.cubism.cube.SeamLayout;
import dev.cubism.seam.SeamInteraction;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.control.LookControl;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(LookControl.class)
public abstract class LookControlMixin {
   @Shadow
   @Final
   protected Mob mob;

   @Shadow
   public abstract void setLookAt(double var1, double var3, double var5, float var7, float var8);

   @Inject(method = "setLookAt(DDDFF)V", at = @At("HEAD"), cancellable = true)
   private void cubism$lookAcrossSeam(double var1, double var3, double var5, float var7, float var8, CallbackInfo var9) {
      SeamLayout var10 = SeamLayout.of(this.mob);
      int[] var11 = var10 == null ? null : SeamInteraction.regionMotion(var10, var1, var5, this.mob.getX(), this.mob.getZ());
      if (var11 != null) {
         Vec3 var12 = SeamInteraction.move(var11, new Vec3(var1, var3, var5));
         this.setLookAt(var12.x, var12.y, var12.z, var7, var8);
         var9.cancel();
      }
   }
}
