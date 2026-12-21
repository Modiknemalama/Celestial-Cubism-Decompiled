package dev.cubism.mixin.block;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import dev.cubism.cube.SeamLayout;
import dev.cubism.seam.SeamContact;
import dev.cubism.seam.TurnedContainer;
import net.minecraft.core.BlockPos;
import net.minecraft.world.Container;
import net.minecraft.world.WorldlyContainer;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.HopperBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import org.jspecify.annotations.Nullable;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(HopperBlockEntity.class)
public abstract class HopperContainerMixin {
   @WrapOperation(
      method = "getContainerAt(Lnet/minecraft/world/level/Level;Lnet/minecraft/core/BlockPos;Lnet/minecraft/world/level/block/state/BlockState;DDD)Lnet/minecraft/world/Container;",
      at = @At(
         value = "INVOKE",
         target = "Lnet/minecraft/world/level/block/entity/HopperBlockEntity;getBlockContainer(Lnet/minecraft/world/level/Level;Lnet/minecraft/core/BlockPos;Lnet/minecraft/world/level/block/state/BlockState;)Lnet/minecraft/world/Container;"
      )
   )
   private static @Nullable Container cubism$containerAcrossSeam(Level var0, BlockPos var1, BlockState var2, Operation<Container> var3) {
      BlockPos var4 = SeamContact.loadedOwner(var0, var1);
      if (var4 == null) {
         return (Container)var3.call(new Object[]{var0, var1, var2});
      }

      Container var5 = (Container)var3.call(new Object[]{var0, var4, var0.getBlockState(var4)});
      return (Container)(var5 instanceof WorldlyContainer var6
         ? new TurnedContainer(var6, SeamLayout.at(var0, var1).motionBetween(var1.getX(), var4.getX()))
         : var5);
   }
}
