package dev.cubism.mixin.entity;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import dev.cubism.seam.SeamContact;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(Entity.class)
public abstract class EntityContactMixin {
   @Shadow
   public abstract BlockPos getOnPosLegacy();

   @WrapOperation(
      method = {"getOnPos(F)Lnet/minecraft/core/BlockPos;", "move", "getBlockStateOnLegacy", "getBlockStateOn", "spawnSprintParticle"},
      at = @At(
         value = "INVOKE",
         target = "Lnet/minecraft/world/level/Level;getBlockState(Lnet/minecraft/core/BlockPos;)Lnet/minecraft/world/level/block/state/BlockState;"
      )
   )
   private BlockState cubism$touchedAcrossSeam(Level var1, BlockPos var2, Operation<BlockState> var3) {
      return SeamContact.touched(var1, var2, (BlockState)var3.call(new Object[]{var1, var2}));
   }

   @WrapOperation(
      method = {"getBlockJumpFactor", "getBlockSpeedFactor"},
      at = @At(
         value = "INVOKE",
         target = "Lnet/minecraft/world/level/Level;getBlockState(Lnet/minecraft/core/BlockPos;)Lnet/minecraft/world/level/block/state/BlockState;"
      )
   )
   private BlockState cubism$actingAcrossSeam(Level var1, BlockPos var2, Operation<BlockState> var3) {
      return SeamContact.acting(var1, var2, (BlockState)var3.call(new Object[]{var1, var2}));
   }

   @WrapOperation(
      method = "move",
      at = @At(
         value = "INVOKE",
         target = "Lnet/minecraft/world/level/block/Block;updateEntityAfterFallOn(Lnet/minecraft/world/level/BlockGetter;Lnet/minecraft/world/entity/Entity;)V"
      )
   )
   private void cubism$bounceAcrossSeam(Block var1, BlockGetter var2, Entity var3, Operation<Void> var4) {
      Level var5 = var3.level();
      BlockPos var6 = this.getOnPosLegacy();
      BlockState var7 = SeamContact.acting(var5, var6, var5.getBlockState(var6));
      var4.call(new Object[]{var7.getBlock(), var2, var3});
   }

   @WrapOperation(
      method = "checkFallDamage",
      at = @At(
         value = "INVOKE",
         target = "Lnet/minecraft/world/level/block/Block;fallOn(Lnet/minecraft/world/level/Level;Lnet/minecraft/world/level/block/state/BlockState;Lnet/minecraft/core/BlockPos;Lnet/minecraft/world/entity/Entity;F)V"
      )
   )
   private void cubism$fallOnAcrossSeam(Block var1, Level var2, BlockState var3, BlockPos var4, Entity var5, float var6, Operation<Void> var7) {
      BlockState var8 = SeamContact.acting(var2, var4, var3);
      var7.call(new Object[]{var8.getBlock(), var2, var8, SeamContact.real(var2, var4), var5, var6});
   }

   @WrapOperation(
      method = "move",
      at = @At(
         value = "INVOKE",
         target = "Lnet/minecraft/world/level/block/Block;stepOn(Lnet/minecraft/world/level/Level;Lnet/minecraft/core/BlockPos;Lnet/minecraft/world/level/block/state/BlockState;Lnet/minecraft/world/entity/Entity;)V"
      )
   )
   private void cubism$stepOnAcrossSeam(Block var1, Level var2, BlockPos var3, BlockState var4, Entity var5, Operation<Void> var6) {
      BlockState var7 = SeamContact.acting(var2, var3, var4);
      var6.call(new Object[]{var7.getBlock(), var2, SeamContact.real(var2, var3), var7, var5});
   }
}
