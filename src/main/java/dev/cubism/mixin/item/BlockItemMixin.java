package dev.cubism.mixin.item;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import dev.cubism.cube.SeamLayout;
import dev.cubism.seam.SeamInteraction;
import net.minecraft.core.BlockPos;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(BlockItem.class)
public abstract class BlockItemMixin {
   @WrapOperation(
      method = "canPlace",
      at = @At(
         value = "INVOKE",
         target = "Lnet/minecraft/world/level/Level;isUnobstructed(Lnet/minecraft/world/level/block/state/BlockState;Lnet/minecraft/core/BlockPos;Lnet/minecraft/world/phys/shapes/CollisionContext;)Z"
      )
   )
   private boolean cubism$unobstructedAcrossSeam(Level var1, BlockState var2, BlockPos var3, CollisionContext var4, Operation<Boolean> var5) {
      if (!(Boolean)var5.call(new Object[]{var1, var2, var3, var4})) {
         return false;
      }

      SeamLayout var6 = SeamLayout.at(var1, var3);
      if (var6 != null && var6.inRegion(var3.getX(), var3.getZ())) {
         VoxelShape var7 = var2.getCollisionShape(var1, var3, var4);
         if (var7.isEmpty()) {
            return true;
         }

         int var8 = var6.faceIndexAt(var3.getX());

         for (int var9 = 0; var9 < SeamLayout.FACES.length; var9++) {
            if (var6.sharesSeam(var8, var9)) {
               int[] var10 = var6.motion(var8, var9);
               VoxelShape var11 = Shapes.empty();

               for (AABB var12 : var7.move(var3.getX(), var3.getY(), var3.getZ()).toAabbs()) {
                  var11 = Shapes.or(
                     var11, Shapes.create(new AABB(SeamInteraction.move(var10, var12.getMinPosition()), SeamInteraction.move(var10, var12.getMaxPosition())))
                  );
               }

               if (!var1.isUnobstructed(null, var11)) {
                  return false;
               }
            }
         }

         return true;
      } else {
         return true;
      }
   }
}
