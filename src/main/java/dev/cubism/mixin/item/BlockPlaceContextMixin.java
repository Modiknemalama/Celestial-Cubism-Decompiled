package dev.cubism.mixin.item;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import com.llamalad7.mixinextras.sugar.Local;
import dev.cubism.cube.SeamLayout;
import dev.cubism.seam.SeamInteraction;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(BlockPlaceContext.class)
public abstract class BlockPlaceContextMixin {
   @ModifyExpressionValue(
      method = "<init>(Lnet/minecraft/world/level/Level;Lnet/minecraft/world/entity/player/Player;Lnet/minecraft/world/InteractionHand;Lnet/minecraft/world/item/ItemStack;Lnet/minecraft/world/phys/BlockHitResult;)V",
      at = @At(value = "INVOKE", target = "Lnet/minecraft/core/BlockPos;relative(Lnet/minecraft/core/Direction;)Lnet/minecraft/core/BlockPos;")
   )
   private BlockPos cubism$placeAcrossSeam(BlockPos var1, @Local(argsOnly = true) Level var2, @Local(argsOnly = true) BlockHitResult var3) {
      SeamLayout var4 = SeamLayout.at(var2, var1);
      if (var4 == null) {
         return var1;
      }

      BlockPos var5 = var3.getBlockPos();
      if (var4.inSpace(var5.getX(), var5.getZ()) && !var2.getBlockState(var5).isAir()) {
         return var1;
      }

      int[] var6 = new int[3];
      return var4.spaceOwnerStorage(var1.getX(), var1.getY(), var1.getZ(), var6) ? new BlockPos(var6[0], var6[1], var6[2]) : SeamInteraction.owner(var4, var1);
   }

   @ModifyReturnValue(method = "canPlace", at = @At("RETURN"))
   private boolean cubism$placeOnlyOnFaces(boolean var1) {
      BlockPlaceContext var2 = (BlockPlaceContext)(Object)this;
      BlockPos var3 = var2.getClickedPos();
      SeamLayout var4 = SeamLayout.at(var2.getLevel(), var3);
      return var1 && (var4 == null || var4.regionAt(var3.getX(), var3.getZ()) >= 0);
   }

   @ModifyExpressionValue(
      method = {"getNearestLookingDirection", "getNearestLookingDirections"},
      at = @At(value = "INVOKE", target = "Lnet/minecraft/core/Direction;orderedByNearest(Lnet/minecraft/world/entity/Entity;)[Lnet/minecraft/core/Direction;")
   )
   private Direction[] cubism$lookOrderAcrossSeam(Direction[] var1) {
      int[] var2 = this.cubism$playerMotion();
      if (var2 != null) {
         for (int var3 = 0; var3 < var1.length; var3++) {
            var1[var3] = SeamInteraction.rotate(var2, var1[var3]);
         }
      }

      return var1;
   }

   @ModifyReturnValue(method = "getNearestLookingVerticalDirection", at = @At("RETURN"))
   private Direction cubism$verticalLookAcrossSeam(Direction var1) {
      int[] var2 = this.cubism$playerMotion();
      if (var2 == null) {
         return var1;
      }

      Vec3 var3 = SeamInteraction.rotate(var2, ((BlockPlaceContext)(Object)this).getPlayer().getViewVector(1.0F));
      return var3.y > 0.0 ? Direction.UP : Direction.DOWN;
   }

   private int @Nullable [] cubism$playerMotion() {
      BlockPlaceContext var1 = (BlockPlaceContext)(Object)this;
      Player var2 = var1.getPlayer();
      BlockPos var3 = var1.getClickedPos();
      SeamLayout var4 = SeamLayout.at(var1.getLevel(), var3);
      return var4 != null && var2 != null ? SeamInteraction.regionMotion(var4, var2.getX(), var2.getZ(), var3.getX() + 0.5, var3.getZ() + 0.5) : null;
   }
}
