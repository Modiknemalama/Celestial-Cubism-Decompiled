package dev.cubism.mixin.entity;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import dev.cubism.cube.CelestialTravel;
import dev.cubism.cube.SeamLayout;
import dev.cubism.gravity.GravityLock;
import dev.cubism.seam.SeamContact;
import dev.cubism.seam.SeamCrossing;
import dev.cubism.seam.SeamInteraction;
import net.minecraft.core.BlockPos;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.ClipContext.Block;
import net.minecraft.world.level.ClipContext.Fluid;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.HitResult.Type;
import org.jspecify.annotations.Nullable;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Constant;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyConstant;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(LivingEntity.class)
public abstract class LivingEntityMixin extends Entity {
   @Unique
   private static final double EDGE_GRAVITY_GROUND_GAP = 3.0;
   @Unique
   private static final double SPACE_SWIM_RISE = 0.04;
   @Unique
   private int cubism$fallStartFace = -1;
   @Shadow
   protected boolean jumping;
   @Unique
   private double cubism$coastingWeight;
   @Unique
   private boolean cubism$travelsInAir;

   public LivingEntityMixin(EntityType<?> var1, Level var2) {
      super(var1, var2);
   }

   @WrapOperation(
      method = "travel",
      at = @At(
         value = "INVOKE",
         target = "Lnet/minecraft/world/level/Level;getBlockState(Lnet/minecraft/core/BlockPos;)Lnet/minecraft/world/level/block/state/BlockState;"
      )
   )
   private BlockState cubism$frictionAcrossSeam(Level var1, BlockPos var2, Operation<BlockState> var3) {
      return SeamContact.acting(var1, var2, (BlockState)var3.call(new Object[]{var1, var2}));
   }

   @Inject(method = "travel", at = @At("HEAD"))
   private void cubism$resetAirDrag(Vec3 var1, CallbackInfo var2) {
      this.cubism$travelsInAir = false;
      this.cubism$coastingWeight = 0.0;
   }

   @Inject(
      method = "travel",
      at = @At(
         value = "INVOKE",
         target = "Lnet/minecraft/world/entity/LivingEntity;getBlockPosBelowThatAffectsMyMovement()Lnet/minecraft/core/BlockPos;",
         ordinal = 0
      )
   )
   private void cubism$sampleAirDrag(Vec3 var1, CallbackInfo var2) {
      this.cubism$travelsInAir = true;
      this.cubism$coastingWeight = CelestialTravel.coastingWeight(this);
   }

   @ModifyConstant(method = "travel", constant = {@Constant(floatValue = 0.91F), @Constant(floatValue = 0.98F)})
   private float cubism$blendAirDrag(float var1) {
      return (float)this.cubism$airDrag(var1);
   }

   @Unique
   private double cubism$airDrag(double var1) {
      return var1 + (1.0 - var1) * this.cubism$coastingWeight;
   }

   @ModifyExpressionValue(
      method = "travel",
      at = @At(value = "INVOKE", target = "Lnet/minecraft/world/level/Level;hasChunkAt(Lnet/minecraft/core/BlockPos;)Z")
   )
   private boolean cubism$noFallbackFallInSpace(boolean var1) {
      return var1 || this.cubism$coastingWeight > 0.0;
   }

   @Inject(method = "hasLineOfSight(Lnet/minecraft/world/entity/Entity;)Z", at = @At("HEAD"), cancellable = true)
   private void cubism$lineOfSightAcrossSeams(Entity var1, CallbackInfoReturnable<Boolean> var2) {
      SeamLayout var3 = var1.level() == this.level() ? SeamLayout.of(this) : null;
      int[] var4 = var3 == null ? null : SeamInteraction.regionMotion(var3, var1.getX(), var1.getZ(), this.getX(), this.getZ());
      if (var4 != null) {
         Vec3 var5 = new Vec3(this.getX(), this.getEyeY(), this.getZ());
         Vec3 var6 = SeamInteraction.move(var4, new Vec3(var1.getX(), var1.getEyeY(), var1.getZ()));
         var2.setReturnValue(
            var6.distanceTo(var5) <= 128.0
               && SeamInteraction.clip(this.level(), var3, new ClipContext(var5, var6, Block.COLLIDER, Fluid.NONE, this)).getType() == Type.MISS
         );
      }
   }

