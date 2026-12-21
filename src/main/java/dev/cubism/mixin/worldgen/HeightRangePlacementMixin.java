package dev.cubism.mixin.worldgen;

import dev.cubism.worldgen.VanillaHeights;
import java.util.stream.Stream;
import java.util.stream.Stream.Builder;
import net.minecraft.core.BlockPos;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.levelgen.heightproviders.HeightProvider;
import net.minecraft.world.level.levelgen.placement.HeightRangePlacement;
import net.minecraft.world.level.levelgen.placement.PlacementContext;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(HeightRangePlacement.class)
public abstract class HeightRangePlacementMixin {
   @Shadow
   @Final
   private HeightProvider height;

   @Inject(method = "getPositions", at = @At("HEAD"), cancellable = true)
   private void cubism$keepDensity(PlacementContext var1, RandomSource var2, BlockPos var3, CallbackInfoReturnable<Stream<BlockPos>> var4) {
      float var5 = VanillaHeights.stretch(this.height, var1);
      if (var5 != 1.0F) {
         int var6 = (int)var5;
         if (var2.nextFloat() < var5 - var6) {
            var6++;
         }

         Builder var7 = Stream.builder();

         for (int var8 = 0; var8 < var6; var8++) {
            var7.add(var3.atY(this.height.sample(var2, var1)));
         }

         var4.setReturnValue(var7.build());
      }
   }
}
