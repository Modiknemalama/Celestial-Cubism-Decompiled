package dev.cubism.mixin.time;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;
import dev.cubism.cube.SeamLayout;
import dev.cubism.time.CubeTime;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.levelgen.PhantomSpawner;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(PhantomSpawner.class)
public abstract class PhantomSpawnerMixin {
   @Unique
   private static final int PHANTOM_DARKEN = 5;

   @WrapOperation(method = "tick", at = @At(value = "INVOKE", target = "Lnet/minecraft/server/level/ServerLevel;getSkyDarken()I"))
   private int cubism$checkEachPlayer(ServerLevel var1, Operation<Integer> var2) {
      return SeamLayout.of(var1) == null ? (Integer)var2.call(new Object[]{var1}) : 5;
   }

   @WrapOperation(method = "tick", at = @At(value = "INVOKE", target = "Lnet/minecraft/server/level/ServerPlayer;isSpectator()Z"))
   private boolean cubism$skipPlayerInDaylight(ServerPlayer var1, Operation<Boolean> var2, @Local(argsOnly = true) ServerLevel var3) {
      return (Boolean)var2.call(new Object[]{var1}) || CubeTime.darkenAt(var3, var1.getX(), var1.getY(), var1.getZ()) < 5;
   }
}
