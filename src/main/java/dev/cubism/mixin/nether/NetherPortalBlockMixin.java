package dev.cubism.mixin.nether;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;
import dev.cubism.cube.SeamLayout;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.block.NetherPortalBlock;
import net.minecraft.world.level.border.WorldBorder;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(NetherPortalBlock.class)
public abstract class NetherPortalBlockMixin {
   @WrapOperation(
      method = "getPortalDestination",
      at = @At(value = "INVOKE", target = "Lnet/minecraft/world/level/border/WorldBorder;clampToBounds(DDD)Lnet/minecraft/core/BlockPos;")
   )
   private BlockPos cubism$sameFace(
      WorldBorder var1,
      double var2,
      double var4,
      double var6,
      Operation<BlockPos> var8,
      @Local(argsOnly = true) ServerLevel var9,
      @Local(ordinal = 1) ServerLevel var10,
      @Local(argsOnly = true) Entity var11
   ) {
      SeamLayout var12 = SeamLayout.of(var9);
      SeamLayout var13 = SeamLayout.of(var10);
      if (var12 != null && var13 != null && var12.nether != var13.nether) {
         BlockPos var14 = var13.portalExit(var12, var11.getX(), var11.getY(), var11.getZ());
         return var1.clampToBounds(var14.getX(), var14.getY(), var14.getZ());
      } else {
         return (BlockPos)var8.call(new Object[]{var1, var2, var4, var6});
      }
   }
}
