package dev.cubism.mixin.entity;

import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;
import dev.cubism.cube.SeamLayout;
import dev.cubism.end.EndPillarGrids;
import dev.cubism.end.EndPlanet;
import dev.cubism.end.PillarMotionAccess;
import dev.cubism.gravity.GravityEntityAccess;
import dev.cubism.gravity.GravityLock;
import dev.cubism.seam.SeamCrossing;
import dev.cubism.seam.SeamInteraction;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.MoverType;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.vehicle.Boat;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.BooleanOp;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.jspecify.annotations.Nullable;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(Entity.class)
public abstract class EntityMixin implements GravityEntityAccess, PillarMotionAccess {
   @Unique
   private static final double EDGE_GRAVITY_GROUND_GAP = 3.0;
   @Unique
   private static final double STEP_DOWN_MARGIN = 0.1;
   @Shadow
   private Level level;
   @Shadow
   private Vec3 position;
   @Shadow
   public boolean noPhysics;
   @Unique
   private boolean cubism$wasOnGround;
   @Unique
   private int cubism$pillarMoveTick = Integer.MIN_VALUE;
   @Unique
   private boolean cubism$resolvingPillarMotion;
   @Unique
   private int cubism$airStartFace = -1;
   @Unique
   private int cubism$spaceFace = -1;

   @Shadow
   public abstract AABB getBoundingBox();

   @Shadow
   public abstract Vec3 getDeltaMovement();

   @Shadow
   public abstract void setDeltaMovement(Vec3 var1);

   @Shadow
   public abstract boolean onGround();

   @Shadow
   public abstract float maxUpStep();

   @Shadow
   public abstract double getGravity();

   @Shadow
   public abstract void setPos(double var1, double var3, double var5);

   @Shadow
   private Vec3 collide(Vec3 var1) {
      return var1;
   }

   @Shadow
   public abstract boolean isInWater();

   @Shadow
   public abstract boolean isPassenger();

   @Shadow
   public abstract void setOnGround(boolean var1);

   @Override
   public boolean cubism$resolvingPillarMotion() {
      return this.cubism$resolvingPillarMotion;
   }

   @Override
   public int cubism$spaceFace() {
      return this.cubism$spaceFace;
   }

   @Override
   public void cubism$setSpaceFace(int var1) {
      this.cubism$spaceFace = var1;
   }

   @Inject(method = "applyGravity", at = @At("HEAD"), cancellable = true)
   private void cubism$edgeGravity(CallbackInfo var1) {
      SeamLayout var2 = SeamLayout.of((Entity)(Object)this);
      Vec3 var3 = var2 == null ? null : SeamCrossing.spacePull(var2, (Entity)(Object)this);
      if (var3 != null) {
         this.setDeltaMovement(this.getDeltaMovement().add(var3.scale(this.getGravity())));
         var1.cancel();
      } else {
         Vec3 var4 = this.cubism$edgePull();
         double var5 = this.getGravity();
         if (var4 != null && var5 != 0.0) {
            this.setDeltaMovement(this.getDeltaMovement().add(var4.scale(var5)));
            var1.cancel();
         }
      }
   }

   @Inject(method = "checkBelowWorld", at = @At("HEAD"), cancellable = true)
   private void cubism$lockedFallGoesOn(CallbackInfo var1) {
      SeamLayout var2 = SeamLayout.of((Entity)(Object)this);
      if (GravityLock.fallsOn((Entity)(Object)this) || var2 != null && var2.regionAt(Mth.floor(this.position.x), Mth.floor(this.position.z)) == SeamLayout.SPACE) {
         var1.cancel();
      }
   }

   @Override
   public @Nullable Vec3 cubism$edgePull() {
      SeamLayout var1 = SeamLayout.of((Entity)(Object)this);
      if (var1 == null) {
         return null;
      }

      int var2 = SeamInteraction.regionFace(var1, this.position.x, this.position.z);
      if (this.onGround() || this.cubism$airStartFace < 0 || GravityLock.locked((Entity)(Object)this)) {
         this.cubism$airStartFace = var2;
         return null;
      }

      if (var2 == this.cubism$airStartFace) {
         return null;
      }

      Vec3 var3 = this.getBoundingBox().getCenter();
      Vec3 var4 = var1.gravity.airGravity(var3.x, var3.y, var3.z);
      boolean var5 = var4 != null && !this.level.noCollision((Entity)(Object)this, this.getBoundingBox().expandTowards(var4.scale(3.0)));
      return var5 ? null : var4;
   }

