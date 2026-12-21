package dev.cubism.mixin.item;

import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import dev.cubism.cube.SeamLayout;
import dev.cubism.seam.SeamInteraction;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(UseOnContext.class)
public abstract class UseOnContextMixin {
   @Shadow
   public abstract Level getLevel();

   @Shadow
   public abstract @Nullable Player getPlayer();

   @Shadow
   public abstract BlockPos getClickedPos();

   @Shadow
   protected abstract BlockHitResult getHitResult();

   private int @Nullable [] cubism$hitMotion() {
      SeamLayout var1 = SeamLayout.at(this.getLevel(), this.getHitResult().getBlockPos());
      return var1 == null ? null : SeamInteraction.blockMotion(var1, this.getHitResult().getBlockPos(), this.getClickedPos());
   }

   @ModifyReturnValue(method = "getClickedFace", at = @At("RETURN"))
   private Direction cubism$clickedFaceAcrossSeam(Direction var1) {
      int[] var2 = this.cubism$hitMotion();
      return var2 == null ? var1 : SeamInteraction.rotate(var2, var1);
   }

   @ModifyReturnValue(method = "getClickLocation", at = @At("RETURN"))
   private Vec3 cubism$clickLocationAcrossSeam(Vec3 var1) {
      int[] var2 = this.cubism$hitMotion();
      return var2 == null ? var1 : SeamInteraction.move(var2, var1);
   }

   @ModifyReturnValue(method = "getHorizontalDirection", at = @At("RETURN"))
   private Direction cubism$facingAcrossSeam(Direction var1) {
      Vec3 var2 = SeamInteraction.placerFacing(this.getLevel(), this.getPlayer(), this.getClickedPos());
      return var2 == null ? var1 : Direction.getNearest(var2.x, 0.0, var2.z);
   }

   @ModifyReturnValue(method = "getRotation", at = @At("RETURN"))
   private float cubism$rotationAcrossSeam(float var1) {
      Vec3 var2 = SeamInteraction.placerFacing(this.getLevel(), this.getPlayer(), this.getClickedPos());
      return var2 == null ? var1 : (float)Math.toDegrees(Math.atan2(-var2.x, var2.z));
   }
}
