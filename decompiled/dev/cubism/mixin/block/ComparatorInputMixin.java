package dev.cubism.mixin.block;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import dev.cubism.seam.SeamContact;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.entity.decoration.ItemFrame;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.ComparatorBlock;
import net.minecraft.world.level.block.state.BlockState;
import org.jspecify.annotations.Nullable;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(ComparatorBlock.class)
public abstract class ComparatorInputMixin {
   @WrapOperation(
      method = "getInputSignal",
      at = @At(
         value = "INVOKE",
         target = "Lnet/minecraft/world/level/block/state/BlockState;getAnalogOutputSignal(Lnet/minecraft/world/level/Level;Lnet/minecraft/core/BlockPos;)I"
      )
   )
   private int cubism$measureAcrossSeam(BlockState var1, Level var2, BlockPos var3, Operation<Integer> var4) {
      BlockPos var5 = SeamContact.loadedOwner(var2, var3);
      return var5 == null ? (Integer)var4.call(new Object[]{var1, var2, var3}) : (Integer)var4.call(new Object[]{var1, var2, var5});
   }

   @WrapOperation(
      method = "getInputSignal",
      at = @At(
         value = "INVOKE",
         target = "Lnet/minecraft/world/level/block/ComparatorBlock;getItemFrame(Lnet/minecraft/world/level/Level;Lnet/minecraft/core/Direction;Lnet/minecraft/core/BlockPos;)Lnet/minecraft/world/entity/decoration/ItemFrame;"
      )
   )
   private @Nullable ItemFrame cubism$frameAcrossSeam(ComparatorBlock var1, Level var2, Direction var3, BlockPos var4, Operation<ItemFrame> var5) {
      BlockPos var6 = SeamContact.loadedOwner(var2, var4);
      return var6 == null
         ? (ItemFrame)var5.call(new Object[]{var1, var2, var3, var4})
         : (ItemFrame)var5.call(new Object[]{var1, var2, SeamContact.turned(var2, var4, var6, var3), var6});
   }
}
