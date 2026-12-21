package dev.cubism.mixin.item;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.llamalad7.mixinextras.sugar.Local;
import dev.cubism.cube.SeamLayout;
import dev.cubism.seam.SeamInteraction;
import net.minecraft.core.BlockPos;
import net.minecraft.world.item.BucketItem;
import net.minecraft.world.level.Level;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(BucketItem.class)
public abstract class BucketItemMixin {
   @ModifyExpressionValue(
      method = "use",
      at = @At(value = "INVOKE", target = "Lnet/minecraft/core/BlockPos;relative(Lnet/minecraft/core/Direction;)Lnet/minecraft/core/BlockPos;")
   )
   private BlockPos cubism$besideAcrossSeam(BlockPos var1, @Local(argsOnly = true) Level var2) {
      SeamLayout var3 = SeamLayout.at(var2, var1);
      return var3 == null ? var1 : SeamInteraction.owner(var3, var1);
   }
}
