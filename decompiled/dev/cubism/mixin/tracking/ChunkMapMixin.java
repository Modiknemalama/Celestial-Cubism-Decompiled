package dev.cubism.mixin.tracking;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;
import dev.cubism.cube.SeamLayout;
import dev.cubism.debug.LoadTrace;
import dev.cubism.seam.SeamInteraction;
import dev.cubism.seam.SeamTrackingView;
import it.unimi.dsi.fastutil.longs.LongOpenHashSet;
import net.minecraft.core.SectionPos;
import net.minecraft.network.protocol.game.ClientboundSetChunkCacheCenterPacket;
import net.minecraft.server.level.ChunkMap;
import net.minecraft.server.level.ChunkTrackingView;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.level.ChunkTrackingView.Positioned;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(ChunkMap.class)
public abstract class ChunkMapMixin {
   private static final int SEAM_HOLD_CHUNKS = 4;
   private static final int SEAM_NEAR_CHUNKS = 8;
   @Shadow
   @Final
   ServerLevel level;

   @Shadow
   protected abstract int getPlayerViewDistance(ServerPlayer var1);

   @Shadow
   protected abstract void applyChunkTrackingView(ServerPlayer var1, ChunkTrackingView var2);

   @Shadow
   protected abstract void markChunkPendingToSend(ServerPlayer var1, ChunkPos var2);

   @Shadow
   private static void dropChunk(ServerPlayer var0, ChunkPos var1) {
      throw new AssertionError();
   }

   @Inject(method = "scheduleChunkLoad", at = @At("HEAD"))
   private void cubism$countLoad(CallbackInfoReturnable<?> var1) {
      LoadTrace.LOADS.incrementAndGet();
   }

   @Inject(
      method = "save(Lnet/minecraft/world/level/chunk/ChunkAccess;)Z",
      at = @At(
         value = "INVOKE",
         target = "Lnet/minecraft/world/level/chunk/storage/ChunkSerializer;write(Lnet/minecraft/server/level/ServerLevel;Lnet/minecraft/world/level/chunk/ChunkAccess;)Lnet/minecraft/nbt/CompoundTag;"
      )
   )
   private void cubism$countSave(CallbackInfoReturnable<Boolean> var1) {
      LoadTrace.SAVES.incrementAndGet();
   }

   @Inject(method = "updateChunkTracking", at = @At("HEAD"), cancellable = true)
   private void cubism$seamTracking(ServerPlayer var1, CallbackInfo var2) {
      SeamLayout var3 = SeamLayout.of(var1);
      if (var3 != null) {
         var2.cancel();
         int var4 = this.getPlayerViewDistance(var1);
         int var5 = var4 + 1;
         LongOpenHashSet var6 = new LongOpenHashSet();
         var3.collectNeighborChunks(var1.getBlockX(), var1.getBlockY(), var1.getBlockZ(), var5, var6);
         ChunkTrackingView var8;
         if ((var8 = var1.getChunkTrackingView()) instanceof SeamTrackingView) {
            SeamTrackingView var7 = (SeamTrackingView)var8;
            LongOpenHashSet var9 = new LongOpenHashSet();
            var3.collectNeighborChunks(var1.getBlockX(), var1.getBlockY(), var1.getBlockZ(), var5 + 4, var9);
            var7.forEach(var2x -> {
               if (var9.contains(var2x.toLong())) {
                  var6.add(var2x.toLong());
               }
            });
         }

         LongOpenHashSet var17 = new LongOpenHashSet();
         var3.collectNeighborChunks(var1.getBlockX(), var1.getBlockY(), var1.getBlockZ(), Math.min(var4, 8), var17);
         LongOpenHashSet var10 = new LongOpenHashSet();
         int var11 = Math.min(var4, this.level.getServer().getPlayerList().getSimulationDistance());
         var3.collectNeighborChunks(var1.getBlockX(), var1.getBlockY(), var1.getBlockZ(), var11, var10);
         int var12 = var3.regionAt(var1.getBlockX(), var1.getBlockZ());
         int var13 = var3.offsetX(var12 < 0 ? var3.faceIndexAt(var1.getBlockX()) : var12);
         int var14 = var12 == SeamLayout.SPACE ? var3.spaceHalf() : var3.spacing / 2;
         int var15 = var12 == SeamLayout.SPACE ? var3.offsetZ(var12) : 0;
         SeamTrackingView var16 = new SeamTrackingView(
            new Positioned(var1.chunkPosition(), var4),
            SectionPos.blockToSectionCoord(var13 - var14),
            SectionPos.blockToSectionCoord(var13 + var14),
            SectionPos.blockToSectionCoord(var15 - var14),
            SectionPos.blockToSectionCoord(var15 + var14),
            var6,
            var17,
            var10
         );
         if (!var16.equals(var1.getChunkTrackingView())) {
            var16.addTickets(this.level, var1);
            this.applyChunkTrackingView(var1, var16);
         }
      }
   }

