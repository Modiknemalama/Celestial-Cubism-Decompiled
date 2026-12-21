package dev.cubism.mixin.block;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import dev.cubism.cube.SeamLayout;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.levelgen.NoiseBasedChunkGenerator;
import net.minecraft.world.level.lighting.BlockLightEngine;
import net.minecraft.world.level.lighting.LightEngine;
import net.minecraft.world.level.lighting.SkyLightEngine;
import org.jspecify.annotations.Nullable;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin({BlockLightEngine.class, SkyLightEngine.class})
public abstract class LightEngineSeamMixin extends LightEngine {
   @Unique
   private static final long ALL_DIRECTIONS = 1008L;
   @Unique
   private @Nullable SeamLayout cubism$layout;
   @Unique
   private boolean cubism$layoutResolved;
   @Unique
   private boolean cubism$turned;
   @Unique
   private final int[] cubism$owner = new int[3];

   private LightEngineSeamMixin() {
      super(null, null);
   }

   @Inject(method = "propagateIncrease", at = @At("HEAD"), cancellable = true)
   private void cubism$skipClearedIncrease(long var1, long var3, int var5, CallbackInfo var6) {
      if (this.cubism$outside(var1)) {
         var6.cancel();
      }
   }

   @Inject(method = "propagateDecrease", at = @At("HEAD"), cancellable = true)
   private void cubism$skipClearedDecrease(long var1, long var3, CallbackInfo var5) {
      if (this.cubism$outside(var1)) {
         var5.cancel();
      }
   }

   @WrapOperation(
      method = {"propagateIncrease", "propagateDecrease"},
      at = @At(value = "INVOKE", target = "Lnet/minecraft/core/BlockPos;offset(JLnet/minecraft/core/Direction;)J")
   )
   private long cubism$stepAcrossSeam(long var1, Direction var3, Operation<Long> var4) {
      long var5 = (Long)var4.call(new Object[]{var1, var3});
      this.cubism$turned = this.cubism$outside(var5);
      return this.cubism$turned ? BlockPos.asLong(this.cubism$owner[0], this.cubism$owner[1], this.cubism$owner[2]) : var5;
   }

   @ModifyExpressionValue(
      method = {"propagateIncrease", "propagateDecrease"},
      at = {
            @At(
               value = "INVOKE",
               target = "Lnet/minecraft/world/level/lighting/LightEngine$QueueEntry;increaseSkipOneDirection(IZLnet/minecraft/core/Direction;)J"
            ),
            @At(
               value = "INVOKE",
               target = "Lnet/minecraft/world/level/lighting/LightEngine$QueueEntry;decreaseSkipOneDirection(ILnet/minecraft/core/Direction;)J"
            ),
            @At(
               value = "INVOKE",
               target = "Lnet/minecraft/world/level/lighting/LightEngine$QueueEntry;increaseOnlyOneDirection(IZLnet/minecraft/core/Direction;)J"
            )
      }
   )
   private long cubism$spreadAllWaysAfterSeam(long var1) {
      return this.cubism$turned ? var1 | 1008L : var1;
   }

   @Inject(method = "propagateFromEmptySections", at = @At("HEAD"), cancellable = true, require = 0)
   private void cubism$noEmptySectionsAfterSeam(long var1, Direction var3, int var4, boolean var5, int var6, CallbackInfo var7) {
      if (this.cubism$turned) {
         var7.cancel();
      }
   }

   @Unique
   private boolean cubism$outside(long var1) {
      SeamLayout var3 = this.cubism$layout();
      if (var3 == null) {
         return false;
      }

      int var4 = BlockPos.getX(var1);
      int var5 = BlockPos.getY(var1);
      int var6 = BlockPos.getZ(var1);
      if (!var3.inRegion(var4, var6)) {
         return false;
      }

      int var7 = var5 - var3.centerY;
      if (var7 > Math.abs(var4 - var3.offsetX(var3.faceIndexAt(var4))) && var7 > Math.abs(var6)) {
         return false;
      }

      int[] var8 = this.cubism$owner;
      var3.ownerStorage(var4, var5, var6, var8);
      return var8[0] != var4 || var8[1] != var5 || var8[2] != var6;
   }

   @Unique
   private @Nullable SeamLayout cubism$layout() {
      BlockGetter var2;
      if (!this.cubism$layoutResolved && (var2 = this.chunkSource.getLevel()) instanceof Level) {
         boolean var10001;
         Level var1 = (Level)var2;
         this.cubism$layout = SeamLayout.of(var1);
         label24:
         if (var1 instanceof ServerLevel var3) {
            ChunkGenerator var5;
            if (this.cubism$layout == null && (var5 = var3.getChunkSource().getGenerator()) instanceof NoiseBasedChunkGenerator) {
               NoiseBasedChunkGenerator var4 = (NoiseBasedChunkGenerator)var5;
               if (SeamLayout.isSeam(var4)) {
                  var10001 = false;
                  break label24;
               }
            }

            var10001 = true;
         } else {
            var10001 = this.cubism$layout != null || var1.dimension() != Level.OVERWORLD && var1.dimension() != Level.NETHER;
         }

         this.cubism$layoutResolved = var10001;
      }

      return this.cubism$layout;
   }
}
