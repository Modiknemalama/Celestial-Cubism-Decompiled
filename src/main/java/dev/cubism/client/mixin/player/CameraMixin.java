package dev.cubism.client.mixin.player;

import dev.cubism.client.CubeFlight;
import dev.cubism.client.SeamClient;
import dev.cubism.client.compat.BarrelRoll;
import dev.cubism.cube.SeamLayout;
import dev.cubism.debug.LoadTrace;
import dev.cubism.seam.SeamCrossing;
import dev.cubism.seam.SeamInteraction;
import java.util.Locale;
import net.minecraft.client.Camera;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.SectionPos;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import org.joml.AxisAngle4f;
import org.joml.Quaternionf;
import org.joml.Vector3f;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.At.Shift;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(Camera.class)
public abstract class CameraMixin {
   @Unique
   private static final float SMOOTH_TICKS = 8.0F;
   @Unique
   private static final float ROLL_SMOOTH_TICKS = 20.0F;
   @Unique
   private float cubism$smoothTicks = 8.0F;
   @Unique
   private static final double SEAM_TURN_MAX_JUMP = 8.0;
   @Shadow
   @Final
   private static Vector3f FORWARDS;
   @Shadow
   @Final
   private static Vector3f UP;
   @Shadow
   @Final
   private static Vector3f LEFT;
   @Shadow
   private Entity entity;
   @Shadow
   private float eyeHeight;
   @Shadow
   private float eyeHeightOld;
   @Shadow
   @Final
   private Quaternionf rotation;
   @Shadow
   @Final
   private Vector3f forwards;
   @Shadow
   @Final
   private Vector3f up;
   @Shadow
   @Final
   private Vector3f left;
   @Unique
   private Entity cubism$lastEntity;
   @Unique
   private final Quaternionf cubism$correction = new Quaternionf();
   @Unique
   private float cubism$flipTime;
   @Unique
   private final Quaternionf cubism$frameRotation = new Quaternionf();
   @Unique
   private final Quaternionf cubism$eyeFrame = new Quaternionf();
   @Unique
   private final Quaternionf cubism$eyeCorrection = new Quaternionf();
   @Unique
   private int cubism$lastFace = -1;
   @Unique
   private Vec3 cubism$lastPosition = Vec3.ZERO;
   @Unique
   private Quaternionf cubism$view = new Quaternionf();
   @Unique
   private Quaternionf cubism$lastView = new Quaternionf();
   @Unique
   private Quaternionf cubism$viewBefore = new Quaternionf();
   @Unique
   private final Quaternionf cubism$rotationBefore = new Quaternionf();
   @Unique
   private float cubism$timeBefore;
   @Unique
   private float cubism$lastTime;
   @Unique
   private double cubism$eyeReach = Double.MAX_VALUE;
   @Unique
   private float cubism$eyeReachTime;
   @Unique
   private boolean cubism$eyeFull = true;
   @Unique
   private static final double EYE_EASE_OUT = 0.15;

   @Shadow
   protected abstract void setPosition(double var1, double var3, double var5);

