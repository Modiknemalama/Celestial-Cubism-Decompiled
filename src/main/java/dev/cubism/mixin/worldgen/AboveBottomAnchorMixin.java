package dev.cubism.mixin.worldgen;

import dev.cubism.cube.SeamLayout;
import dev.cubism.worldgen.VanillaHeights;
import net.minecraft.world.level.levelgen.WorldGenerationContext;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(targets = "net.minecraft.world.level.levelgen.VerticalAnchor$AboveBottom")
public abstract class AboveBottomAnchorMixin {
   @Shadow
   @Final
   private int offset;

   @Inject(method = "resolveY", at = @At("HEAD"), cancellable = true)
   private void cubism$overCore(WorldGenerationContext var1, CallbackInfoReturnable<Integer> var2) {
      SeamLayout var3 = ((VanillaHeights)var1).cubism$layout();
      if (var3 != null) {
         var2.setReturnValue(var3.surfaceY - var3.coreDepth + this.offset);
      }
   }
}
