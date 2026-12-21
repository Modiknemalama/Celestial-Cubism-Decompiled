package dev.cubism.mixin.block;

import dev.cubism.cube.SeamLayout;
import dev.cubism.seam.SeamContact;
import dev.cubism.seam.SeamCrossing;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.PoweredRailBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.RailShape;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(PoweredRailBlock.class)
public abstract class PoweredRailMixin {
   @Shadow
   protected abstract boolean findPoweredRailSignal(Level var1, BlockPos var2, BlockState var3, boolean var4, int var5);

   @Inject(method = "isSameRailWithPower", at = @At("HEAD"), cancellable = true)
   private void cubism$lineAcrossEdge(Level var1, BlockPos var2, boolean var3, int var4, RailShape var5, CallbackInfoReturnable<Boolean> var6) {
      BlockPos var7 = var1 instanceof ServerLevel ? SeamContact.loadedOwner(var1, var2) : null;
      if (var7 != null) {
         SeamLayout var8 = SeamLayout.at(var1, var2);
         var6.setReturnValue(false);
         BlockState var9 = var1.getBlockState(var7);
         if (var9.is((PoweredRailBlock)(Object)this)
            && (Boolean)var9.getValue(PoweredRailBlock.POWERED)
            && SeamCrossing.railShapeEnds(var9, SeamCrossing.towardEdge(var8, var2, var7))) {
            Vec3 var10 = SeamCrossing.awayFromEdge(var8, var8.faceIndexAt(var2.getX()), var8.faceIndexAt(var7.getX()));
            boolean var11 = Math.abs(var10.z) > 0.5 ? var10.z > 0.0 : var10.x < 0.0;
            var6.setReturnValue(var1.hasNeighborSignal(var7) || this.findPoweredRailSignal(var1, var7, var9, var11, var4 + 1));
         }
      }
   }
}
