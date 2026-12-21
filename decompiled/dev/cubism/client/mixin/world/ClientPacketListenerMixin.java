package dev.cubism.client.mixin.world;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import dev.cubism.client.CrossingCarts;
import dev.cubism.client.CubeFlight;
import dev.cubism.client.SpaceHandoffReceiver;
import dev.cubism.client.debug.LoadTraceClient;
import dev.cubism.cube.SeamLayout;
import dev.cubism.debug.LoadTrace;
import dev.cubism.network.CubeNetworking;
import dev.cubism.seam.SeamCrossing;
import dev.cubism.seam.SeamInteraction;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.multiplayer.ClientPacketListener;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.BlockPos;
import net.minecraft.core.SectionPos;
import net.minecraft.network.protocol.game.ClientboundPlayerPositionPacket;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.vehicle.AbstractMinecart;
import net.minecraft.world.level.block.BaseRailBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import org.joml.Quaternionf;
import org.jspecify.annotations.Nullable;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(ClientPacketListener.class)
public abstract class ClientPacketListenerMixin implements SpaceHandoffReceiver {
   @Unique
   private static final double MAX_CROSSING_JUMP_SQR = 64.0;
   @Unique
   private CubeNetworking.@Nullable BodyTransferPayload cubism$bodyTransfer;
   @Unique
   private ClientPacketListenerMixin.@Nullable Arrival cubism$arrival;

   @Override
   public void cubism$receiveBodyTransfer(CubeNetworking.BodyTransferPayload var1) {
      this.cubism$bodyTransfer = var1;
   }

   @Inject(method = "handleMovePlayer", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/entity/player/Player;setPos(DDD)V"))
   private void cubism$captureBeforePosition(ClientboundPlayerPositionPacket var1, CallbackInfo var2) {
      LocalPlayer var3 = Minecraft.getInstance().player;
      if (var3 != null) {
         this.cubism$arrival = new ClientPacketListenerMixin.Arrival(
            SeamLayout.of(var3),
            var3.position(),
            var3.getDeltaMovement(),
            this.cubism$bodyTransfer == null ? null : CubeFlight.viewFrame(var3, 1.0F),
            var3.getYRot(),
            var3.getXRot()
         );
         if (LoadTrace.active()) {
            LoadTrace.event("client: player position packet " + var1.getX() + ", " + var1.getY() + ", " + var1.getZ());
         }
      }
   }

   @Inject(
      method = "handleMovePlayer",
      at = @At(value = "INVOKE", target = "Lnet/minecraft/network/Connection;send(Lnet/minecraft/network/protocol/Packet;)V", ordinal = 0)
   )
   private void cubism$finishPosition(ClientboundPlayerPositionPacket var1, CallbackInfo var2) {
      ClientPacketListenerMixin.Arrival var3 = this.cubism$arrival;
      CubeNetworking.BodyTransferPayload var4 = this.cubism$bodyTransfer;
      this.cubism$arrival = null;
      this.cubism$bodyTransfer = null;
      LocalPlayer var5 = Minecraft.getInstance().player;
      if (var5 != null && var3 != null) {
         SeamLayout var6 = var3.source();
         SeamLayout var7 = SeamLayout.of(var5);
         if (var7 != var6 && var7 != null) {
            if (var6 != null
               && var4 != null
               && var3.view() != null
               && var5.position().distanceToSqr(var4.destination()) < 1.0E-6
               && SeamInteraction.regionFace(var6, var3.position().x, var3.position().z) == SeamLayout.SPACE
               && SeamInteraction.regionFace(var7, var5.getX(), var5.getZ()) == SeamLayout.SPACE) {
               Vec3 var8 = var6.cubeOffset(SeamLayout.SPACE, var3.position().x, var3.position().y, var3.position().z);
               Vec3 var9 = var7.cubeOffset(SeamLayout.SPACE, var5.getX(), var5.getY(), var5.getZ());
               CubeFlight.carrySpaceHandoff(
                  var5, var6.pose(var4.tick()), var7.pose(var4.tick()), var8, var9, var3.velocity(), var3.view(), var3.yaw(), var3.pitch()
               );
            }

            ClientLevel var10 = (ClientLevel)var5.level();
            var10.getChunkSource().updateViewCenter(SectionPos.blockToSectionCoord(var5.getX()), SectionPos.blockToSectionCoord(var5.getZ()));
         }
      }
   }

   @Inject(method = "handleLogin", at = @At("TAIL"))
   private void cubism$traceLogin(CallbackInfo var1) {
      LoadTrace.event("client: login packet handled");
   }

   @Inject(method = "handleLevelChunkWithLight", at = @At("TAIL"))
   private void cubism$countChunk(CallbackInfo var1) {
      LoadTraceClient.CHUNK_PACKETS.incrementAndGet();
   }

   @WrapOperation(method = "handleTeleportEntity", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/entity/Entity;lerpTo(DDDFFI)V"))
   private void cubism$interpolateAcrossFace(Entity var1, double var2, double var4, double var6, float var8, float var9, int var10, Operation<Void> var11) {
      SeamLayout var12 = SeamLayout.of(var1);
      Vec3 var13 = var1.position();
      int[] var14 = var12 == null ? null : SeamInteraction.regionMotion(var12, var13.x, var13.z, var2, var6);
      if (var14 != null) {
         Vec3 var15 = SeamCrossing.turnedFeet(var14, var1, var13);
         if (var15.distanceToSqr(var2, var4, var6) <= 64.0) {
            LocalPlayer var16 = Minecraft.getInstance().player;
            if (var16 != null && var1.hasIndirectPassenger(var16)) {
               CubeFlight.carriedAcross(
                  var16, SeamInteraction.regionFace(var12, var13.x, var13.z), SeamInteraction.regionFace(var12, var2, var6), var13.y + var1.getBbHeight() / 2.0
               );
            }

            if (var1 instanceof AbstractMinecart var17) {
               BlockPos var18 = BlockPos.containing(var13);
               BlockState var19 = var17.level().getBlockState(var18.below());
               if (!BaseRailBlock.isRail(var19)) {
                  var19 = var17.level().getBlockState(var18);
               }

               Vec3 var20 = var19.is(BlockTags.RAILS) ? SeamInteraction.rotate(var14, SeamCrossing.railWay(SeamCrossing.railShape(var19))) : null;
               CrossingCarts.easing(var17, var20);
            }

            var1.absMoveTo(var15.x, var15.y, var15.z, var8, var9);
            var1.setOldPosAndRot();
         } else {
            var1.absMoveTo(var2, var4, var6, var8, var9);
            var1.setOldPosAndRot();
         }
      }

      var11.call(new Object[]{var1, var2, var4, var6, var8, var9, var10});
   }

   private record Arrival(@Nullable SeamLayout source, Vec3 position, Vec3 velocity, @Nullable Quaternionf view, float yaw, float pitch) {
   }
}
