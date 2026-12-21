package dev.cubism.mixin.item;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import dev.cubism.cube.SeamLayout;
import dev.cubism.seam.ItemAim;
import dev.cubism.seam.SeamInteraction;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(Item.class)
public abstract class ItemMixin {
   @WrapOperation(
      method = "getPlayerPOVHitResult",
      at = @At(value = "INVOKE", target = "Lnet/minecraft/world/entity/player/Player;calculateViewVector(FF)Lnet/minecraft/world/phys/Vec3;")
   )
   private static Vec3 cubism$viewInFrame(Player var0, float var1, float var2, Operation<Vec3> var3) {
      return var0.getViewVector(1.0F);
   }

   @WrapOperation(
      method = "getPlayerPOVHitResult",
      at = @At(value = "INVOKE", target = "Lnet/minecraft/world/entity/player/Player;getEyePosition()Lnet/minecraft/world/phys/Vec3;")
   )
   private static Vec3 cubism$shownEye(Player var0, Operation<Vec3> var1) {
      return ItemAim.eye(var0, (Vec3)var1.call(new Object[]{var0}));
   }

   @WrapOperation(
      method = "getPlayerPOVHitResult",
      at = @At(
         value = "INVOKE",
         target = "Lnet/minecraft/world/level/Level;clip(Lnet/minecraft/world/level/ClipContext;)Lnet/minecraft/world/phys/BlockHitResult;"
      )
   )
   private static BlockHitResult cubism$clipAcrossSeams(Level var0, ClipContext var1, Operation<BlockHitResult> var2) {
      SeamLayout var3 = SeamLayout.at(var0, BlockPos.containing(var1.getFrom()));
      return var3 == null
         ? (BlockHitResult)var2.call(new Object[]{var0, var1})
         : (BlockHitResult)SeamInteraction.toOwner(var3, SeamInteraction.clip(var0, var3, var1));
   }
}
