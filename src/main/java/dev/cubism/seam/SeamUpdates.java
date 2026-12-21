package dev.cubism.seam;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import dev.cubism.cube.SeamLayout;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

public final class SeamUpdates {
   private SeamUpdates() {
   }

   public static void neighborChanged(Level var0, BlockState var1, BlockPos var2, Block var3, BlockPos var4, boolean var5, Operation<Void> var6) {
      SeamLayout var7 = var0 instanceof ServerLevel var8 ? SeamLayout.at(var8, var2) : null;
      BlockPos var9 = var7 == null ? var2 : SeamInteraction.owner(var7, var2);
      if (var9 == var2) {
         var6.call(new Object[]{var0, var1, var2, var3, var4, var5});
      } else {
         if (SeamInteraction.loadedOwner((ServerLevel)var0, var7, var2) != null) {
            int var10 = var7.faceIndexAt(var2.getX());
            int var11 = var7.faceIndexAt(var9.getX());
            Vec3 var12 = SeamInteraction.rotate(
               var7.motion(var10, var11), new Vec3(var4.getX() - var2.getX(), var4.getY() - var2.getY(), var4.getZ() - var2.getZ())
            );
            BlockPos var13 = var9.offset((int)var12.x, (int)var12.y, (int)var12.z);
            var6.call(new Object[]{var0, var0.getBlockState(var9), var9, var3, var13, var5});
         }
      }
   }

   public static void shapeUpdate(LevelAccessor var0, Direction var1, BlockState var2, BlockPos var3, BlockPos var4, int var5, int var6, Operation<Void> var7) {
      SeamLayout var8 = var0 instanceof ServerLevel var9 ? SeamLayout.at(var9, var3) : null;
      BlockPos var10 = var8 == null ? var3 : SeamInteraction.owner(var8, var3);
      if (var10 == var3) {
         var7.call(new Object[]{var0, var1, var2, var3, var4, var5, var6});
      } else if (SeamInteraction.loadedOwner((ServerLevel)var0, var8, var3) != null) {
         int var11 = var8.faceIndexAt(var3.getX());
         int var12 = var8.faceIndexAt(var10.getX());
         Direction var13 = SeamInteraction.rotate(var8.motion(var11, var12), var1);
         var7.call(new Object[]{var0, var13, SeamStates.turn(var8, var2, var11, var12), var10, var10.relative(var13), var5, var6});
      }
   }
}