   @Inject(method = "setup", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/Camera;setRotation(FFF)V", ordinal = 0))
   private void cubism$updateFrameRotation(BlockGetter var1, Entity var2, boolean var3, boolean var4, float var5, CallbackInfo var6) {
      float var7 = this.entity.tickCount + var5;
      this.cubism$viewBefore = this.cubism$lastView;
      this.cubism$lastView = this.cubism$view;
      this.cubism$view = CubeFlight.viewFrame(this.entity, var5);
      Quaternionf var8 = this.cubism$airTurn(var5);
      if (this.entity != this.cubism$lastEntity) {
         this.cubism$lastEntity = this.entity;
         this.cubism$correction.identity();
         this.cubism$eyeCorrection.identity();
         this.cubism$lastFace = -1;
         this.cubism$lastView = this.cubism$view;
         this.cubism$viewBefore = this.cubism$view;
      }

      this.cubism$turnAcrossSeam(var5, var7, var8);
      this.cubism$rotationBefore.set(this.rotation);
      this.cubism$timeBefore = this.cubism$lastTime;
      this.cubism$lastTime = var7;
      this.cubism$frameRotation.set(this.cubism$smoothedCorrection(var7).mul(var8));
      this.cubism$eyeFrame.set(this.cubism$smoothedCorrection(var7));
      SeamClient.lightFrame.set(this.cubism$smoothedCorrection(var7).mul(this.cubism$view).mul(cubism$lightTwist(this.entity, this.cubism$view, var5)));
   }

   @Unique
   private static Quaternionf cubism$view(float var0, float var1) {
      return new Quaternionf().rotationYXZ((float) Math.PI - var0 * (float) (Math.PI / 180.0), -var1 * (float) (Math.PI / 180.0), 0.0F);
   }

   @Unique
   private Quaternionf cubism$airTurn(float var1) {
      Quaternionf var2 = this.cubism$view;
      Quaternionf var3 = this.entity instanceof LocalPlayer ? CubeFlight.viewFrame(this.entity, 1.0F) : var2;
      Entity var6 = this.entity;
      float var10000;
      if (this.entity instanceof LocalPlayer) {
         LocalPlayer var5 = (LocalPlayer)var6;
         var10000 = CubeFlight.glideRoll(var1) + CubeFlight.steadfastWobble(var5, var1);
      } else {
         var10000 = 0.0F;
      }

      float var4 = var10000;
      float var7 = this.entity.getViewYRot(var1);
      float var8 = this.entity.getViewXRot(var1);
      if (!CubeFlight.carriesGravityView(this.entity)
         && Math.abs(var2.x) < 1.0E-6F
         && Math.abs(var2.y) < 1.0E-6F
         && Math.abs(var2.z) < 1.0E-6F
         && Math.abs(var3.x) < 1.0E-6F
         && Math.abs(var3.y) < 1.0E-6F
         && Math.abs(var3.z) < 1.0E-6F) {
         return new Quaternionf().rotationAxis(var4, CubeFlight.look(var7, var8));
      }

      Entity var10 = this.entity;
      if (this.entity instanceof LocalPlayer) {
         LocalPlayer var9 = (LocalPlayer)var10;
         Vector3f var17 = CubeFlight.look(var7, var8);
         Vector3f var12 = this.cubism$lookInFrame(var9, var1);
         Quaternionf var13 = new Quaternionf().rotationTo(var17, var12);
         Vector3f var14 = var13.transform(CubeFlight.vanillaScreenUp(var7, var8));
         Vector3f var15 = CubeFlight.screenUp(var9, var1);
         var15.fma(-var15.dot(var12), var12);
         if (var15.lengthSquared() < 1.0E-8F) {
            return var13;
         }

         float var16 = (float)Math.atan2(new Vector3f(var14).cross(var15).dot(var12), var14.dot(var15.normalize()));
         return new Quaternionf().rotationAxis(var16 + var4, var12).mul(var13);
      } else {
         float[] var11 = CubeFlight.anglesIn(var2, var7, var8);
         return new Quaternionf(var2).mul(cubism$view(var11[0], var11[1])).mul(cubism$view(var7, var8).conjugate());
      }
   }

   @Unique
   private Vector3f cubism$lookInFrame(LocalPlayer var1, float var2) {
      Vector3f var3 = CubeFlight.viewFrame(var1, 0.0F).conjugate().transform(CubeFlight.look(var1.yRotO, var1.xRotO));
      Vector3f var4 = CubeFlight.viewFrame(var1, 1.0F).conjugate().transform(CubeFlight.look(var1.getYRot(), var1.getXRot()));
      Quaternionf var5 = new Quaternionf().slerp(new Quaternionf().rotationTo(var3, var4), var2);
      return this.cubism$view.transform(var5.transform(var3)).normalize();
   }

   @Unique
   private static Quaternionf cubism$lightTwist(Entity var0, Quaternionf var1, float var2) {
      SeamLayout var3 = SeamLayout.of(var0);
      Vec3 var4 = var0.getPosition(var2);
      int var5 = var3 == null ? -1 : SeamInteraction.regionFace(var3, var4.x, var4.z);
      return SeamClient.lightTwist(var3, var5, var1.transform(new Vector3f(0.0F, 1.0F, 0.0F)));
   }

   @Unique
   private void cubism$turnAcrossSeam(float var1, float var2, Quaternionf var3) {
      SeamLayout var4 = SeamLayout.of(this.entity);
      Vec3 var5 = this.entity.getPosition(var1);
      int var6 = var4 == null ? -1 : SeamInteraction.regionFace(var4, var5.x, var5.z);
      if (var6 >= 0 && this.cubism$lastFace >= 0 && var6 != this.cubism$lastFace) {
         Entity var8 = this.entity;
         if (this.entity instanceof LocalPlayer) {
            LocalPlayer var7 = (LocalPlayer)var8;
            Level var10;
            if ((var10 = var7.level()) instanceof ClientLevel) {
               ClientLevel var9 = (ClientLevel)var10;
               var9.getChunkSource().updateViewCenter(SectionPos.blockToSectionCoord(var7.getX()), SectionPos.blockToSectionCoord(var7.getZ()));
            }
         }
      }

      if (var6 >= 0 && this.cubism$lastFace >= 0 && var6 != this.cubism$lastFace) {
         LoadTrace.event(String.format("client: face %d -> %d at %.1f %.1f %.1f", this.cubism$lastFace, var6, var5.x, var5.y, var5.z));
         int[] var11 = var4.motion(this.cubism$lastFace, var6);
         Vec3 var12 = this.cubism$lastPosition;
         Vec3 var13 = new Vec3(
            var11[0] * var12.x + var11[1] * var12.y + var11[2] * var12.z + var11[9],
            var11[3] * var12.x + var11[4] * var12.y + var11[5] * var12.z + var11[10],
            var11[6] * var12.x + var11[7] * var12.y + var11[8] * var12.z + var11[11]
         );
         if (CubeFlight.carriesGravityView(this.entity)) {
            this.cubism$correction.identity();
            this.cubism$eyeCorrection.identity();
         } else if (var13.distanceToSqr(var5) < 64.0) {
            Quaternionf var14 = SeamInteraction.motionRotation(var11);
            boolean var15 = var6 == SeamLayout.SPACE || this.cubism$lastFace == SeamLayout.SPACE;
            Quaternionf var16 = new Quaternionf(var14).mul(var15 ? this.rotation : this.cubism$continued(this.rotation, this.cubism$rotationBefore, var2));
            float var17 = this.entity.getViewYRot(var1);
            float var18 = this.entity.getViewXRot(var1);
            boolean var19 = Minecraft.getInstance().options.getCameraType().isMirrored();
            float var20 = BarrelRoll.rolling(this.entity) ? BarrelRoll.roll(this.entity) : 0.0F;
            Quaternionf var21 = new Quaternionf(var3)
               .mul(var19 ? CubeFlight.rolledView(var17 + 180.0F, -var18, var20) : CubeFlight.rolledView(var17, var18, var20));
            this.cubism$correction.set(var16.mul(var21.conjugate()));
            CubeFlight.traceLine(String.format(Locale.ROOT, "  seam correction=%.2f deg", Math.toDegrees(this.cubism$correction.angle())));
            Quaternionf var22 = var15 ? this.cubism$lastView : this.cubism$continued(this.cubism$lastView, this.cubism$viewBefore, var2);
            Vector3f var23 = var14.mul(this.cubism$smoothed(this.cubism$eyeCorrection, var2)).mul(var22).transform(new Vector3f(UP));
            Vector3f var24 = this.cubism$view.transform(new Vector3f(UP));
            this.cubism$eyeCorrection.rotationTo(var24, var23);
            this.cubism$flipTime = var2;
            this.cubism$smoothTicks = var20 != 0.0F ? 20.0F : 8.0F;
            if (var15) {
               this.cubism$smoothTicks = Math.max(this.cubism$smoothTicks, this.cubism$spaceEase());
            }
         }
      }

      this.cubism$lastFace = var6;
      this.cubism$lastPosition = var5;
   }

   @Unique
   private float cubism$spaceEase() {
      float var1 = 2.0F * (float)Math.acos(Math.min(Math.abs(this.cubism$correction.w), 1.0F));
      float var2 = 2.0F * (float)Math.acos(Math.min(Math.abs(this.cubism$eyeCorrection.w), 1.0F));
      return CubeFlight.spaceTurnTicks(Math.max(var1, var2));
   }

   @Unique
   private Quaternionf cubism$continued(Quaternionf var1, Quaternionf var2, float var3) {
      Quaternionf var4 = new Quaternionf(var1);
      float var5 = this.cubism$lastTime - this.cubism$timeBefore;
      float var6 = var3 - this.cubism$lastTime;
      if (!(var5 <= 1.0E-4F) && !(var5 > 1.0F) && !(var6 <= 0.0F)) {
         Quaternionf var7 = new Quaternionf(var1).mul(new Quaternionf(var2).conjugate()).normalize();
         if (Math.abs(var7.w) >= 0.999999F) {
            return var4;
         }

         AxisAngle4f var8 = new AxisAngle4f(var7);
         float var9 = var8.angle > (float) Math.PI ? var8.angle - (float) (Math.PI * 2) : var8.angle;
         return new Quaternionf().rotationAxis(var9 * Math.min(var6 / var5, 3.0F), var8.x, var8.y, var8.z).mul(var4);
      } else {
         return var4;
      }
   }

   @Unique
   private Quaternionf cubism$smoothedCorrection(float var1) {
      return this.cubism$smoothed(this.cubism$correction, var1);
   }

   @Unique
   private Quaternionf cubism$smoothed(Quaternionf var1, float var2) {
      float var3 = Mth.clamp((var2 - this.cubism$flipTime) / this.cubism$smoothTicks, 0.0F, 1.0F);
      float var4 = var3 * var3 * (3.0F - 2.0F * var3);
      return new Quaternionf(var1).slerp(new Quaternionf(), var4);
   }

   @Unique
   private boolean cubism$isTurned() {
      Quaternionf var1 = this.cubism$frameRotation;
      return Math.abs(var1.x) > 1.0E-6F || Math.abs(var1.y) > 1.0E-6F || Math.abs(var1.z) > 1.0E-6F;
   }

   @Inject(method = "setRotation(FFF)V", at = @At("TAIL"))
   private void cubism$applyFrameRotation(float var1, float var2, float var3, CallbackInfo var4) {
      if (this.cubism$isTurned()) {
         this.rotation.premul(this.cubism$frameRotation);
         FORWARDS.rotate(this.rotation, this.forwards);
         UP.rotate(this.rotation, this.up);
         LEFT.rotate(this.rotation, this.left);
      }
   }

   @Inject(method = "setup", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/Camera;setPosition(DDD)V", shift = Shift.AFTER))
   private void cubism$placeEyeInFrame(BlockGetter var1, Entity var2, boolean var3, boolean var4, float var5, CallbackInfo var6) {
      this.cubism$placeEye(var5, this.entity.getPosition(var5));
   }

   @Unique
   private void cubism$placeEye(float var1, Vec3 var2) {
      Quaternionf var3 = this.cubism$smoothed(this.cubism$eyeCorrection, this.entity.tickCount + var1).mul(this.cubism$view);
      if (!(Math.abs(var3.x) > 1.0E-6F) && !(Math.abs(var3.y) > 1.0E-6F) && !(Math.abs(var3.z) > 1.0E-6F)) {
         Quaternionf var18 = this.cubism$eyeFrame;
         if (!(Math.abs(var18.x) < 1.0E-6F) || !(Math.abs(var18.y) < 1.0E-6F) || !(Math.abs(var18.z) < 1.0E-6F)) {
            Vector3f var19 = new Vector3f(0.0F, Mth.lerp(var1, this.eyeHeightOld, this.eyeHeight), 0.0F);
            var18.transform(var19);
            this.setPosition(var2.x + var19.x, var2.y + var19.y, var2.z + var19.z);
         }
      } else {
         float var4 = this.entity.getBbHeight() / 2.0F;
         float var5 = Mth.lerp(var1, this.eyeHeightOld, this.eyeHeight);
         Vector3f var6 = var3.transform(new Vector3f(0.0F, var5 - var4, 0.0F));
         Vec3 var7 = var2;
         Vec3 var8 = var7.add(0.0, var5, 0.0);
         Vec3 var9 = var7.add(var6.x, var4 + var6.y, var6.z);
         float var10 = this.entity.tickCount + var1;
         Vec3 var11 = var9;
         double var12 = var11.distanceTo(var8);
         if (this.entity.isSpectator()) {
            this.cubism$eyeReach = Double.MAX_VALUE;
         } else {
            var11 = SeamCrossing.clearEye(this.entity, var8, var9);
            var12 = var11.distanceTo(var8);
            double var14 = this.cubism$eyeReach + 0.15 * Math.max(0.0F, var10 - this.cubism$eyeReachTime);
            if (this.cubism$flipTime > this.cubism$eyeReachTime && this.cubism$eyeFull) {
               var14 = Double.MAX_VALUE;
            }

            this.cubism$eyeReachTime = var10;
            double var16 = var12;
            if (var14 < var12) {
               var11 = var8.add(var11.subtract(var8).scale(var14 / var12));
               var12 = var14;
            }

            this.cubism$eyeReach = var12;
            this.cubism$eyeFull = var12 >= var16 - 1.0E-4 && var11.distanceToSqr(var9) < 1.0E-8;
         }

         this.setPosition(var11.x, var11.y, var11.z);
         Vec3 var20 = var7.add(var6.x, var4 + var6.y, var6.z);
         CubeFlight.traceLine(
            String.format(
               Locale.ROOT,
               "  frame=%.3f wanted=%.3f %.3f %.3f shown=%.3f %.3f %.3f reach=%.3f of %.3f fwd=%.3f %.3f %.3f up=%.3f %.3f %.3f",
               var10,
               var20.x,
               var20.y,
               var20.z,
               var11.x,
               var11.y,
               var11.z,
               var12,
               var20.distanceTo(var8),
               this.forwards.x,
               this.forwards.y,
               this.forwards.z,
               this.up.x,
               this.up.y,
               this.up.z
            )
         );
      }
   }
}
