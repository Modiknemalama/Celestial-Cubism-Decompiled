package dev.cubism.mixin.end;

import dev.cubism.cube.SeamLayout;
import dev.cubism.end.EndPlanet;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.EndPortalBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.portal.DimensionTransition;
import net.minecraft.world.phys.shapes.BooleanOp;
import net.minecraft.world.phys.shapes.Shapes;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(EndPortalBlock.class)
public abstract class EndPortalMixin {
   @Inject(method = "getPortalDestination", at = @At("HEAD"), cancellable = true)
   private void cubism$planetPortal(ServerLevel var1, Entity var2, BlockPos var3, CallbackInfoReturnable<DimensionTransition> var4) {
      if (var1.dimension() != Level.END) {
         ServerLevel var5 = var1.getServer().overworld();
         SeamLayout var6 = EndPlanet.grid(var5);
         if (var6 != null) {
            var4.setReturnValue(var1 == var5 && EndPlanet.isArena(var6, var3) ? EndPlanet.leave(var5, var2) : EndPlanet.arrive(var5, var6));
         }
      }
   }

   @Inject(method = "entityInside", at = @At("HEAD"), cancellable = true)
   private void cubism$planetCredits(BlockState var1, Level var2, BlockPos var3, Entity var4, CallbackInfo var5) {
      if (var4 instanceof ServerPlayer var6 && !var6.seenCredits && var6.canUsePortal(false) && var2 instanceof ServerLevel var7) {
         SeamLayout var8 = EndPlanet.grid(var7);
         if (var8 != null
            && EndPlanet.isArena(var8, var3)
            && Shapes.joinIsNotEmpty(
               Shapes.create(var4.getBoundingBox().move(-var3.getX(), -var3.getY(), -var3.getZ())), var1.getShape(var2, var3), BooleanOp.AND
            )) {
            var6.showEndCredits();
            var5.cancel();
         }
      }
   }
}
