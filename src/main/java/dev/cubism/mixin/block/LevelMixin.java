package dev.cubism.mixin.block;

import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;
import dev.cubism.CubismMod;
import dev.cubism.cube.SeamLayout;
import dev.cubism.network.CubeNetworking;
import dev.cubism.seam.SeamContact;
import dev.cubism.seam.SeamInteraction;
import dev.cubism.seam.SeamStates;
import dev.cubism.time.CubeTime;
import dev.cubism.time.CubeTimeLevel;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.SectionPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.BlockAndTintGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LightLayer;
import net.minecraft.world.level.SignalGetter;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.TickingBlockEntity;
import net.minecraft.world.level.block.piston.MovingPistonBlock;
import net.minecraft.world.level.block.piston.PistonMovingBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.levelgen.NoiseBasedChunkGenerator;
import net.minecraft.world.level.material.FluidState;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(Level.class)
public abstract class LevelMixin implements CubeTimeLevel, BlockAndTintGetter, SignalGetter {
   @Shadow
   private int skyDarken;
   @Unique
   private CubeTime.@Nullable State cubism$cubeTime;
   @Unique
   private @Nullable SeamLayout cubism$serverSeams;
   @Unique
   private boolean cubism$seamsResolved;

   @Inject(method = "<init>", at = @At("RETURN"))
   private void cubism$initLocalClock(CallbackInfo var1) {
      Level var2 = (Level)(Object)this;
      if (CubismMod.isCubeOverworld(var2.dimensionTypeRegistration())) {
         this.cubism$cubeTime = new CubeTime.State(var2);
      }
   }

   @ModifyReturnValue(method = "getDayTime", at = @At("RETURN"))
   private long cubism$dayTimeInScope(long var1) {
      return this.cubism$cubeTime == null ? var1 : this.cubism$cubeTime.dayTime(var1);
   }

   @Override
   public CubeTime.@Nullable State cubism$cubeTime() {
      return this.cubism$cubeTime;
   }

   @Override
   public void cubism$setCubeTime(CubeTime.State var1) {
      this.cubism$cubeTime = var1;
   }

   @Override
   public int cubism$skyDarken() {
      return this.skyDarken;
   }

   @Override
   public void cubism$setSkyDarken(int var1) {
      this.skyDarken = var1;
   }

   public int getSignal(BlockPos var1, Direction var2) {
      BlockPos var3 = this.cubism$loadedOwner(var1);
      if (var3 != null) {
         return this.getSignal(var3, SeamContact.turned((Level)(Object)this, var1, var3, var2));
      }

      BlockState var4 = this.getBlockState(var1);
      int var5 = var4.getSignal(this, var1, var2);
      return var4.shouldCheckWeakPower(this, var1, var2) ? Math.max(var5, this.getDirectSignalTo(var1)) : var5;
   }

   public int getDirectSignal(BlockPos var1, Direction var2) {
      BlockPos var3 = this.cubism$loadedOwner(var1);
      return var3 != null
         ? this.getDirectSignal(var3, SeamContact.turned((Level)(Object)this, var1, var3, var2))
         : this.getBlockState(var1).getDirectSignal(this, var1, var2);
   }

   public int getControlInputSignal(BlockPos var1, Direction var2, boolean var3) {
      BlockPos var4 = this.cubism$loadedOwner(var1);
      return var4 != null
         ? this.getControlInputSignal(var4, SeamContact.turned((Level)(Object)this, var1, var4, var2), var3)
         : SignalGetter.super.getControlInputSignal(var1, var2, var3);
   }

