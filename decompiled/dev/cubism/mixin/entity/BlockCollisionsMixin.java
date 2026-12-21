package dev.cubism.mixin.entity;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.mojang.math.OctahedralGroup;
import dev.cubism.cube.SeamLayout;
import dev.cubism.seam.SeamInteraction;
import dev.cubism.seam.SeamStates;
import net.minecraft.core.BlockPos;
import net.minecraft.core.SectionPos;
import net.minecraft.world.level.BlockCollisions;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.CollisionGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.jspecify.annotations.Nullable;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(BlockCollisions.class)
public abstract class BlockCollisionsMixin {
   @Shadow
   @Final
   private CollisionGetter collisionGetter;
   @Unique
   private @Nullable SeamLayout layout;
   @Unique
   private boolean layoutResolved;
   @Unique
   private final int[] owner = new int[3];
   @Unique
   private @Nullable OctahedralGroup ownerRotation;

   @WrapOperation(
      method = "computeNext",
      at = @At(
         value = "INVOKE",
         target = "Lnet/minecraft/world/level/BlockGetter;getBlockState(Lnet/minecraft/core/BlockPos;)Lnet/minecraft/world/level/block/state/BlockState;"
      )
   )
   private BlockState cubism$collideAcrossSeam(BlockGetter var1, BlockPos var2, Operation<BlockState> var3) {
      if (!this.layoutResolved) {
         SeamLayout var10001;
         label37: {
            CollisionGetter var5 = this.collisionGetter;
            if (this.collisionGetter instanceof Level) {
               Level var4 = (Level)var5;
               if (!SeamInteraction.SMOKE_COLLISION.get()) {
                  var10001 = SeamLayout.at(var4, var2);
                  break label37;
               }
            }

            var10001 = null;
         }

         this.layout = var10001;
         this.layoutResolved = true;
      }

      SeamLayout var7 = this.layout;
      this.ownerRotation = null;
      if (var7 != null && !var7.insideWedge(var2.getX(), var2.getY(), var2.getZ())) {
         int var8;
         if (var7.ownerStorage(var2.getX(), var2.getY(), var2.getZ(), this.owner)) {
            var8 = var7.faceIndexAt(var2.getX());
         } else {
            if (!var7.spaceOwnerStorage(var2.getX(), var2.getY(), var2.getZ(), this.owner)) {
               return (BlockState)var3.call(new Object[]{var1, var2});
            }

            BlockState var6 = (BlockState)var3.call(new Object[]{var1, var2});
            if (!var6.isAir()) {
               return var6;
            }

            var8 = SeamLayout.SPACE;
         }

         LevelChunk var9 = ((Level)this.collisionGetter)
            .getChunkSource()
            .getChunkNow(SectionPos.blockToSectionCoord(this.owner[0]), SectionPos.blockToSectionCoord(this.owner[2]));
         if (var9 == null) {
            return (BlockState)var3.call(new Object[]{var1, var2});
         }

         this.ownerRotation = var7.blockRotation(var7.faceIndexAt(this.owner[0]), var8);
         return var9.getBlockState(new BlockPos(this.owner[0], this.owner[1], this.owner[2]));
      } else {
         return (BlockState)var3.call(new Object[]{var1, var2});
      }
   }

   @WrapOperation(
      method = "computeNext",
      at = @At(
         value = "INVOKE",
         target = "Lnet/minecraft/world/level/block/state/BlockState;getCollisionShape(Lnet/minecraft/world/level/BlockGetter;Lnet/minecraft/core/BlockPos;Lnet/minecraft/world/phys/shapes/CollisionContext;)Lnet/minecraft/world/phys/shapes/VoxelShape;"
      )
   )
   private VoxelShape cubism$ownerShape(BlockState var1, BlockGetter var2, BlockPos var3, CollisionContext var4, Operation<VoxelShape> var5) {
      if (this.ownerRotation == null) {
         return (VoxelShape)var5.call(new Object[]{var1, var2, var3, var4});
      }

      VoxelShape var6 = (VoxelShape)var5.call(new Object[]{var1, var2, new BlockPos(this.owner[0], this.owner[1], this.owner[2]), var4});
      return var6 != Shapes.block() && !var6.isEmpty() ? SeamStates.rotateShape(var6, this.ownerRotation) : var6;
   }
}
