package dev.cubism.mixin.end;

import dev.cubism.cube.SeamLayout;
import dev.cubism.end.EndPlanet;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.EndGatewayBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.TheEndGatewayBlockEntity;
import net.minecraft.world.level.levelgen.Heightmap.Types;
import net.minecraft.world.level.levelgen.feature.configurations.EndGatewayConfiguration;
import net.minecraft.world.level.portal.DimensionTransition;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(EndGatewayBlock.class)
public abstract class EndGatewayMixin {
   @Inject(method = "getPortalDestination", at = @At("HEAD"), cancellable = true)
   private void cubism$outerEndConnection(ServerLevel var1, Entity var2, BlockPos var3, CallbackInfoReturnable<DimensionTransition> var4) {
      ServerLevel var5 = var1.getServer().overworld();
      SeamLayout var6 = EndPlanet.grid(var5);
      BlockEntity var8;
      if (var6 != null && (var8 = var1.getBlockEntity(var3)) instanceof TheEndGatewayBlockEntity) {
         TheEndGatewayBlockEntity var7 = (TheEndGatewayBlockEntity)var8;
         BlockPos var9 = ((EndGatewayAccess)var7).cubism$exit();
         BlockPos var10 = EndPlanet.origin(var6);
         if (var1 == var5 && EndPlanet.isArena(var6, var3)) {
            ServerLevel var14 = var1.getServer().getLevel(Level.END);
            if (var14 == null) {
               var4.setReturnValue(null);
               return;
            }

            if (var9 == null) {
               var9 = EndGatewayAccess.cubism$outerIsland(var14, var3.subtract(var10)).above(10);
               EndGatewayAccess.cubism$spawnGateway(var14, var9, EndGatewayConfiguration.knownExit(var3, false));
               var7.setExitPosition(var9, false);
            }

            Vec3 var15 = var7.getPortalPosition(var14, var3.subtract(var10));
            var4.setReturnValue(transition(var2, var14, var15));
         } else if (var1.dimension() == Level.END && var9 != null && EndPlanet.isArena(var6, var9)) {
            BlockPos var11 = var9.offset(4 * Integer.signum(var10.getX() - var9.getX()), 0, 4 * Integer.signum(var10.getZ() - var9.getZ()));
            var5.getChunkAt(var11);
            BlockPos var12 = var5.getHeightmapPos(Types.MOTION_BLOCKING, var11);
            var4.setReturnValue(transition(var2, var5, Vec3.atBottomCenterOf(var12)));
         }
      }
   }

   private static DimensionTransition transition(Entity var0, ServerLevel var1, Vec3 var2) {
      return new DimensionTransition(var1, var2, Vec3.ZERO, var0.getYRot(), var0.getXRot(), DimensionTransition.PLACE_PORTAL_TICKET);
   }
}
