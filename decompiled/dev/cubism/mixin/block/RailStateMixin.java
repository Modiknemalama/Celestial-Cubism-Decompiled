package dev.cubism.mixin.block;

import dev.cubism.cube.SeamLayout;
import dev.cubism.seam.SeamCrossing;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Direction.Plane;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.RailState;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.RailShape;
import org.jspecify.annotations.Nullable;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(RailState.class)
public abstract class RailStateMixin {
   @Shadow
   @Final
   private Level level;
   @Shadow
   @Final
   private BlockPos pos;
   @Shadow
   private BlockState state;
   @Shadow
   @Final
   private List<BlockPos> connections;

   @Shadow
   private boolean hasConnection(BlockPos var1) {
      throw new AssertionError();
   }

   @Unique
   private @Nullable SeamLayout cubism$layout() {
      Level var2 = this.level;
      SeamLayout var10000;
      if (this.level instanceof ServerLevel) {
         ServerLevel var1 = (ServerLevel)var2;
         var10000 = SeamLayout.at(var1, this.pos);
      } else {
         var10000 = null;
      }

      return var10000;
   }

   @Inject(method = "removeSoftConnections", at = @At("RETURN"))
   private void cubism$keepEdgeConnections(CallbackInfo var1) {
      SeamLayout var2 = this.cubism$layout();
      if (var2 != null) {
         ServerLevel var3 = (ServerLevel)this.level;

         for (Direction var4 : Plane.HORIZONTAL) {
            BlockPos var6 = this.pos.relative(var4);
            BlockPos var7 = !this.hasConnection(var6) && SeamCrossing.railShapeEnds(this.state, var4)
               ? SeamCrossing.railMeeting(var3, var2, this.pos, var4)
               : null;
            if (var7 != null && SeamCrossing.railShapeEnds(var3.getBlockState(var7), SeamCrossing.towardEdge(var2, this.pos, var7))) {
               this.connections.add(var6);
            }
         }
      }
   }

   @Inject(method = "hasNeighborRail", at = @At("RETURN"), cancellable = true)
   private void cubism$railAcrossEdge(BlockPos var1, CallbackInfoReturnable<Boolean> var2) {
      SeamLayout var3 = var2.getReturnValueZ() ? null : this.cubism$layout();
      if (var3 != null) {
         ServerLevel var4 = (ServerLevel)this.level;
         Direction var5 = Direction.getNearest(var1.getX() - this.pos.getX(), 0.0, var1.getZ() - this.pos.getZ());
         BlockPos var6 = SeamCrossing.railMeeting(var4, var3, this.pos, var5);
         if (var6 != null && SeamCrossing.railCanMeet(var4, var3, var6, SeamCrossing.towardEdge(var3, this.pos, var6))) {
            var2.setReturnValue(true);
         }
      }
   }

   @Inject(method = "place", at = @At("RETURN"))
   private void cubism$meetRailsAcrossEdge(boolean var1, boolean var2, RailShape var3, CallbackInfoReturnable<RailState> var4) {
      SeamLayout var5 = this.cubism$layout();
      if (var5 != null) {
         ServerLevel var6 = (ServerLevel)this.level;

         for (Direction var7 : Plane.HORIZONTAL) {
            BlockPos var9 = SeamCrossing.railShapeEnds(this.state, var7) ? SeamCrossing.railMeeting(var6, var5, this.pos, var7) : null;
            if (var9 != null) {
               SeamCrossing.meetRail(var6, var5, var9, SeamCrossing.towardEdge(var5, this.pos, var9));
            }
         }
      }
   }
}
