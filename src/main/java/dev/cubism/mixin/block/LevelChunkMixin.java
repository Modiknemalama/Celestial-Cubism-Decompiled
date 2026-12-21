package dev.cubism.mixin.block;

import dev.cubism.gravity.HollowGravity;
import dev.cubism.worldgen.PlanetSurvey;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.LevelChunk;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(LevelChunk.class)
public abstract class LevelChunkMixin {
   @Inject(method = "setBlockState", at = @At("RETURN"))
   private void cubism$surveyChange(BlockPos var1, BlockState var2, boolean var3, CallbackInfoReturnable<BlockState> var4) {
      LevelChunk var5 = (LevelChunk)(Object)this;
      Level var7;
      if (var4.getReturnValue() != null && (var7 = var5.getLevel()) instanceof ServerLevel) {
         ServerLevel var6 = (ServerLevel)var7;
         if (var6.getServer().isSameThread()) {
            PlanetSurvey.blockChanged(var6, var5, var1);
            HollowGravity.blockChanged(var6, var1, (BlockState)var4.getReturnValue(), var5.getBlockState(var1));
         }
      }
   }
}
