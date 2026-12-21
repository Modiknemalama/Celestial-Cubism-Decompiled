package dev.cubism.seam;

import dev.cubism.cube.SeamLayout;
import dev.cubism.debug.LoadTrace;
import dev.cubism.mixin.entity.EntityAccessor;
import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.function.Function;
import java.util.function.Supplier;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.SectionPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.level.material.FluidState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.HitResult.Type;
import org.joml.Matrix3f;
import org.joml.Quaternionf;
import org.jspecify.annotations.Nullable;

public final class SeamInteraction {
   public static final ThreadLocal<Boolean> SMOKE_COLLISION = ThreadLocal.withInitial(() -> Boolean.FALSE);
   private static volatile @Nullable Thread predicting;

   private SeamInteraction() {
   }

   public static boolean predicting() {
      return predicting == Thread.currentThread();
   }

   public static <T> T predict(Supplier<T> var0) {
      predicting = Thread.currentThread();

      try {
         return (T)var0.get();
      } finally {
         predicting = null;
      }
   }

   public static BlockHitResult clip(Level var0, SeamLayout var1, ClipContext var2) {
      int[] var3 = new int[3];
      return (BlockHitResult)BlockGetter.traverseBlocks(var2.getFrom(), var2.getTo(), var2, (var3x, var4) -> {
         if (!var1.insideWedge(var4.getX(), var4.getY(), var4.getZ()) && var1.ownerStorage(var4.getX(), var4.getY(), var4.getZ(), var3)) {
            int var5 = var1.faceIndexAt(var4.getX());
            int var6 = var1.faceIndexAt(var3[0]);
            int[] var7 = var1.motion(var5, var6);
            BlockHitResult var8 = clipBlock(var0, var3x, move(var7, var3x.getFrom()), move(var7, var3x.getTo()), new BlockPos(var3[0], var3[1], var3[2]));
            if (var8 == null) {
               return null;
            }

            int[] var9 = var1.motion(var6, var5);
            Vec3 var10 = rotate(var9, Vec3.atLowerCornerOf(var8.getDirection().getNormal()));
            return new BlockHitResult(move(var9, var8.getLocation()), Direction.getNearest(var10.x, var10.y, var10.z), var4.immutable(), var8.isInside());
         } else {
            return clipBlock(var0, var3x, var3x.getFrom(), var3x.getTo(), var4);
         }
      }, var0x -> {
         Vec3 var1x = var0x.getFrom().subtract(var0x.getTo());
         return BlockHitResult.miss(var0x.getTo(), Direction.getNearest(var1x.x, var1x.y, var1x.z), BlockPos.containing(var0x.getTo()));
      });
   }

   private static @Nullable BlockHitResult clipBlock(Level var0, ClipContext var1, Vec3 var2, Vec3 var3, BlockPos var4) {
      BlockState var5 = var0.getBlockState(var4);
      FluidState var6 = var0.getFluidState(var4);
      BlockHitResult var7 = var0.clipWithInteractionOverride(var2, var3, var4, var1.getBlockShape(var5, var0, var4), var5);
      BlockHitResult var8 = var1.getFluidShape(var6, var0, var4).clip(var2, var3, var4);
      double var9 = var7 == null ? Double.MAX_VALUE : var2.distanceToSqr(var7.getLocation());
      double var11 = var8 == null ? Double.MAX_VALUE : var2.distanceToSqr(var8.getLocation());
      return var9 <= var11 ? var7 : var8;
   }

   public static Vec3 move(int[] var0, Vec3 var1) {
      return rotate(var0, var1).add(var0[9], var0[10], var0[11]);
   }

   public static Quaternionf motionRotation(int[] var0) {
      return new Quaternionf().setFromNormalized(new Matrix3f(var0[0], var0[3], var0[6], var0[1], var0[4], var0[7], var0[2], var0[5], var0[8]));
   }

   public static HitResult toOwner(SeamLayout var0, HitResult var1) {
      if (var1 instanceof BlockHitResult var2 && var1.getType() != Type.MISS) {
         BlockPos var3 = var2.getBlockPos();
         int[] var4 = new int[3];
         if (!var0.insideWedge(var3.getX(), var3.getY(), var3.getZ()) && var0.ownerStorage(var3.getX(), var3.getY(), var3.getZ(), var4)) {
            int[] var5 = var0.motionBetween(var3.getX(), var4[0]);
            Vec3 var6 = move(var5, var2.getLocation());
            Vec3 var7 = rotate(var5, Vec3.atLowerCornerOf(var2.getDirection().getNormal()));
            Direction var8 = Direction.getNearest(var7.x, var7.y, var7.z);
            return new BlockHitResult(var6, var8, new BlockPos(var4[0], var4[1], var4[2]), var2.isInside());
         } else {
            return var1;
         }
      } else {
         return var1;
      }
   }

