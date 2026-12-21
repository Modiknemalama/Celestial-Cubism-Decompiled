package dev.cubism.client.mixin.render;

import com.llamalad7.mixinextras.expression.Expression;
import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import dev.cubism.client.SeamClient;
import dev.cubism.client.render.EndCloak;
import dev.cubism.client.render.SeamTerrainRenderer;
import dev.cubism.cube.SeamLayout;
import dev.cubism.seam.SeamInteraction;
import net.minecraft.client.Camera;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.core.BlockPos;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.joml.Matrix4f;
import org.jspecify.annotations.Nullable;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.Slice;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(LevelRenderer.class)
public abstract class SeamTerrainMixin {
   @Shadow
   private ClientLevel level;

   @Inject(
      method = "renderLevel",
      at = @At(
         value = "INVOKE",
         target = "Lnet/minecraft/client/renderer/LevelRenderer;renderSectionLayer(Lnet/minecraft/client/renderer/RenderType;DDDLorg/joml/Matrix4f;Lorg/joml/Matrix4f;)V",
         ordinal = 0
      )
   )
   private void cubism$prepareTerrain(
      DeltaTracker var1, boolean var2, Camera var3, GameRenderer var4, LightTexture var5, Matrix4f var6, Matrix4f var7, CallbackInfo var8
   ) {
      SeamTerrainRenderer.prepare((LevelRenderer)(Object)this, this.level, var3.getPosition());
   }

   @Inject(method = "renderSectionLayer", at = @At("HEAD"), cancellable = true)
   private void cubism$hideEndTerrain(RenderType var1, double var2, double var4, double var6, Matrix4f var8, Matrix4f var9, CallbackInfo var10) {
      if (EndCloak.useSkyMesh(new Vec3(var2, var4, var6))) {
         var10.cancel();
      }
   }