   @Inject(method = "applyChunkTrackingView", at = @At("HEAD"), cancellable = true)
   private void cubism$applySeamView(ServerPlayer var1, ChunkTrackingView var2, CallbackInfo var3) {
      ChunkTrackingView var4 = var1.getChunkTrackingView();
      if (var2 instanceof SeamTrackingView || var4 instanceof SeamTrackingView) {
         var3.cancel();
         if (var1.level() == this.level) {
            if (var2 instanceof SeamTrackingView var5 && !(var4 instanceof SeamTrackingView var6 && var6.base().center().equals(var5.base().center()))) {
               var1.connection.send(new ClientboundSetChunkCacheCenterPacket(var5.base().center().x, var5.base().center().z));
            }

            SeamTrackingView.difference(var4, var2, var2x -> this.markChunkPendingToSend(var1, var2x), var1x -> dropChunk(var1, var1x));
            var1.setChunkTrackingView(var2);
         }
      }
   }

   @WrapOperation(
      method = "playerIsCloseEnoughForSpawning",
      at = @At(
         value = "INVOKE",
         target = "Lnet/minecraft/server/level/ChunkMap;euclideanDistanceSquared(Lnet/minecraft/world/level/ChunkPos;Lnet/minecraft/world/entity/Entity;)D"
      )
   )
   private double cubism$distanceAcrossSeam(ChunkPos var1, Entity var2, Operation<Double> var3) {
      SeamLayout var4 = SeamLayout.at(this.level, var1.getMiddleBlockX(), var1.getMiddleBlockZ());
      if (var4 == null) {
         return (Double)var3.call(new Object[]{var1, var2});
      }

      Vec3 var5 = SeamInteraction.intoRegionOf(var4, var2.position(), var1.getMiddleBlockX(), var1.getMiddleBlockZ());
      double var6 = var1.getMiddleBlockX() - var5.x;
      double var8 = var1.getMiddleBlockZ() - var5.z;
      return var6 * var6 + var8 * var8;
   }

   @ModifyExpressionValue(
      method = {"anyPlayerCloseEnoughForSpawning", "getPlayersCloseForSpawning"},
      at = @At(value = "INVOKE", target = "Lnet/minecraft/server/level/ChunkMap$DistanceManager;hasPlayersNearby(J)Z")
   )
   private boolean cubism$nearEnoughToCheckAcrossSeam(boolean var1, @Local(argsOnly = true) ChunkPos var2) {
      if (var1) {
         return true;
      }

      for (ServerPlayer var3 : this.level.players()) {
         ChunkTrackingView var6;
         if (!var3.isSpectator() && (var6 = var3.getChunkTrackingView()) instanceof SeamTrackingView) {
            SeamTrackingView var5 = (SeamTrackingView)var6;
            if (var5.simulatedSeamChunks().contains(var2.toLong())) {
               return true;
            }
         }
      }

      return false;
   }
}