   public static @Nullable BlockPos inRegionOf(SeamLayout var0, BlockPos var1, int var2) {
      if (!var0.inRegion(var1.getX(), var1.getZ())) {
         return null;
      }

      int var3 = var0.faceIndexAt(var1.getX());
      int var4 = var0.regionOfX(var2);
      if (var3 == var4) {
         return null;
      }

      int[] var5 = new int[3];
      var0.toCube(var3, var1.getX(), var1.getY(), var1.getZ(), var5);
      var0.toStorage(var4, var5[0], var5[1], var5[2], var5);
      return new BlockPos(var5[0], var5[1], var5[2]);
   }

   public static BlockPos owner(SeamLayout var0, BlockPos var1) {
      int var2 = var0.wedgeFloor(var1.getX(), var1.getZ());
      if (var2 != Integer.MAX_VALUE && var1.getY() < var2) {
         int[] var3 = new int[3];
         var0.ownerStorage(var1.getX(), var1.getY(), var1.getZ(), var3);
         return new BlockPos(var3[0], var3[1], var3[2]);
      } else {
         return var1;
      }
   }

   public static @Nullable BlockPos loadedOwner(Level var0, SeamLayout var1, BlockPos var2) {
      BlockPos var3 = owner(var1, var2);
      return var3 != var2
            && var0.getChunkSource().getChunkNow(SectionPos.blockToSectionCoord(var3.getX()), SectionPos.blockToSectionCoord(var3.getZ())) == null
         ? null
         : var3;
   }

   public static boolean ownerMissing(Level var0, SeamLayout var1, AABB var2) {
      Vec3 var3 = var2.getCenter();
      int var4 = regionFace(var1, var3.x, var3.z);
      double var5 = Math.max(var2.getXsize(), Math.max(var2.getYsize(), var2.getZsize()));
      if (var4 >= 0 && var4 != SeamLayout.SPACE && !(var1.pastWedge(var4, var3.x, var3.y, var3.z) < -var5 - 1.0)) {
         for (BlockPos var7 : BlockPos.betweenClosed(BlockPos.containing(var2.minX, var2.minY, var2.minZ), BlockPos.containing(var2.maxX, var2.maxY, var2.maxZ))) {
            if (loadedOwner(var0, var1, var7) == null) {
               return true;
            }
         }

         return false;
      } else {
         return false;
      }
   }

   public static BlockState stateAcrossSeam(ServerLevel var0, SeamLayout var1, BlockPos var2) {
      BlockPos var3 = owner(var1, var2);
      if (var0.isOutsideBuildHeight(var3)) {
         return var0.getBlockState(var3);
      }

      LevelChunk var4 = var0.getChunkSource().getChunkNow(SectionPos.blockToSectionCoord(var3.getX()), SectionPos.blockToSectionCoord(var3.getZ()));
      return var4 == null ? Blocks.BARRIER.defaultBlockState() : var4.getBlockState(var3);
   }

   public static int @Nullable [] regionMotion(SeamLayout var0, double var1, double var3, double var5, double var7) {
      int var9 = regionFace(var0, var1, var3);
      int var10 = regionFace(var0, var5, var7);
      return var9 >= 0 && var10 >= 0 && var9 != var10 ? var0.motion(var9, var10) : null;
   }

   public static Vec3 intoRegionOf(SeamLayout var0, Vec3 var1, double var2, double var4) {
      int[] var6 = regionMotion(var0, var1.x, var1.z, var2, var4);
      return var6 == null ? var1 : move(var6, var1);
   }

   public static AABB intoRegionOf(SeamLayout var0, AABB var1, double var2, double var4) {
      Vec3 var6 = var1.getCenter();
      int[] var7 = regionMotion(var0, var6.x, var6.z, var2, var4);
      return var7 == null ? var1 : new AABB(move(var7, var1.getMinPosition()), move(var7, var1.getMaxPosition()));
   }

   public static Vec3 turnIntoRegionOf(SeamLayout var0, Vec3 var1, double var2, double var4, double var6, double var8) {
      int[] var10 = regionMotion(var0, var2, var4, var6, var8);
      return var10 == null ? var1 : rotate(var10, var1);
   }

   public static int @Nullable [] blockMotion(SeamLayout var0, BlockPos var1, BlockPos var2) {
      return regionMotion(var0, var1.getX() + 0.5, var1.getZ() + 0.5, var2.getX() + 0.5, var2.getZ() + 0.5);
   }