   @Inject(method = "renderSectionLayer", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/renderer/ShaderInstance;clear()V"))
   private void cubism$drawTerrain(RenderType var1, double var2, double var4, double var6, Matrix4f var8, Matrix4f var9, CallbackInfo var10) {
      SeamTerrainRenderer.draw(var1, new Vec3(var2, var4, var6), var8);
   }

   @ModifyExpressionValue(
      method = "renderLevel",
      at = @At(value = "INVOKE", target = "Lnet/minecraft/world/phys/BlockHitResult;getBlockPos()Lnet/minecraft/core/BlockPos;")
   )
   private BlockPos cubism$outlineOwner(BlockPos var1) {
      SeamLayout var2 = SeamClient.layout;
      if (var2 == null) {
         return var1;
      }

      int[] var3 = new int[3];
      return var2.spaceOwnerStorage(var1.getX(), var1.getY(), var1.getZ(), var3) ? new BlockPos(var3[0], var3[1], var3[2]) : SeamInteraction.owner(var2, var1);
   }

   @WrapOperation(
      method = "renderHitOutline",
      at = @At(
         value = "INVOKE",
         target = "Lnet/minecraft/client/renderer/LevelRenderer;renderShape(Lcom/mojang/blaze3d/vertex/PoseStack;Lcom/mojang/blaze3d/vertex/VertexConsumer;Lnet/minecraft/world/phys/shapes/VoxelShape;DDDFFFF)V"
      )
   )
   private void cubism$foldOutline(
      PoseStack var1,
      VertexConsumer var2,
      VoxelShape var3,
      double var4,
      double var6,
      double var8,
      float var10,
      float var11,
      float var12,
      float var13,
      Operation<Void> var14,
      @Local(argsOnly = true) BlockPos var15
   ) {
      Vec3 var16 = new Vec3(var15.getX() - var4, var15.getY() - var6, var15.getZ() - var8);
      int[] var17 = cubism$blockMotion(var15, var16);
      if (var17 == null) {
         var14.call(new Object[]{var1, var2, var3, var4, var6, var8, var10, var11, var12, var13});
      } else {
         var1.pushPose();

         try {
            cubism$applyBlockMotion(var1, var17, var15, var16);
            var14.call(new Object[]{var1, var2, var3, 0.0, 0.0, 0.0, var10, var11, var12, var13});
         } finally {
            var1.popPose();
         }
      }
   }

   @ModifyExpressionValue(
      method = "renderLevel",
      at = @At("MIXINEXTRAS:EXPRESSION"),
      slice = @Slice(
         from = @At(value = "INVOKE", target = "Lnet/minecraft/core/BlockPos;of(J)Lnet/minecraft/core/BlockPos;"),
         to = @At(value = "INVOKE", target = "Lit/unimi/dsi/fastutil/longs/Long2ObjectMap$Entry;getValue()Ljava/lang/Object;")
      )
   )
   @Expression("? * ? + ? * ? + ? * ?")
   private double cubism$crackDistance(double var1, @Local BlockPos var3, @Local(argsOnly = true) Camera var4) {
      Vec3 var5 = var4.getPosition();
      int[] var6 = cubism$blockMotion(var3, var5);
      return var6 == null ? var1 : SeamInteraction.move(var6, Vec3.atLowerCornerOf(var3)).distanceToSqr(var5);
   }

   @WrapOperation(
      method = "renderLevel",
      at = @At(value = "INVOKE", target = "Lcom/mojang/blaze3d/vertex/PoseStack;translate(DDD)V", ordinal = 0),
      slice = @Slice(from = @At(value = "INVOKE", target = "Lnet/minecraft/core/BlockPos;of(J)Lnet/minecraft/core/BlockPos;"))
   )
   private void cubism$foldCrack(
      PoseStack var1, double var2, double var4, double var6, Operation<Void> var8, @Local BlockPos var9, @Local(argsOnly = true) Camera var10
   ) {
      Vec3 var11 = var10.getPosition();
      int[] var12 = cubism$blockMotion(var9, var11);
      if (var12 == null) {
         var8.call(new Object[]{var1, var2, var4, var6});
      } else {
         cubism$applyBlockMotion(var1, var12, var9, var11);
      }
   }

   @Unique
   private static int @Nullable [] cubism$blockMotion(BlockPos var0, Vec3 var1) {
      SeamLayout var2 = SeamClient.layout;
      if (var2 == null) {
         return null;
      }

      int var3 = SeamInteraction.regionFace(var2, var1.x, var1.z);
      int var4 = SeamInteraction.regionFace(var2, var0.getX(), var0.getZ());
      return var3 >= 0 && var4 >= 0 && var3 != var4 ? var2.motion(var4, var3) : null;
   }

   @Unique
   private static void cubism$applyBlockMotion(PoseStack var0, int[] var1, BlockPos var2, Vec3 var3) {
      Vec3 var4 = SeamInteraction.move(var1, Vec3.atLowerCornerOf(var2)).subtract(var3);
      var0.translate(var4.x, var4.y, var4.z);
      var0.mulPose(SeamInteraction.motionRotation(var1));
   }

   @Inject(method = "setSectionDirty(IIIZ)V", at = @At("TAIL"))
   private void cubism$dirtyTerrain(int var1, int var2, int var3, boolean var4, CallbackInfo var5) {
      SeamTerrainRenderer.dirty(var1, var2, var3, var4);
      SeamTerrainRenderer.markAcrossSeamDirty((LevelRenderer)(Object)this, var1, var2, var3);
   }

   @Inject(method = "allChanged", at = @At("HEAD"))
   private void cubism$reloadTerrain(CallbackInfo var1) {
      SeamTerrainRenderer.reset();
   }

   @Inject(method = "setLevel", at = @At("HEAD"))
   private void cubism$unloadTerrain(ClientLevel var1, CallbackInfo var2) {
      if (this.level != var1) {
         SeamTerrainRenderer.clear();
      }
   }
}
