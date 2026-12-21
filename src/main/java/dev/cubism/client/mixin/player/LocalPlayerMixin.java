package dev.cubism.client.mixin.player;

import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import dev.cubism.client.CubeFlight;
import dev.cubism.client.debug.DebugTrace;
import dev.cubism.seam.ItemAim;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.MoverType;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import org.joml.Quaternionf;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(LocalPlayer.class)
public abstract class LocalPlayerMixin extends LivingEntity implements ItemAim.Source {
   protected LocalPlayerMixin(EntityType<? extends LivingEntity> var1, Level var2) {
      super(var1, var2);
   }

   @Override
   public Vec3 cubism$itemEye() {
      return CubeFlight.eyePosition(this, 1.0F, this.getEyePosition());
   }

   @WrapMethod(method = "move")
   private void cubism$moveFromAirFrame(MoverType var1, Vec3 var2, Operation<Void> var3) {
      if (CubeFlight.inFrame()) {
         CubeFlight.moveInFaceFrame((LocalPlayer)(Object)this, var2, var2x -> var3.call(new Object[]{var1, var2x}));
      } else {
         var3.call(new Object[]{var1, var2});
      }
   }

   @WrapOperation(method = "aiStep", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/phys/Vec3;add(DDD)Lnet/minecraft/world/phys/Vec3;"))
   private Vec3 cubism$flyUpInAirFrame(Vec3 var1, double var2, double var4, double var6, Operation<Vec3> var8) {
      Vec3 var9 = CubeFlight.upInFrame((LocalPlayer)(Object)this, new Vec3(var2, var4, var6));
      return (Vec3)var8.call(new Object[]{var1, var9.x, var9.y, var9.z});
   }

   @Inject(method = "aiStep", at = @At("TAIL"))
   private void cubism$tickFlight(CallbackInfo var1) {
      CubeFlight.tick((LocalPlayer)(Object)this);
      DebugTrace.fall((LocalPlayer)(Object)this);
   }

   public void turn(double var1, double var3) {
      if (!CubeFlight.turn((LocalPlayer)(Object)this, var1, var3)) {
         super.turn(var1, var3);
      }
   }

   public void moveRelative(float var1, Vec3 var2) {
      LocalPlayer var3 = (LocalPlayer)(Object)this;
      Quaternionf var4 = CubeFlight.spaceMoveFrame(var3);
      Vec3 var5 = var4 == null
         ? EntityMovementAccessor.cubism$getInputVector(var2, var1, CubeFlight.moveYaw(var3))
         : CubeFlight.fromFrame(var4, EntityMovementAccessor.cubism$getInputVector(var2, var1, CubeFlight.yawInFrame(var3, var4)));
      this.setDeltaMovement(this.getDeltaMovement().add(var5));
   }
}