   @WrapOperation(method = "tickBlockEntities", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/level/block/entity/TickingBlockEntity;tick()V"))
   private void cubism$tickAtLocalTime(TickingBlockEntity var1, Operation<Void> var2) {
      BlockPos var3 = var1.getPos();
      CubeTime.at((Level)(Object)this, var3.getX() + 0.5, var3.getY() + 0.5, var3.getZ() + 0.5, () -> (Void)var2.call(new Object[]{var1}));
   }

   public int getBrightness(LightLayer var1, BlockPos var2) {
      return this.getLightEngine().getLayerListener(var1).getLightValue(this.cubism$lightOwner(var2));
   }

   public int getRawBrightness(BlockPos var1, int var2) {
      return this.getLightEngine().getRawBrightness(this.cubism$lightOwner(var1), var2);
   }

   @Unique
   private BlockPos cubism$lightOwner(BlockPos var1) {
      SeamLayout var2 = SeamLayout.at((Level)(Object)this, var1);
      if (var2 != null && var2.inRegion(var1.getX(), var1.getZ())) {
         int var3 = var1.getY() - var2.centerY;
         if (var3 > Math.abs(var1.getX() - var2.offsetX(var2.faceIndexAt(var1.getX()))) && var3 > Math.abs(var1.getZ())) {
            return var1;
         }

         int[] var4 = new int[3];
         var2.ownerStorage(var1.getX(), var1.getY(), var1.getZ(), var4);
         return var4[0] == var1.getX() && var4[1] == var1.getY() && var4[2] == var1.getZ() ? var1 : new BlockPos(var4[0], var4[1], var4[2]);
      } else {
         return var1;
      }
   }

   @ModifyReturnValue(method = "getBlockState", at = @At("RETURN"))
   private BlockState cubism$blockAcrossSeam(BlockState var1, @Local(argsOnly = true) BlockPos var2) {
      BlockPos var3 = this.cubism$loadedOwner(var2);
      if (var3 == null) {
         return var1;
      }

      SeamLayout var4 = this.cubism$seams(var2);
      return SeamStates.turn(var4, this.getBlockState(var3), var4.faceIndexAt(var3.getX()), var4.faceIndexAt(var2.getX()));
   }

   @ModifyReturnValue(method = "getFluidState", at = @At("RETURN"))
   private FluidState cubism$fluidAcrossSeam(FluidState var1, @Local(argsOnly = true) BlockPos var2) {
      if (this.cubism$loadedOwner(var2) != null) {
         return this.getBlockState(var2).getFluidState();
      }

      BlockPos var3 = this.cubism$clientOwner(var2);
      return var3 == null ? var1 : this.getBlockState(var3).getFluidState();
   }

   @Unique
   private @Nullable BlockPos cubism$clientOwner(BlockPos var1) {
      Level var2 = (Level)(Object)this;
      return var2.isClientSide() ? this.cubism$loadedOwner(SeamLayout.at(var2, var1), var1) : null;
   }

   @Inject(method = "setBlock(Lnet/minecraft/core/BlockPos;Lnet/minecraft/world/level/block/state/BlockState;II)Z", at = @At("HEAD"), cancellable = true)
   private void cubism$setAcrossSeam(BlockPos var1, BlockState var2, int var3, int var4, CallbackInfoReturnable<Boolean> var5) {
      if (this.cubism$clientOutside(var1)) {
         var5.setReturnValue(false);
      } else {
         SeamLayout var6 = this.cubism$seams(var1);
         if (var6 != null && !cubism$surelyInside(var6, var1)) {
            int[] var7 = new int[3];
            if (var6.ownerStorage(var1.getX(), var1.getY(), var1.getZ(), var7) && (var7[0] != var1.getX() || var7[1] != var1.getY() || var7[2] != var1.getZ())) {
               BlockPos var8 = new BlockPos(var7[0], var7[1], var7[2]);
               int var9 = var6.faceIndexAt(var1.getX());
               int var10 = var6.faceIndexAt(var8.getX());
               var5.setReturnValue(false);
               if (this.cubism$ownerLoaded(var8)
                  && !SeamStates.unturnable(var6, this.getBlockState(var8), var10, var9)
                  && !SeamStates.unturnable(var6, var2, var9, var10)) {
                  var5.setReturnValue(((Level)(Object)this).setBlock(var8, SeamStates.turn(var6, var2, var9, var10), var3, var4));
               }
            }
         }
      }
   }

   @Inject(method = "setBlockEntity", at = @At("HEAD"), cancellable = true)
   private void cubism$movingBlockAcrossSeam(BlockEntity var1, CallbackInfo var2) {
      if (this.cubism$clientOutside(var1.getBlockPos())) {
         var2.cancel();
      } else if (var1 instanceof PistonMovingBlockEntity var3) {
         BlockPos var4 = var3.getBlockPos();
         BlockPos var5 = this.cubism$loadedOwner(var4);
         if (var5 == null) {
            if (this.cubism$serverSeams != null && this.cubism$nearSeam(var4)) {
               CubeNetworking.sendMovingBlock((ServerLevel)(Object)this, var3);
            }
         } else {
            var2.cancel();
            BlockState var6 = this.getBlockState(var5);
            if (var6.is(Blocks.MOVING_PISTON)) {
               SeamLayout var7 = this.cubism$seams(var4);
               int var8 = var7.faceIndexAt(var4.getX());
               int var9 = var7.faceIndexAt(var5.getX());
               ((Level)(Object)this)
                  .setBlockEntity(
                     MovingPistonBlock.newMovingBlockEntity(
                        var5,
                        var6,
                        SeamStates.turn(var7, var3.getMovedState(), var8, var9),
                        SeamInteraction.rotate(var7.motion(var8, var9), var3.getDirection()),
                        var3.isExtending(),
                        var3.isSourcePiston()
                     )
                  );
            }
         }
      }
   }

   @Inject(method = "updateNeighbourForOutputSignal", at = @At("TAIL"))
   private void cubism$outputSignalAcrossSeam(BlockPos var1, Block var2, CallbackInfo var3) {
      SeamLayout var4 = this.cubism$seams(var1);
      if (var4 != null) {
         Level var5 = (Level)(Object)this;
         Direction[] var9;
         int var8 = (var9 = Direction.values()).length;

         for (int var7 = 0; var7 < var8; var7++) {
            Direction var6 = var9[var7];
            BlockPos var10 = var1.relative(var6);
            BlockPos var11 = this.cubism$loadedOwner(var4, var10);
            BlockPos var12 = var11 == null ? var10 : var11;
            if (var11 != null || var5.hasChunkAt(var10)) {
               BlockState var13 = this.getBlockState(var12);
               if (var13.is(Blocks.COMPARATOR)) {
                  if (var11 != null) {
                     var5.neighborChanged(var13, var12, var2, cubism$sourceOf(var4, var10, var12, var1), false);
                  }
               } else if (var13.isRedstoneConductor(var5, var12)) {
                  BlockPos var14 = var10.relative(var6);
                  BlockPos var15 = this.cubism$loadedOwner(var4, var14);
                  if (var11 != null || var15 != null) {
                     BlockPos var16 = var15 == null ? var14 : var15;
                     BlockState var17 = this.getBlockState(var16);
                     if (var17.is(Blocks.COMPARATOR)) {
                        var5.neighborChanged(var17, var16, var2, cubism$sourceOf(var4, var14, var16, var1), false);
                     }
                  }
               }
            }
         }
      }
   }

   @Unique
   private static BlockPos cubism$sourceOf(SeamLayout var0, BlockPos var1, BlockPos var2, BlockPos var3) {
      int var4 = var0.faceIndexAt(var1.getX());
      int var5 = var0.faceIndexAt(var2.getX());
      Vec3 var6 = SeamInteraction.rotate(var0.motion(var4, var5), new Vec3(var3.getX() - var1.getX(), var3.getY() - var1.getY(), var3.getZ() - var1.getZ()));
      return var2.offset((int)var6.x, (int)var6.y, (int)var6.z);
   }

   @Unique
   private boolean cubism$clientOutside(BlockPos var1) {
      Level var2 = (Level)(Object)this;
      if (var2.isClientSide() && !SeamInteraction.predicting()) {
         SeamLayout var3 = SeamLayout.at(var2, var1);
         return var3 != null && var3.inRegion(var1.getX(), var1.getZ()) && !var3.insideWedge(var1.getX(), var1.getY(), var1.getZ());
      } else {
         return false;
      }
   }

   @Unique
   private @Nullable BlockPos cubism$loadedOwner(BlockPos var1) {
      return this.cubism$loadedOwner(this.cubism$seams(var1), var1);
   }

   @Unique
   private @Nullable BlockPos cubism$loadedOwner(@Nullable SeamLayout var1, BlockPos var2) {
      if (var1 != null && !cubism$surelyInside(var1, var2)) {
         int[] var3 = new int[3];
         if (var1.ownerStorage(var2.getX(), var2.getY(), var2.getZ(), var3) && (var3[0] != var2.getX() || var3[1] != var2.getY() || var3[2] != var2.getZ())) {
            BlockPos var4 = new BlockPos(var3[0], var3[1], var3[2]);
            return this.cubism$ownerLoaded(var4) ? var4 : null;
         } else {
            return null;
         }
      } else {
         return null;
      }
   }

   @Unique
   private boolean cubism$ownerLoaded(BlockPos var1) {
      return ((Level)(Object)this).getChunkSource().getChunkNow(SectionPos.blockToSectionCoord(var1.getX()), SectionPos.blockToSectionCoord(var1.getZ())) != null;
   }

   @Unique
   private static boolean cubism$surelyInside(SeamLayout var0, BlockPos var1) {
      return !var0.inRegion(var1.getX(), var1.getZ())
         ? true
         : var0.pastWedge(var0.faceIndexAt(var1.getX()), var1.getX() + 0.5, var1.getY() + 0.5, var1.getZ() + 0.5) < 0.0;
   }

   @Unique
   private boolean cubism$nearSeam(BlockPos var1) {
      SeamLayout var2 = this.cubism$serverSeams.gridAt(var1.getX(), var1.getZ());
      return !var2.inRegion(var1.getX(), var1.getZ())
         ? false
         : var2.pastWedge(var2.faceIndexAt(var1.getX()), var1.getX() + 0.5, var1.getY() + 0.5, var1.getZ() + 0.5) >= -14.0;
   }

   @Unique
   private @Nullable SeamLayout cubism$seams(BlockPos var1) {
      if (!this.cubism$seamsResolved) {
         LevelMixin var3 = this;
         if ((Object)this instanceof ServerLevel) {
            boolean var10001;
            label30: {
               ServerLevel var2 = (ServerLevel)(Object)var3;
               this.cubism$serverSeams = SeamLayout.of(var2);
               ChunkGenerator var5;
               if (this.cubism$serverSeams == null && (var5 = var2.getChunkSource().getGenerator()) instanceof NoiseBasedChunkGenerator) {
                  NoiseBasedChunkGenerator var4 = (NoiseBasedChunkGenerator)var5;
                  if (SeamLayout.isSeam(var4)) {
                     var10001 = false;
                     break label30;
                  }
               }

               var10001 = true;
            }

            this.cubism$seamsResolved = var10001;
         }
      }

      if (this.cubism$serverSeams == null && SeamInteraction.predicting() && ((Level)(Object)this).isClientSide()) {
         return SeamLayout.at((Level)(Object)this, var1);
      } else {
         return this.cubism$serverSeams == null ? null : this.cubism$serverSeams.gridAt(var1.getX(), var1.getZ());
      }
   }
}