   @Unique
   private boolean cubism$onCurve() {
      SeamLayout var1 = SeamLayout.of((Entity)(Object)this);
      return var1 != null && var1.inRoundedEdgeBand(Mth.floor(this.position.x), Mth.floor(this.position.z));
   }

   @ModifyReturnValue(method = "maxUpStep", at = @At("RETURN"))
   private float cubism$boatStepOnCurve(float var1) {
      return (Object)this instanceof Boat && this.cubism$onCurve() ? Math.max(var1, 1.0F) : var1;
   }

   @Inject(method = "move", at = @At("HEAD"))
   private void cubism$rememberGround(MoverType var1, Vec3 var2, CallbackInfo var3) {
      this.cubism$wasOnGround = this.onGround();
      Entity var4 = (Entity)(Object)this;
      if (var1 == MoverType.SELF && !this.noPhysics && !this.isPassenger() && this.cubism$pillarMoveTick != var4.tickCount) {
         this.cubism$pillarMoveTick = var4.tickCount;
         SeamLayout var5 = SeamLayout.of(var4);
         int var6 = var5 != null && var5.gridId().equals(EndPlanet.ID) ? SeamInteraction.regionFace(var5, this.position.x, this.position.z) : -1;
         if (var6 >= 0) {
            Vec3 var7 = EndPillarGrids.carry(var5, var6, this.getBoundingBox(), this.level.getGameTime());
            if (var7.lengthSqr() > 1.0E-12) {
               this.cubism$resolvingPillarMotion = true;

               try {
                  Vec3 var8 = this.collide(var7);
                  this.setPos(this.position.x + var8.x, this.position.y + var8.y, this.position.z + var8.z);
               } finally {
                  this.cubism$resolvingPillarMotion = false;
               }
            }
         }
      }
   }

   @Inject(method = "move", at = @At("TAIL"))
   private void cubism$stepDownOnCurve(MoverType var1, Vec3 var2, CallbackInfo var3) {
      if (var1 == MoverType.SELF && this.cubism$wasOnGround && !this.onGround() && !(var2.y > 0.0) && !this.noPhysics) {
         EntityMixin var5 = this;
         if ((Object)this instanceof LivingEntity) {
            LivingEntity var4 = (LivingEntity)(Object)var5;
            if (!var4.isFallFlying()
               && !var4.onClimbable()
               && !this.isInWater()
               && !this.isPassenger()
               && !(var4 instanceof Player var6 && var6.getAbilities().flying)
               && this.cubism$onCurve()) {
               float var7 = this.maxUpStep();
               double var8 = var7 + 0.1;
               Vec3 var10 = this.collide(new Vec3(0.0, -var8, 0.0));
               if (!(var7 <= 0.0F) && !(var10.y <= -var8 + 1.0E-7)) {
                  Vec3 var11 = var10;
                  this.setPos(this.position.x + var11.x, this.position.y + var11.y, this.position.z + var11.z);
                  this.setOnGround(true);
                  Vec3 var12 = this.getDeltaMovement();
                  this.setDeltaMovement(new Vec3(var12.x, 0.0, var12.z));
                  return;
               }

               return;
            }
         }
      }
   }

   @WrapOperation(
      method = "pick",
      at = @At(
         value = "INVOKE",
         target = "Lnet/minecraft/world/level/Level;clip(Lnet/minecraft/world/level/ClipContext;)Lnet/minecraft/world/phys/BlockHitResult;"
      )
   )
   private BlockHitResult cubism$pickAcrossSeams(Level var1, ClipContext var2, Operation<BlockHitResult> var3) {
      SeamLayout var4 = SeamLayout.of((Entity)(Object)this);
      return var4 == null ? (BlockHitResult)var3.call(new Object[]{var1, var2}) : SeamInteraction.clip(var1, var4, var2);
   }