   @ModifyExpressionValue(
      method = "hurt",
      at = @At(value = "INVOKE", target = "Lnet/minecraft/world/damagesource/DamageSource;getSourcePosition()Lnet/minecraft/world/phys/Vec3;")
   )
   private @Nullable Vec3 cubism$sourceInOwnRegion(@Nullable Vec3 var1) {
      SeamLayout var2 = var1 == null ? null : SeamLayout.of(this);
      return var2 == null ? var1 : SeamInteraction.intoRegionOf(var2, var1, this.getX(), this.getZ());
   }

   @Inject(method = "travel", at = @At("TAIL"))
   private void cubism$edgeGravity(Vec3 var1, CallbackInfo var2) {
      if (this.cubism$travelsInAir) {
         SeamLayout var3 = SeamLayout.of(this);
         if (var3 != null) {
            Vec3 var4 = SeamCrossing.spacePull(var3, this);
            if (var4 != null) {
               label64:
               if (!this.isNoGravity() && !((LivingEntity)(Object)this).hasEffect(MobEffects.LEVITATION)) {
                  LivingEntityMixin var15 = this;
                  if ((Object)this instanceof Player) {
                     Player var14 = (Player)(Object)var15;
                     if (var14.getAbilities().flying) {
                        break label64;
                     }
                  }

                  double var16 = this.getGravity();
                  double var18 = this.cubism$airDrag(0.91F);
                  double var11 = this.cubism$airDrag(0.98F);
                  Vec3 var13 = new Vec3(var16 * var4.x * var18, var16 * (var4.y + 1.0) * var11, var16 * var4.z * var18);
                  this.setDeltaMovement(this.getDeltaMovement().add(var13));
               }

               double var17 = 1.0 - Math.min(1.0, var4.length());
               if (var17 > 0.02) {
                  LivingEntityMixin var20 = this;
                  if ((Object)this instanceof Player) {
                     Player var19 = (Player)(Object)var20;
                     if (!var19.getAbilities().flying
                        && this.jumping != var19.isShiftKeyDown()
                        && SeamInteraction.regionFace(var3, this.getX(), this.getZ()) == SeamLayout.SPACE) {
                        Vec3 var21 = this.getBoundingBox().getCenter();
                        Vec3 var12 = var4.lengthSqr() > 1.0E-6 ? var4.reverse() : var3.cubeOffset(SeamLayout.SPACE, var21.x, var21.y, var21.z);
                        if (var12.lengthSqr() > 1.0E-6) {
                           this.setDeltaMovement(this.getDeltaMovement().add(var12.normalize().scale(var17 * (this.jumping ? 0.04 : -0.04))));
                        }
                     }
                  }
               }
            } else {
               int var5;
               var5 = SeamInteraction.regionFace(var3, this.getX(), this.getZ());
               label74:
               if (!this.onGround() && !((LivingEntity)(Object)this).hasEffect(MobEffects.LEVITATION) && !GravityLock.locked(this)) {
                  LivingEntityMixin var7 = this;
                  if ((Object)this instanceof Player) {
                     Player var6 = (Player)(Object)var7;
                     if (var6.getAbilities().flying) {
                        break label74;
                     }
                  }

                  if (this.cubism$fallStartFace >= 0) {
                     if (var5 == this.cubism$fallStartFace) {
                        return;
                     }

                     Vec3 var8 = this.getBoundingBox().getCenter();
                     Vec3 var9 = var3.gravity.airGravity(var8.x, var8.y, var8.z);
                     if (var9 != null && this.level().noCollision(this, this.getBoundingBox().expandTowards(var9.scale(3.0)))) {
                        double var10 = this.getGravity();
                        this.setDeltaMovement(this.getDeltaMovement().add(var10 * var9.x * 0.91, var10 * (var9.y + 1.0) * 0.98, var10 * var9.z * 0.91));
                        return;
                     }

                     return;
                  }
               }

               this.cubism$fallStartFace = var5;
            }
         }
      }
   }
}