   public static Direction rotate(int[] var0, Direction var1) {
      Vec3 var2 = rotate(var0, Vec3.atLowerCornerOf(var1.getNormal()));
      return Direction.getNearest(var2.x, var2.y, var2.z);
   }

   public static @Nullable Vec3 placerFacing(Level var0, @Nullable Player var1, BlockPos var2) {
      SeamLayout var3 = SeamLayout.at(var0, var2);
      int[] var4 = var3 != null && var1 != null ? regionMotion(var3, var1.getX(), var1.getZ(), var2.getX() + 0.5, var2.getZ() + 0.5) : null;
      if (var4 == null) {
         return null;
      }

      Vec3 var5 = rotate(var4, var1.getViewVector(1.0F));
      if (var5.x * var5.x + var5.z * var5.z < 1.0E-4) {
         var5 = rotate(var4, new Vec3(0.0, -1.0, 0.0));
      }

      return new Vec3(var5.x, 0.0, var5.z).normalize();
   }

   // $VF: Could not verify finally blocks. A semaphore variable has been added to preserve control flow.
   // Please report this to the Vineflower issue tracker, at https://github.com/Vineflower/vineflower/issues with a copy of the class file (if you have the rights to distribute it!)
   public static void withTargetShown(Entity var0, @Nullable Entity var1, Runnable var2) {
      SeamLayout var3 = var1 == null ? null : SeamLayout.of(var0);
      int[] var4 = var3 == null ? null : regionMotion(var3, var1.getX(), var1.getZ(), var0.getX(), var0.getZ());
      if (var4 == null) {
         var2.run();
      } else {
         int[] var5 = var3.motion(regionFace(var3, var0.getX(), var0.getZ()), regionFace(var3, var1.getX(), var1.getZ()));
         Vec3 var6 = var1.position();
         place(var1, var4);
         boolean var9 = false /* VF: Semaphore variable */;

         try {
            var9 = true;
            var2.run();
            var9 = false;
         } finally {
            if (var9) {
               place(var1, var5);
               if (LoadTrace.active() && var1.position().distanceToSqr(var6) > 1.0E-6) {
                  LoadTrace.event("target not back after a seam attack: " + var1 + " was " + var6 + " by " + var0);
               }
            }
         }

         place(var1, var5);
         if (LoadTrace.active() && var1.position().distanceToSqr(var6) > 1.0E-6) {
            LoadTrace.event("target not back after a seam attack: " + var1 + " was " + var6 + " by " + var0);
         }
      }
   }

   private static void place(Entity var0, int[] var1) {
      EntityAccessor var2 = (EntityAccessor)var0;
      AABB var3 = var0.getBoundingBox();
      var2.cubism$setPositionField(move(var1, var0.position()));
      var2.cubism$setBoundingBoxField(new AABB(move(var1, var3.getMinPosition()), move(var1, var3.getMaxPosition())));
      var2.cubism$setDeltaMovementField(rotate(var1, var0.getDeltaMovement()));
   }

   public static <T> List<T> acrossSeams(SeamLayout var0, double var1, double var3, AABB var5, Function<AABB, List<T>> var6) {
      List var7 = (List)var6.apply(var5);
      int var8 = regionFace(var0, var1, var3);
      if (var8 < 0) {
         return var7;
      }

      ArrayList var9 = new ArrayList(var7);
      int var10 = var0.hasSpace() ? SeamLayout.SPACE + 1 : SeamLayout.FACES.length;

      for (int var11 = 0; var11 < var10; var11++) {
         int[] var12 = var0.motion(var8, var11);
         if (var0.sharesSeam(var8, var11) || var11 != var8 && (var8 == SeamLayout.SPACE || var11 == SeamLayout.SPACE)) {
            var9.addAll((Collection)var6.apply(new AABB(move(var12, var5.getMinPosition()), move(var12, var5.getMaxPosition()))));
         }
      }

      return var9;
   }

   public static int regionFace(SeamLayout var0, double var1, double var3) {
      return var0.regionAt(Mth.floor(var1), Mth.floor(var3));
   }

   public static Vec3 rotate(int[] var0, Vec3 var1) {
      return new Vec3(
         var0[0] * var1.x + var0[1] * var1.y + var0[2] * var1.z,
         var0[3] * var1.x + var0[4] * var1.y + var0[5] * var1.z,
         var0[6] * var1.x + var0[7] * var1.y + var0[8] * var1.z
      );
   }
}
