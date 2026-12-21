package dev.cubism.mixin.structure;

import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import dev.cubism.cube.SeamLayout;
import dev.cubism.debug.StructureAudit;
import dev.cubism.worldgen.structure.StartClip;
import dev.cubism.worldgen.structure.WholeRooms;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.StructureManager;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.level.levelgen.structure.StructurePiece;
import net.minecraft.world.level.levelgen.structure.StructureStart;
import net.minecraft.world.level.levelgen.structure.pieces.StructurePieceSerializationContext;
import org.jspecify.annotations.Nullable;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(StructureStart.class)
public abstract class StructureStartMixin implements StartClip {
   private static final String CLIP_TAG = "CubeworldClip";
   private static final BoundingBox NOTHING = new BoundingBox(268435456, 0, 268435456, 268435456, 0, 268435456);
   @Shadow
   @Final
   private ChunkPos chunkPos;
   @Unique
   private @Nullable BoundingBox cubism$clip;

   @Override
   public @Nullable BoundingBox cubism$clip() {
      return this.cubism$clip;
   }

   @Override
   public void cubism$setClip(@Nullable BoundingBox var1) {
      this.cubism$clip = var1;
   }

   @WrapMethod(method = "placeInChunk")
   private void cubism$writeOnlyClip(
      WorldGenLevel var1, StructureManager var2, ChunkGenerator var3, RandomSource var4, BoundingBox var5, ChunkPos var6, Operation<Void> var7
   ) {
      SeamLayout var8 = SeamLayout.of(var1.getLevel());
      if (var8 == null) {
         var7.call(new Object[]{var1, var2, var3, var4, var5, var6});
      } else {
         BoundingBox var9 = this.cubism$clip;
         if (var9 == null) {
            int var10 = var8.faceIndexAt(this.chunkPos.getMiddleBlockX());
            int var11 = var8.offsetX(var10);
            int var12 = var8.nether ? var8.radius + var8.openHeight : var8.radius;
            var9 = new BoundingBox(var11 - var12, var5.minY(), -var12, var11 + var12, var5.maxY(), var12);
         }

         int var18 = Math.max(var5.minX(), var9.minX());
         int var19 = Math.max(var5.minZ(), var9.minZ());
         int var20 = Math.min(var5.maxX(), var9.maxX());
         int var13 = Math.min(var5.maxZ(), var9.maxZ());
         BoundingBox var14 = var18 <= var20 && var19 <= var13 ? new BoundingBox(var18, var5.minY(), var19, var20, var5.maxY(), var13) : NOTHING;
         if (!StructureAudit.ENABLED) {
            var7.call(new Object[]{var1, var2, var3, var4, var14, var6});
         } else {
            StructureAudit.clip(var9);

            try {
               var7.call(new Object[]{var1, var2, var3, var4, var14, var6});
            } finally {
               StructureAudit.clip(null);
            }
         }
      }
   }

   @WrapOperation(
      method = "placeInChunk",
      at = @At(
         value = "INVOKE",
         target = "Lnet/minecraft/world/level/levelgen/structure/StructurePiece;postProcess(Lnet/minecraft/world/level/WorldGenLevel;Lnet/minecraft/world/level/StructureManager;Lnet/minecraft/world/level/chunk/ChunkGenerator;Lnet/minecraft/util/RandomSource;Lnet/minecraft/world/level/levelgen/structure/BoundingBox;Lnet/minecraft/world/level/ChunkPos;Lnet/minecraft/core/BlockPos;)V"
      )
   )
   private void cubism$wholeRooms(
      StructurePiece var1,
      WorldGenLevel var2,
      StructureManager var3,
      ChunkGenerator var4,
      RandomSource var5,
      BoundingBox var6,
      ChunkPos var7,
      BlockPos var8,
      Operation<Void> var9
   ) {
      SeamLayout var10 = SeamLayout.of(var2.getLevel());
      String var11 = null;
      if (StructureAudit.ENABLED && var10 != null) {
         var11 = String.valueOf(var2.registryAccess().registryOrThrow(Registries.STRUCTURE).getKey(((StructureStart)(Object)this).getStructure()));
         StructureAudit.visit(var11, var1, var7);
      }

      if (var10 != null
         && var10.hingeDepth(var1.getBoundingBox().getCenter().getY()) != 0
         && WholeRooms.isRoom(var1)
         && !WholeRooms.inWedge(var10, var1.getBoundingBox())) {
         if (var11 != null) {
            StructureAudit.skipped(var11, var1);
         }
      } else if (var11 == null) {
         var9.call(new Object[]{var1, var2, var3, var4, var5, var6, var7, var8});
      } else {
         StructureAudit.begin(var11, var1);

         try {
            var9.call(new Object[]{var1, var2, var3, var4, var5, var6, var7, var8});
         } finally {
            StructureAudit.end();
         }
      }
   }

   @ModifyReturnValue(method = "createTag", at = @At("RETURN"))
   private CompoundTag cubism$saveClip(CompoundTag var1) {
      BoundingBox var2 = this.cubism$clip;
      if (var2 != null) {
         var1.putIntArray("CubeworldClip", new int[]{var2.minX(), var2.minY(), var2.minZ(), var2.maxX(), var2.maxY(), var2.maxZ()});
      }

      return var1;
   }

   @ModifyReturnValue(method = "loadStaticStart", at = @At("RETURN"))
   private static @Nullable StructureStart cubism$loadClip(@Nullable StructureStart var0, StructurePieceSerializationContext var1, CompoundTag var2, long var3) {
      if (var0 != null) {
         int[] var5 = var2.getIntArray("CubeworldClip");
         if (var5.length == 6) {
            ((StartClip)(Object)var0).cubism$setClip(new BoundingBox(var5[0], var5[1], var5[2], var5[3], var5[4], var5[5]));
         }
      }

      return var0;
   }
}
