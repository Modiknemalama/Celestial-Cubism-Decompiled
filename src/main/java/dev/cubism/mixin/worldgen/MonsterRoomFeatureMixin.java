package dev.cubism.mixin.worldgen;

import dev.cubism.cube.SeamLayout;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.levelgen.feature.FeaturePlaceContext;
import net.minecraft.world.level.levelgen.feature.MonsterRoomFeature;
import net.minecraft.world.level.levelgen.feature.configurations.NoneFeatureConfiguration;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(MonsterRoomFeature.class)
public abstract class MonsterRoomFeatureMixin {
   @Inject(method = "place(Lnet/minecraft/world/level/levelgen/feature/FeaturePlaceContext;)Z", at = @At("HEAD"), cancellable = true)
   private void cubism$spawnerInWedge(FeaturePlaceContext<NoneFeatureConfiguration> var1, CallbackInfoReturnable<Boolean> var2) {
      SeamLayout var3 = SeamLayout.of(var1.level().getLevel());
      BlockPos var4 = var1.origin();
      if (var3 != null && !var3.insideWedge(var4.getX(), var4.getY(), var4.getZ())) {
         var2.setReturnValue(false);
      }
   }
}
