package dev.cubism.mixin.mob;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;
import dev.cubism.cube.SeamLayout;
import dev.cubism.seam.SeamInteraction;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.behavior.MoveToTargetSink;
import net.minecraft.world.entity.ai.behavior.PositionTracker;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(MoveToTargetSink.class)
public abstract class MoveToTargetSinkMixin {
   @WrapOperation(
      method = {"checkExtraStartConditions", "tick", "tryComputePath", "reachedTarget"},
      at = @At(value = "INVOKE", target = "Lnet/minecraft/world/entity/ai/behavior/PositionTracker;currentBlockPosition()Lnet/minecraft/core/BlockPos;")
   )
   private BlockPos cubism$targetAcrossSeam(PositionTracker var1, Operation<BlockPos> var2, @Local(argsOnly = true) Mob var3) {
      BlockPos var4 = (BlockPos)var2.call(new Object[]{var1});
      SeamLayout var5 = SeamLayout.of(var3.level());
      return var5 == null ? var4 : BlockPos.containing(SeamInteraction.intoRegionOf(var5, Vec3.atCenterOf(var4), var3.getX(), var3.getZ()));
   }
}
