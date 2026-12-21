package dev.cubism.mixin.entity;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import dev.cubism.cube.SeamLayout;
import dev.cubism.gravity.GravityLock;
import dev.cubism.seam.SeamInteraction;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(Player.class)
public abstract class PlayerMixin extends LivingEntity {
   protected PlayerMixin(EntityType<? extends LivingEntity> var1, Level var2) {
      super(var1, var2);
   }

   @Inject(method = "tick", at = @At("TAIL"))
   private void cubism$bootsTick(CallbackInfo var1) {
      GravityLock.tickBoots((Player)(Object)this);
   }

   @Inject(method = "canInteractWithBlock", at = @At("RETURN"), cancellable = true)
   private void cubism$reachAcrossSeams(BlockPos var1, double var2, CallbackInfoReturnable<Boolean> var4) {
      SeamLayout var5 = var4.getReturnValueZ() ? null : SeamLayout.of(this);
      BlockPos var6 = var5 == null ? null : SeamInteraction.inRegionOf(var5, var1, this.getBlockX());
      if (var6 != null) {
         double var7 = ((Player)(Object)this).blockInteractionRange() + var2;
         var4.setReturnValue(new AABB(var6).distanceToSqr(this.getEyePosition()) < var7 * var7);
      }
   }

   @Inject(method = "canInteractWithEntity(Lnet/minecraft/world/phys/AABB;D)Z", at = @At("RETURN"), cancellable = true)
   private void cubism$entityReachAcrossSeams(AABB var1, double var2, CallbackInfoReturnable<Boolean> var4) {
      AABB var5 = var4.getReturnValueZ() ? null : this.cubism$shownBox(var1);
      if (var5 != null) {
         var4.setReturnValue(((Player)(Object)this).canInteractWithEntity(var5, var2));
      }
   }

   @Unique
   private @Nullable AABB cubism$shownBox(AABB var1) {
      SeamLayout var2 = SeamLayout.of(this);
      AABB var3 = var2 == null ? var1 : SeamInteraction.intoRegionOf(var2, var1, this.getX(), this.getZ());
      return var3 == var1 ? null : var3;
   }

   @WrapOperation(method = "attack", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/entity/LivingEntity;knockback(DDD)V"))
   private void cubism$extraKnockbackAcrossSeam(LivingEntity var1, double var2, double var4, double var6, Operation<Void> var8) {
      SeamLayout var9 = SeamLayout.of(this);
      Vec3 var10 = var9 == null
         ? new Vec3(var4, 0.0, var6)
         : SeamInteraction.turnIntoRegionOf(var9, new Vec3(var4, 0.0, var6), this.getX(), this.getZ(), var1.getX(), var1.getZ());
      var8.call(new Object[]{var1, var2, var10.x, var10.z});
   }

   @WrapOperation(
      method = "attack",
      at = @At(
         value = "INVOKE",
         target = "Lnet/minecraft/world/level/Level;getEntitiesOfClass(Ljava/lang/Class;Lnet/minecraft/world/phys/AABB;)Ljava/util/List;"
      )
   )
   private <T> List<T> cubism$sweepAcrossSeams(Level var1, Class<T> var2, AABB var3, Operation<List<T>> var4) {
      SeamLayout var5 = SeamLayout.of(this);
      Vec3 var6 = var3.getCenter();
      return var5 == null
         ? (List)var4.call(new Object[]{var1, var2, var3})
         : SeamInteraction.acrossSeams(var5, var6.x, var6.z, var3, var3x -> (List<T>)var4.call(new Object[]{var1, var2, var3x}));
   }

   @WrapOperation(
      method = "aiStep",
      at = @At(
         value = "INVOKE",
         target = "Lnet/minecraft/world/level/Level;getEntities(Lnet/minecraft/world/entity/Entity;Lnet/minecraft/world/phys/AABB;)Ljava/util/List;"
      )
   )
   private List<Entity> cubism$pickUpAcrossSeams(Level var1, Entity var2, AABB var3, Operation<List<Entity>> var4) {
      SeamLayout var5 = SeamLayout.of(this);
      return var5 == null
         ? (List)var4.call(new Object[]{var1, var2, var3})
         : SeamInteraction.acrossSeams(var5, this.getX(), this.getZ(), var3, var3x -> (List<Entity>)var4.call(new Object[]{var1, var2, var3x}));
   }
}
