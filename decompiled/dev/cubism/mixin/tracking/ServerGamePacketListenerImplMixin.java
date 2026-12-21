package dev.cubism.mixin.tracking;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;
import dev.cubism.cube.SeamLayout;
import dev.cubism.gravity.GravityEntityAccess;
import dev.cubism.seam.ItemAim;
import dev.cubism.seam.SeamCrossing;
import dev.cubism.seam.SeamInteraction;
import net.minecraft.network.protocol.game.ServerboundMovePlayerPacket;
import net.minecraft.network.protocol.game.ServerboundMoveVehiclePacket;
import net.minecraft.network.protocol.game.ServerboundUseItemPacket;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.level.ServerPlayerGameMode;
import net.minecraft.server.network.ServerGamePacketListenerImpl;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(ServerGamePacketListenerImpl.class)
public abstract class ServerGamePacketListenerImplMixin {
   @Unique
   private static final double MAX_CROSSING_MOVE = 32.0;
   @Shadow
   public ServerPlayer player;
   @Shadow
   private double lastGoodX;
   @Shadow
   private double lastGoodY;
   @Shadow
   private double lastGoodZ;
   @Shadow
   private double firstGoodX;
   @Shadow
   private double firstGoodY;
   @Shadow
   private double firstGoodZ;
   @Shadow
   private double vehicleFirstGoodX;
   @Shadow
   private double vehicleFirstGoodY;
   @Shadow
   private double vehicleFirstGoodZ;
   @Shadow
   private double vehicleLastGoodX;
   @Shadow
   private double vehicleLastGoodY;
   @Shadow
   private double vehicleLastGoodZ;

   @WrapOperation(
      method = "handleUseItem",
      at = @At(
         value = "INVOKE",
         target = "Lnet/minecraft/server/level/ServerPlayerGameMode;useItem(Lnet/minecraft/server/level/ServerPlayer;Lnet/minecraft/world/level/Level;Lnet/minecraft/world/item/ItemStack;Lnet/minecraft/world/InteractionHand;)Lnet/minecraft/world/InteractionResult;"
      )
   )
   private InteractionResult cubism$useFromCameraEye(
      ServerPlayerGameMode var1,
      ServerPlayer var2,
      Level var3,
      ItemStack var4,
      InteractionHand var5,
      Operation<InteractionResult> var6,
      @Local(argsOnly = true) ServerboundUseItemPacket var7
   ) {
      return ItemAim.use(var2, var7.getSequence(), () -> (InteractionResult)var6.call(new Object[]{var1, var2, var3, var4, var5}));
   }

   @Inject(method = "handleMovePlayer", at = @At(value = "INVOKE", target = "Lnet/minecraft/server/level/ServerPlayer;isPassenger()Z"))
   private void cubism$followClientCrossing(
      ServerboundMovePlayerPacket var1, CallbackInfo var2, @Local(ordinal = 0) double var3, @Local(ordinal = 1) double var5, @Local(ordinal = 2) double var7
   ) {
      SeamLayout var9 = SeamLayout.of(this.player);
      if (var9 != null && !this.player.isPassenger() && !this.player.isSleeping()) {
         int var10 = SeamInteraction.regionFace(var9, this.player.getX(), this.player.getZ());
         int var11 = SeamInteraction.regionFace(var9, var3, var7);
         if (var10 >= 0 && var11 >= 0 && var10 != var11) {
            SeamCrossing.Turned var12 = SeamCrossing.turned(var9, this.player, var11);
            if (!(var12.position().distanceToSqr(var3, var5, var7) > 1024.0)) {
               if (var11 == SeamLayout.SPACE) {
                  ((GravityEntityAccess)this.player).cubism$setSpaceFace(var10);
               }

               Vec3 var13 = var12.position();
               this.player.absMoveTo(var13.x, var13.y, var13.z, var12.yRot(), var12.xRot());
               this.player.setDeltaMovement(var12.velocity());
               this.firstGoodX = this.lastGoodX = var13.x;
               this.firstGoodY = this.lastGoodY = var13.y;
               this.firstGoodZ = this.lastGoodZ = var13.z;
            }
         }
      }
   }

   @Inject(method = "handleMoveVehicle", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/entity/Entity;getX()D", ordinal = 0))
   private void cubism$followClientVehicleCrossing(ServerboundMoveVehiclePacket var1, CallbackInfo var2, @Local Entity var3) {
      SeamLayout var4 = SeamLayout.of(this.player);
      if (var4 != null) {
         Vec3 var5 = new Vec3(var1.getX(), var1.getY(), var1.getZ());
         int var6 = SeamInteraction.regionFace(var4, var3.getX(), var3.getZ());
         int var7 = SeamInteraction.regionFace(var4, var5.x, var5.z);
         if (var6 >= 0 && var7 >= 0 && var6 != var7) {
            SeamCrossing.Turned var8 = SeamCrossing.turned(var4, var3, var7);
            if (!(var8.position().distanceToSqr(var5) > 1024.0)) {
               if (var7 == SeamLayout.SPACE) {
                  ((GravityEntityAccess)var3).cubism$setSpaceFace(var6);
               }

               Vec3 var9 = var8.position();
               var3.absMoveTo(var9.x, var9.y, var9.z, var8.yRot(), var8.xRot());
               var3.setDeltaMovement(var8.velocity());
               this.vehicleFirstGoodX = this.vehicleLastGoodX = var9.x;
               this.vehicleFirstGoodY = this.vehicleLastGoodY = var9.y;
               this.vehicleFirstGoodZ = this.vehicleLastGoodZ = var9.z;
               var3.positionRider(this.player);
            }
         }
      }
   }

   @Inject(method = "noBlocksAround", at = @At("RETURN"), cancellable = true)
   private void cubism$blocksAcrossSeam(Entity var1, CallbackInfoReturnable<Boolean> var2) {
      if (var2.getReturnValueZ() && SeamLayout.of(var1) != null) {
         AABB var3 = var1.getBoundingBox().inflate(0.0625).expandTowards(0.0, -0.55, 0.0);
         var2.setReturnValue(var1.level().noBlockCollision(var1, var3));
      }
   }
}
