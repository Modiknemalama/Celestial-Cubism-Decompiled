package dev.cubism.mixin.tracking;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;
import dev.cubism.cube.SeamLayout;
import dev.cubism.debug.LoadTrace;
import dev.cubism.seam.SeamInteraction;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.players.PlayerList;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(PlayerList.class)
public abstract class PlayerListMixin {
   @Inject(method = "placeNewPlayer", at = @At("TAIL"))
   private void cubism$traceJoin(CallbackInfo var1, @Local(argsOnly = true) ServerPlayer var2) {
      LoadTrace.event("server: player joined at " + var2.blockPosition());
   }

   @WrapOperation(method = "broadcast", at = @At(value = "INVOKE", target = "Lnet/minecraft/server/level/ServerPlayer;getX()D"))
   private double cubism$listenerX(
      ServerPlayer var1, Operation<Double> var2, @Local(argsOnly = true, ordinal = 0) double var3, @Local(argsOnly = true, ordinal = 2) double var5
   ) {
      return cubism$listener(var1, var3, var5).x;
   }

   @WrapOperation(method = "broadcast", at = @At(value = "INVOKE", target = "Lnet/minecraft/server/level/ServerPlayer;getY()D"))
   private double cubism$listenerY(
      ServerPlayer var1, Operation<Double> var2, @Local(argsOnly = true, ordinal = 0) double var3, @Local(argsOnly = true, ordinal = 2) double var5
   ) {
      return cubism$listener(var1, var3, var5).y;
   }

   @WrapOperation(method = "broadcast", at = @At(value = "INVOKE", target = "Lnet/minecraft/server/level/ServerPlayer;getZ()D"))
   private double cubism$listenerZ(
      ServerPlayer var1, Operation<Double> var2, @Local(argsOnly = true, ordinal = 0) double var3, @Local(argsOnly = true, ordinal = 2) double var5
   ) {
      return cubism$listener(var1, var3, var5).z;
   }

   @Unique
   private static Vec3 cubism$listener(ServerPlayer var0, double var1, double var3) {
      SeamLayout var5 = SeamLayout.of(var0);
      return var5 == null ? var0.position() : SeamInteraction.intoRegionOf(var5, var0.position(), var1, var3);
   }
}
