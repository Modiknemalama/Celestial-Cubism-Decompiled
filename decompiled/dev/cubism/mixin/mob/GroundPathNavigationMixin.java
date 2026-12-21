package dev.cubism.mixin.mob;

import dev.cubism.cube.SeamLayout;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.navigation.GroundPathNavigation;
import net.minecraft.world.entity.ai.navigation.PathNavigation;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.pathfinder.Path;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(GroundPathNavigation.class)
public abstract class GroundPathNavigationMixin extends PathNavigation {
   protected GroundPathNavigationMixin(Mob var1, Level var2) {
      super(var1, var2);
   }

   @Inject(method = "createPath(Lnet/minecraft/core/BlockPos;I)Lnet/minecraft/world/level/pathfinder/Path;", at = @At("HEAD"), cancellable = true)
   private void cubism$keepTargetAcrossSeam(BlockPos var1, int var2, CallbackInfoReturnable<Path> var3) {
      SeamLayout var4 = SeamLayout.of(this.level);
      if (var4 != null && !var4.insideWedge(var1.getX(), var1.getY(), var1.getZ())) {
         var3.setReturnValue(super.createPath(var1, var2));
      }
   }
}
