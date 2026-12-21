package dev.cubism.mixin.block;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import dev.cubism.cube.SeamLayout;
import dev.cubism.seam.SeamContact;
import dev.cubism.seam.SeamInteraction;
import dev.cubism.seam.SeamStates;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.piston.PistonStructureResolver;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.PushReaction;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(PistonStructureResolver.class)
public abstract class PistonStructureResolverMixin {
   @WrapOperation(
      method = "*",
      at = @At(
         value = "INVOKE",
         target = "Lnet/minecraft/world/level/block/piston/PistonBaseBlock;isPushable(Lnet/minecraft/world/level/block/state/BlockState;Lnet/minecraft/world/level/Level;Lnet/minecraft/core/BlockPos;Lnet/minecraft/core/Direction;ZLnet/minecraft/core/Direction;)Z"
      )
   )
   private boolean cubism$staysWholeAcrossSeam(
      BlockState var1, Level var2, BlockPos var3, Direction var4, boolean var5, Direction var6, Operation<Boolean> var7
   ) {
      boolean var8 = (Boolean)var7.call(new Object[]{var1, var2, var3, var4, var5, var6});
      if (var8 && !var1.isAir() && (!var5 || var1.getPistonPushReaction() != PushReaction.DESTROY) && var2 instanceof ServerLevel var9) {
         SeamLayout var10 = SeamLayout.at(var9, var3);
         if (var10 == null) {
            return true;
         }

         BlockPos var11 = var3.relative(var4);
         BlockPos var12 = SeamInteraction.loadedOwner(var9, var10, var11);
         return var12 == var11 ? true : var12 != null && !SeamStates.unturnable(var10, var1, var10.faceIndexAt(var11.getX()), var10.faceIndexAt(var12.getX()));
      } else {
         return var8;
      }
   }

   @WrapOperation(
      method = "*",
      at = @At(
         value = "INVOKE",
         target = "Lnet/minecraft/world/level/Level;getBlockState(Lnet/minecraft/core/BlockPos;)Lnet/minecraft/world/level/block/state/BlockState;"
      )
   )
   private BlockState cubism$unturnableBlocks(Level var1, BlockPos var2, Operation<BlockState> var3) {
      BlockState var4 = (BlockState)var3.call(new Object[]{var1, var2});
      return var4.isAir() && !SeamContact.touched(var1, var2, var4).isAir() ? Blocks.OBSIDIAN.defaultBlockState() : var4;
   }
}
