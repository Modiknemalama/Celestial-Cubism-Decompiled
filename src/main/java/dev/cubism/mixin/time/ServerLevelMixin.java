package dev.cubism.mixin.time;

import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;
import dev.cubism.cube.SeamLayout;
import dev.cubism.seam.SeamInteraction;
import dev.cubism.time.CubeTime;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(ServerLevel.class)
public abstract class ServerLevelMixin {
   @Inject(method = "<init>", at = @At("TAIL"))
   private void cubism$registerCube(CallbackInfo var1) {
      SeamLayout.registerServerLevel((ServerLevel)(Object)this);
   }

   @WrapMethod(method = "tickNonPassenger")
   private void cubism$tickAtLocalTime(Entity var1, Operation<Void> var2) {
      CubeTime.at((ServerLevel)(Object)this, var1.getX(), var1.getY(), var1.getZ(), () -> (Void)var2.call(new Object[]{var1}));
   }

   @WrapMethod(method = "tickChunk")
   private void cubism$tickChunkAtLocalTime(LevelChunk var1, int var2, Operation<Void> var3) {
      CubeTime.at(
         (ServerLevel)(Object)this,
         var1.getPos().getMiddleBlockX(),
         var1.getMaxBuildHeight() - 1,
         var1.getPos().getMiddleBlockZ(),
         () -> (Void)var3.call(new Object[]{var1, var2})
      );
   }

   @WrapOperation(
      method = "tick",
      at = @At(value = "INVOKE", target = "Lnet/neoforged/neoforge/event/EventHooks;onSleepFinished(Lnet/minecraft/server/level/ServerLevel;JJ)J")
   )
   private long cubism$wakeAtLocalDawn(ServerLevel var1, long var2, long var4, Operation<Long> var6) {
      SeamLayout var7 = SeamLayout.of(var1);
      ServerPlayer var8 = (ServerPlayer)var1.players().stream().filter(LivingEntity::isSleeping).findFirst().orElse(null);
      long var9 = var7 != null && var8 != null ? var4 + CubeTime.ticksToMorning(var7, var4, var8.position(), var1.getGameTime()) : var2;
      return (Long)var6.call(new Object[]{var1, var9, var4});
   }

   @WrapOperation(method = "destroyBlockProgress", at = @At(value = "INVOKE", target = "Lnet/minecraft/server/level/ServerPlayer;getX()D"))
   private double cubism$crackViewerX(ServerPlayer var1, Operation<Double> var2, @Local(argsOnly = true) BlockPos var3) {
      return this.cubism$viewer(var1, var3).x;
   }

   @WrapOperation(method = "destroyBlockProgress", at = @At(value = "INVOKE", target = "Lnet/minecraft/server/level/ServerPlayer;getY()D"))
   private double cubism$crackViewerY(ServerPlayer var1, Operation<Double> var2, @Local(argsOnly = true) BlockPos var3) {
      return this.cubism$viewer(var1, var3).y;
   }

   @WrapOperation(method = "destroyBlockProgress", at = @At(value = "INVOKE", target = "Lnet/minecraft/server/level/ServerPlayer;getZ()D"))
   private double cubism$crackViewerZ(ServerPlayer var1, Operation<Double> var2, @Local(argsOnly = true) BlockPos var3) {
      return this.cubism$viewer(var1, var3).z;
   }

   @WrapOperation(
      method = "sendParticles(Lnet/minecraft/server/level/ServerPlayer;ZDDDLnet/minecraft/network/protocol/Packet;)Z",
      at = @At(value = "INVOKE", target = "Lnet/minecraft/server/level/ServerPlayer;blockPosition()Lnet/minecraft/core/BlockPos;")
   )
   private BlockPos cubism$particleViewer(
      ServerPlayer var1, Operation<BlockPos> var2, @Local(argsOnly = true, ordinal = 0) double var3, @Local(argsOnly = true, ordinal = 2) double var5
   ) {
      return BlockPos.containing(this.cubism$viewer(var1, var3, var5));
   }

   @WrapOperation(method = "explode", at = @At(value = "INVOKE", target = "Lnet/minecraft/server/level/ServerPlayer;distanceToSqr(DDD)D"))
   private double cubism$explosionViewer(ServerPlayer var1, double var2, double var4, double var6, Operation<Double> var8) {
      return this.cubism$viewer(var1, var2, var6).distanceToSqr(var2, var4, var6);
   }

   private Vec3 cubism$viewer(ServerPlayer var1, BlockPos var2) {
      return this.cubism$viewer(var1, var2.getX() + 0.5, var2.getZ() + 0.5);
   }

   private Vec3 cubism$viewer(ServerPlayer var1, double var2, double var4) {
      SeamLayout var6 = SeamLayout.of((ServerLevel)(Object)this);
      return var6 == null ? var1.position() : SeamInteraction.intoRegionOf(var6, var1.position(), var2, var4);
   }
}
