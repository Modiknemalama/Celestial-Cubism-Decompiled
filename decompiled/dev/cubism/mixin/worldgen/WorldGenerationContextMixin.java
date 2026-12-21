package dev.cubism.mixin.worldgen;

import dev.cubism.cube.SeamLayout;
import dev.cubism.worldgen.VanillaHeights;
import net.minecraft.world.level.LevelHeightAccessor;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.levelgen.WorldGenerationContext;
import org.jspecify.annotations.Nullable;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(WorldGenerationContext.class)
public abstract class WorldGenerationContextMixin implements VanillaHeights {
   @Unique
   private @Nullable SeamLayout cubism$layout;

   @Inject(method = "<init>(Lnet/minecraft/world/level/chunk/ChunkGenerator;Lnet/minecraft/world/level/LevelHeightAccessor;)V", at = @At("TAIL"))
   private void cubism$findCube(ChunkGenerator var1, LevelHeightAccessor var2, CallbackInfo var3) {
      SeamLayout var4 = SeamLayout.of(var1);
      this.cubism$layout = var4 != null && !var4.nether ? var4 : null;
   }

   @Override
   public @Nullable SeamLayout cubism$layout() {
      return this.cubism$layout;
   }

   @Override
   public void cubism$setLayout(@Nullable SeamLayout var1) {
      this.cubism$layout = var1;
   }
}
