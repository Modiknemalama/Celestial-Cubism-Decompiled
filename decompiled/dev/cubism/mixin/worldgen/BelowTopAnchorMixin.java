package dev.cubism.mixin.worldgen;

import dev.cubism.worldgen.VanillaHeights;
import net.minecraft.world.level.levelgen.WorldGenerationContext;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(targets = "net.minecraft.world.level.levelgen.VerticalAnchor$BelowTop")
public abstract class BelowTopAnchorMixin {
   @Shadow
   @Final
   private int offset;

   @Inject(method = "resolveY", at = @At("HEAD"), cancellable = true)
   private void cubism$vanillaTop(WorldGenerationContext var1, CallbackInfoReturnable<Integer> var2) {
      if (((VanillaHeights)var1).cubism$layout() != null) {
         var2.setReturnValue(VanillaHeights.toStorage(var1, 319 - this.offset));
      }
   }
}
