package dev.cubism.mixin.time;

import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.mojang.datafixers.util.Either;
import dev.cubism.time.CubeTime;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Unit;
import net.minecraft.world.entity.player.Player.BedSleepingProblem;
import org.spongepowered.asm.mixin.Mixin;

@Mixin(ServerPlayer.class)
public abstract class ServerPlayerMixin {
   @WrapMethod(method = "doTick")
   private void cubism$tickAtLocalTime(Operation<Void> var1) {
      ServerPlayer var2 = (ServerPlayer)(Object)this;
      CubeTime.at(var2.level(), var2.getX(), var2.getY(), var2.getZ(), () -> (Void)var1.call(new Object[0]));
   }

   @WrapMethod(method = "startSleepInBed")
   private Either<BedSleepingProblem, Unit> cubism$sleepAtLocalTime(BlockPos var1, Operation<Either<BedSleepingProblem, Unit>> var2) {
      ServerPlayer var3 = (ServerPlayer)(Object)this;
      return CubeTime.at(
         var3.level(), var1.getX() + 0.5, var1.getY() + 0.5, var1.getZ() + 0.5, () -> (Either<BedSleepingProblem, Unit>)var2.call(new Object[]{var1})
      );
   }
}
