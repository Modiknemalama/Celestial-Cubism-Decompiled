package dev.cubism.mixin.navigation;

import dev.cubism.cube.SeamLayout;
import dev.cubism.cube.SeamPaths;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.projectile.EyeOfEnder;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

@Mixin(EyeOfEnder.class)
public abstract class EyeOfEnderMixin {
   @ModifyVariable(method = "signalTo", at = @At("HEAD"), argsOnly = true)
   private BlockPos cubism$unfoldTarget(BlockPos var1) {
      Entity var2 = (Entity)(Object)this;
      SeamLayout var3 = SeamLayout.of(var2.level());
      return var3 == null ? var1 : BlockPos.containing(SeamPaths.aim(var3, var2.position(), Vec3.atLowerCornerOf(var1)));
   }
}
