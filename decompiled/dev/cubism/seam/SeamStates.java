package dev.cubism.seam;

import com.mojang.math.OctahedralGroup;
import dev.cubism.cube.SeamLayout;
import java.util.Map;
import java.util.Map.Entry;
import java.util.concurrent.ConcurrentHashMap;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Vec3i;
import net.minecraft.core.Direction.Axis;
import net.minecraft.core.Direction.AxisDirection;
import net.minecraft.world.level.EmptyBlockGetter;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.PipeBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.block.state.properties.Property;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.BooleanOp;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.jspecify.annotations.Nullable;

public final class SeamStates {
   private static final int FACES = SeamLayout.FACES.length;
   private static final Map<BlockState, BlockState>[] TURNED = new Map[FACES * FACES];

   static {
      for (int var0 = 0; var0 < TURNED.length; var0++) {
         TURNED[var0] = new ConcurrentHashMap<>();
      }
   }

   public static VoxelShape rotateShape(VoxelShape var0, OctahedralGroup var1) {
      if (!var0.isEmpty() && var0 != Shapes.block() && var1 != OctahedralGroup.IDENTITY) {
         Vec3i var2 = var1.rotate(Direction.EAST).getNormal();
         Vec3i var3 = var1.rotate(Direction.UP).getNormal();
         Vec3i var4 = var1.rotate(Direction.SOUTH).getNormal();
         VoxelShape var5 = Shapes.empty();

         for (AABB var6 : var0.toAabbs()) {
            Vec3 var8 = rotateCorner(var6.minX, var6.minY, var6.minZ, var2, var3, var4);
            Vec3 var9 = rotateCorner(var6.maxX, var6.maxY, var6.maxZ, var2, var3, var4);
            var5 = Shapes.joinUnoptimized(var5, Shapes.create(new AABB(var8, var9)), BooleanOp.OR);
         }

         return var5.optimize();
      } else {
         return var0;
      }
   }

   private static Vec3 rotateCorner(double var0, double var2, double var4, Vec3i var6, Vec3i var7, Vec3i var8) {
      double var9 = var0 - 0.5;
      double var11 = var2 - 0.5;
      double var13 = var4 - 0.5;
      return new Vec3(
         0.5 + var9 * var6.getX() + var11 * var7.getX() + var13 * var8.getX(),
         0.5 + var9 * var6.getY() + var11 * var7.getY() + var13 * var8.getY(),
         0.5 + var9 * var6.getZ() + var11 * var7.getZ() + var13 * var8.getZ()
      );
   }

   private SeamStates() {
   }

   public static BlockState turn(SeamLayout var0, BlockState var1, int var2, int var3) {
      return var2 == var3 ? var1 : TURNED[var2 * FACES + var3].computeIfAbsent(var1, var3x -> compute(var0, var3x, var2, var3));
   }

   public static BlockState turnForMesh(SeamLayout var0, BlockState var1, int var2, int var3) {
      BlockState var4 = turn(var0, var1, var2, var3);
      return var4.isAir() && !var1.getFluidState().isEmpty() ? var1 : var4;
   }

   public static boolean unturnable(SeamLayout var0, BlockState var1, int var2, int var3) {
      return !var1.isAir() && turn(var0, var1, var2, var3).isAir();
   }

   private static BlockState compute(SeamLayout var0, BlockState var1, int var2, int var3) {
      int[] var4 = var0.motion(var2, var3);
      BlockState var5 = turnProperties(var1, var4);
      if (var5 != null) {
         OctahedralGroup var6 = var0.blockRotation(var2, var3);
         VoxelShape var7 = rotateShape(shape(var1), var6);
         if (!Shapes.joinIsNotEmpty(var7, shape(var5), BooleanOp.NOT_SAME)) {
            return var5;
         }
      }

      return var1.isCollisionShapeFullBlock(EmptyBlockGetter.INSTANCE, BlockPos.ZERO) ? var1 : Blocks.AIR.defaultBlockState();
   }

   private static VoxelShape shape(BlockState var0) {
      return var0.getShape(EmptyBlockGetter.INSTANCE, BlockPos.ZERO);
   }

   private static @Nullable BlockState turnProperties(BlockState var0, int[] var1) {
      BlockState var2 = var0;

      for (Property var3 : var0.getProperties()) {
         Comparable var5 = var0.getValue(var3);
         Object var6;
         if (var5 instanceof Direction var7) {
            var6 = SeamInteraction.rotate(var1, var7);
         } else {
            if (!(var5 instanceof Axis var8)) {
               continue;
            }

            var6 = SeamInteraction.rotate(var1, Direction.fromAxisAndDirection(var8, AxisDirection.POSITIVE)).getAxis();
         }

         if (!var3.getPossibleValues().contains(var6)) {
            return null;
         }

         var2 = with(var2, var3, var6);
      }

      BlockState var9 = var2;

      for (BooleanProperty var10 : PipeBlock.PROPERTY_BY_DIRECTION.values()) {
         if (var0.hasProperty(var10)) {
            var9 = (BlockState)var9.setValue(var10, false);
         }
      }

      for (Entry var11 : PipeBlock.PROPERTY_BY_DIRECTION.entrySet()) {
         if (var0.hasProperty((Property)var11.getValue()) && (Boolean)var0.getValue((Property)var11.getValue())) {
            BooleanProperty var14 = (BooleanProperty)PipeBlock.PROPERTY_BY_DIRECTION.get(SeamInteraction.rotate(var1, (Direction)var11.getKey()));
            if (!var0.hasProperty(var14)) {
               return null;
            }

            var9 = (BlockState)var9.setValue(var14, true);
         }
      }

      return var9;
   }

   private static <T extends Comparable<T>> BlockState with(BlockState var0, Property<T> var1, Object var2) {
      return (BlockState)var0.setValue(var1, (Comparable)var1.getValueClass().cast(var2));
   }
}