   @ModifyReturnValue(method = "distanceToSqr(DDD)D", at = @At("RETURN"))
   private double cubism$pointDistanceAcrossSeams(
      double var1,
      @Local(argsOnly = true, ordinal = 0) double var3,
      @Local(argsOnly = true, ordinal = 1) double var5,
      @Local(argsOnly = true, ordinal = 2) double var7
   ) {
      Vec3 var9 = this.cubism$positionInRegionOf(var3, var7);
      return var9 == null ? var1 : var9.distanceToSqr(var3, var5, var7);
   }

   @ModifyReturnValue(method = "distanceToSqr(Lnet/minecraft/world/phys/Vec3;)D", at = @At("RETURN"))
   private double cubism$vectorDistanceAcrossSeams(double var1, @Local(argsOnly = true) Vec3 var3) {
      Vec3 var4 = this.cubism$positionInRegionOf(var3.x, var3.z);
      return var4 == null ? var1 : var4.distanceToSqr(var3);
   }

   @ModifyReturnValue(method = "distanceTo(Lnet/minecraft/world/entity/Entity;)F", at = @At("RETURN"))
   private float cubism$entityDistanceAcrossSeams(float var1, @Local(argsOnly = true) Entity var2) {
      Vec3 var3 = this.cubism$positionInRegionOf(var2.getX(), var2.getZ());
      return var3 == null ? var1 : (float)var3.distanceTo(var2.position());
   }

   @ModifyReturnValue(method = "closerThan(Lnet/minecraft/world/entity/Entity;D)Z", at = @At("RETURN"))
   private boolean cubism$closerAcrossSeams(boolean var1, @Local(argsOnly = true) Entity var2, @Local(argsOnly = true) double var3) {
      Vec3 var5 = this.cubism$positionInRegionOf(var2.getX(), var2.getZ());
      return var5 == null ? var1 : var5.closerThan(var2.position(), var3);
   }

   @ModifyReturnValue(
      method = "collectColliders(Lnet/minecraft/world/entity/Entity;Lnet/minecraft/world/level/Level;Ljava/util/List;Lnet/minecraft/world/phys/AABB;)Ljava/util/List;",
      at = @At("RETURN")
   )
   private static List<VoxelShape> cubism$stripWalls(
      List<VoxelShape> var0, @Local(argsOnly = true) @Nullable Entity var1, @Local(argsOnly = true) Level var2, @Local(argsOnly = true) AABB var3
   ) {
      SeamLayout var4 = var1 == null ? null : SeamLayout.of(var1);
      Vec3 var5 = var3.getCenter();
      int var6 = var4 == null ? -1 : SeamInteraction.regionFace(var4, var5.x, var5.z);
      if (var6 >= 0 && var4.gridId().equals(EndPlanet.ID) && !((PillarMotionAccess)var1).cubism$resolvingPillarMotion()) {
         var0 = EndPillarGrids.addCollisions(var4, var6, var3, var2.getGameTime(), var0);
      }

      if (var6 >= 0 && (var6 != SeamLayout.SPACE || !var4.isCompanion())) {
         double var7 = var6 == SeamLayout.SPACE ? var4.spaceHalf() : var4.spacing / 2.0;
         double var9 = var4.offsetX(var6) - var7;
         double var11 = var4.offsetX(var6) + var7;
         double var13 = Math.max(Math.max(var3.getXsize(), var3.getZsize()), 1.0) * 2.0;
         if (var3.minX - var9 > var13 && var11 - var3.maxX > var13 && var3.minZ + var7 > var13 && var7 - var3.maxZ > var13) {
            return var0;
         }

         ArrayList var15 = new ArrayList(var0);
         var15.add(
            Shapes.join(
               Shapes.INFINITY, Shapes.box(var9, Double.NEGATIVE_INFINITY, -var7 + 1.0, var11, Double.POSITIVE_INFINITY, var7 - 1.0), BooleanOp.ONLY_FIRST
            )
         );
         return var15;
      } else {
         return var0;
      }
   }

   @Unique
   private @Nullable Vec3 cubism$positionInRegionOf(double var1, double var3) {
      SeamLayout var5 = SeamLayout.of((Entity)(Object)this);
      int[] var6 = var5 == null ? null : SeamInteraction.regionMotion(var5, this.position.x, this.position.z, var1, var3);
      return var6 == null ? null : SeamInteraction.move(var6, this.position);
   }
}
