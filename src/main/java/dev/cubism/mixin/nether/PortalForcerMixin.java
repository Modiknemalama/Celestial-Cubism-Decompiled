package dev.cubism.mixin.nether;

import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import dev.cubism.cube.SeamLayout;
import net.minecraft.core.BlockPos.MutableBlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.portal.PortalForcer;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(PortalForcer.class)
public abstract class PortalForcerMixin {
   @Shadow
   @Final
   private ServerLevel level;

   @ModifyReturnValue(method = "canPortalReplaceBlock", at = @At("RETURN"))
   private boolean cubism$insideWedge(boolean var1, MutableBlockPos var2) {
      if (!var1) {
         return false;
      }

      SeamLayout var3 = SeamLayout.of(this.level);
      return var3 == null || var3.insideWedge(var2.getX(), var2.getY(), var2.getZ());
   }
}
