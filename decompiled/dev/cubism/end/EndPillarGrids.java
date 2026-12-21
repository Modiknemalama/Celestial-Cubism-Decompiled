package dev.cubism.end;

import dev.cubism.cube.SeamLayout;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.IntStream;
import net.minecraft.core.Direction;
import net.minecraft.core.Direction.Axis;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

public final class EndPillarGrids {
   public static final int COUNT = 10;
   public static final int ORBIT_RADIUS = 88;
   public static final int PERIOD = 9600;
   private static final int COLLISION_SLICES = 4;
   private static final int[] NORTH_SIZES = new int[]{0, 6, 2, 4, 8};
   private static final int[] SOUTH_SIZES = new int[]{5, 3, 7, 1, 9};
   public static final List<EndPillarGrids.Grid> GRIDS = List.of(createGrid(NORTH_SIZES, 0), createGrid(SOUTH_SIZES, 1));
   private static final ThreadLocal<EndPillarGrids.CollisionFrames> COLLISIONS = ThreadLocal.withInitial(() -> new EndPillarGrids.CollisionFrames());
   private static final double ORBIT_BAND = 8.0;
   private static final double SUPPORT_GAP = 0.08;

   private EndPillarGrids() {
   }

   public static EndPillarGrids.Pillar pillar(int var0) {
      return GRIDS.get(var0 % 2).pillars.get(var0 / 2);
   }

   private static EndPillarGrids.Grid createGrid(int[] var0, int var1) {
      return new EndPillarGrids.Grid(IntStream.range(0, var0.length).mapToObj(var2 -> createPillar(var2 * 2 + var1, var0[var2])).toList());
   }

   private static EndPillarGrids.Pillar createPillar(int var0, int var1) {
      int var2 = 76 + var1 * 3 - 64;
      int var3 = 2 + var1 / 3;
      int var4 = var0 % 2 == 0 ? 1 : -1;
      double var5 = var0 * (Math.PI / 5);
      Vec3 var7 = new Vec3(Math.round(88.0 * Math.cos(var5)), 0.0, Math.round(88.0 * Math.sin(var5)));
      ArrayList var8 = new ArrayList();
      double var9 = var2 * 0.5;

      for (int var11 = -var3; var11 <= var3; var11++) {
         for (int var12 = -var3; var12 <= var3; var12++) {
            if (var11 * var11 + var12 * var12 <= var3 * var3 + 1) {
               var8.add(new EndPillarGrids.Piece(new AABB(var11 - 0.5, -var9, var12 - 0.5, var11 + 0.5, var9, var12 + 0.5), EndPillarGrids.Material.OBSIDIAN));
            }
         }
      }

      var8.add(new EndPillarGrids.Piece(orientedBox(-0.5, var9, -0.5, 0.5, var9 + 1.0, 0.5, var4), EndPillarGrids.Material.BEDROCK));
      if (var1 == 1 || var1 == 2) {
         double var23 = -2.5;
         double var13 = 2.5;
         double var15 = 0.125;
         int[] var20;
         int var19 = (var20 = new int[]{-1, 1}).length;

         for (int var18 = 0; var18 < var19; var18++) {
            int var17 = var20[var18];
            double var21 = var17 * 2;
            var8.add(
               new EndPillarGrids.Piece(orientedBox(var21 - var15, var9, var23, var21 + var15, var9 + 3.0, var13, var4), EndPillarGrids.Material.IRON_BARS)
            );
            var8.add(
               new EndPillarGrids.Piece(orientedBox(var23, var9, var21 - var15, var13, var9 + 3.0, var21 + var15, var4), EndPillarGrids.Material.IRON_BARS)
            );
         }

         var8.add(new EndPillarGrids.Piece(orientedBox(var23, var9 + 3.0, var23, var13, var9 + 3.0 + var15, var13, var4), EndPillarGrids.Material.IRON_BARS));
      }

      return new EndPillarGrids.Pillar(var7, var4, var2, List.copyOf(var8));
   }

   private static AABB orientedBox(double var0, double var2, double var4, double var6, double var8, double var10, int var12) {
      return new AABB(var0, var12 * var2, var12 * var4, var6, var12 * var8, var12 * var10);
   }

   public static double angle(double var0) {
      return var0 % 9600.0 * 6.544984694978735E-4;
   }

   public static Vec3 rotate(Vec3 var0, double var1) {
      double var3 = Math.sin(var1);
      double var5 = Math.cos(var1);
      return new Vec3(var0.x * var5 + var0.z * var3, var0.y, -var0.x * var3 + var0.z * var5);
   }

   public static Vec3 storage(SeamLayout var0, int var1, Vec3 var2) {
      int[] var3 = var0.rotation(var1);
      return new Vec3(
         var3[0] * var2.x + var3[3] * var2.y + var3[6] * var2.z + var0.offsetX(var1) + 0.5,
         var3[1] * var2.x + var3[4] * var2.y + var3[7] * var2.z + var0.offsetY(var1) + 0.5,
         var3[2] * var2.x + var3[5] * var2.y + var3[8] * var2.z + var0.offsetZ(var1) + 0.5
      );
   }

   private static boolean nearRing(SeamLayout var0, int var1, AABB var2) {
      Vec3 var3 = var2.getCenter();
      Vec3 var4 = var0.cubeOffset(var1, var3.x, var3.y, var3.z);
      double var5 = Math.max(var2.getXsize(), Math.max(var2.getYsize(), var2.getZsize())) * 0.5;
      double var7 = Math.max(0.0, 88.0 - var5 - 8.0);
      double var9 = 88.0 + var5 + 8.0;
      double var11 = var4.horizontalDistanceSqr();
      return var11 >= var7 * var7 && var11 <= var9 * var9 && Math.abs(var4.y) <= var5 + 26.0;
   }

   public static List<VoxelShape> addCollisions(SeamLayout var0, int var1, AABB var2, double var3, List<VoxelShape> var5) {
      if (!nearRing(var0, var1, var2)) {
         return var5;
      }

      EndPillarGrids.Frame var6 = COLLISIONS.get().at(var0, var3);
      List var7 = var5;

      for (int var8 = 0; var8 < 10; var8++) {
         EndPillarGrids.PillarFrame var9 = var6.pillar(var1, var8);
         if (var2.intersects(var9.bounds)) {
            for (EndPillarGrids.Collider var10 : var9.near(var2)) {
               if (var7 == var5) {
                  var7 = new ArrayList(var5);
               }

               var7.add(var10.shape());
            }
         }
      }

      return var7;
   }

   public static Vec3 carry(SeamLayout var0, int var1, AABB var2, double var3) {
      if (!nearRing(var0, var1, var2)) {
         return Vec3.ZERO;
      }

      EndPillarGrids.CollisionFrames var5 = COLLISIONS.get();
      EndPillarGrids.Frame var6 = var5.at(var0, var3);
      EndPillarGrids.Frame var7 = var5.at(var0, var3 - 1.0);
      AABB var8 = new AABB(var2.minX + 0.015, var2.minY - 0.08, var2.minZ + 0.015, var2.maxX - 0.015, var2.minY + 0.012, var2.maxZ - 0.015);
      Vec3 var9 = var2.getCenter();
      Vec3 var10 = var0.cubeOffset(var1, var9.x, var9.y, var9.z);
      Vec3 var11 = storage(var0, var1, rotate(var10, 6.544984694978735E-4));
      Vec3 var12 = var11.subtract(var9);

      for (int var13 = 0; var13 < 10; var13++) {
         EndPillarGrids.PillarFrame var14 = var7.pillar(var1, var13);
         EndPillarGrids.PillarFrame var15 = var6.pillar(var1, var13);
         boolean var16 = false;
         if (var8.intersects(var14.bounds)) {
            for (EndPillarGrids.Collider var17 : var14.near(var8)) {
               if (Math.abs(var17.box.maxY - var2.minY) <= 0.08) {
                  var16 = true;
                  break;
               }
            }
         }

         Vec3 var28 = var16 ? var12 : Vec3.ZERO;
         AABB var29 = var2.move(var28);
         if (!var15.bounds.intersects(var29)) {
            if (var16) {
               return var28;
            }
         } else {
            Axis var19 = Direction.getNearest(var12).getAxis();
            double var20 = var12.get(var19);
            double var22 = 0.0;

            for (EndPillarGrids.Collider var24 : var15.near(var29)) {
               double var26 = var20 >= 0.0 ? var24.box.max(var19) - var29.min(var19) : var29.max(var19) - var24.box.min(var19);
               var22 = Math.max(var22, var26);
            }

            if (var22 > 0.0 && var22 <= 0.38) {
               double var30 = Math.copySign(var22 + 1.0E-5, var20);

               return switch (var19) {
                  case X -> var28.add(var30, 0.0, 0.0);
                  case Y -> var28.add(0.0, var30, 0.0);
                  case Z -> var28.add(0.0, 0.0, var30);
                  default -> throw new MatchException(null, null);
               };
            }

            if (var16) {
               return var28;
            }
         }
      }

      return Vec3.ZERO;
   }

   private static final class Collider {
      private final AABB box;
      private VoxelShape shape;

      Collider(AABB var1) {
         this.box = var1;
      }

      VoxelShape shape() {
         if (this.shape == null) {
            this.shape = Shapes.create(this.box);
         }

         return this.shape;
      }
   }

   private static final class CollisionFrames {
      private EndPillarGrids.Frame newest;
      private EndPillarGrids.Frame previous;

      EndPillarGrids.Frame at(SeamLayout var1, double var2) {
         if (this.newest != null && this.newest.layout == var1 && this.newest.tick == var2) {
            return this.newest;
         }

         if (this.previous != null && this.previous.layout == var1 && this.previous.tick == var2) {
            return this.previous;
         }

         EndPillarGrids.Frame var4 = new EndPillarGrids.Frame(var1, var2);
         if (this.newest != null && var2 < this.newest.tick) {
            this.previous = var4;
         } else {
            this.previous = this.newest;
            this.newest = var4;
         }

         return var4;
      }
   }

   private static final class Frame {
      private final SeamLayout layout;
      private final double tick;
      private final double cosine;
      private final double sine;
      private final Map<Integer, EndPillarGrids.PillarFrame> pillars = new HashMap<>();

      Frame(SeamLayout var1, double var2) {
         this.layout = var1;
         this.tick = var2;
         this.cosine = Math.cos(EndPillarGrids.angle(var2));
         this.sine = Math.sin(EndPillarGrids.angle(var2));
      }

      EndPillarGrids.PillarFrame pillar(int var1, int var2) {
         return this.pillars.computeIfAbsent(var1 * 10 + var2, var3 -> new EndPillarGrids.PillarFrame(this, var1, EndPillarGrids.pillar(var2)));
      }
   }

   public record Grid(List<EndPillarGrids.Pillar> pillars) {
   }

   public enum Material {
      OBSIDIAN,
      BEDROCK,
      IRON_BARS;
   }

   public record Piece(AABB bounds, EndPillarGrids.Material material) {
   }

   private static final class PieceFrame {
      private final AABB bounds;
      private EndPillarGrids.Collider[] colliders;

      PieceFrame(AABB var1) {
         this.bounds = var1;
      }
   }

   public record Pillar(Vec3 centre, int direction, int height, List<EndPillarGrids.Piece> pieces) {
      public Vec3 crystalFeet() {
         return this.centre.add(0.0, this.direction * (this.height * 0.5 + 1.0) - (this.direction < 0 ? 2 : 0), 0.0);
      }
   }

   private static final class PillarFrame {
      private final EndPillarGrids.Frame frame;
      private final int[] axes;
      private final Vec3 centre;
      private final AABB bounds;
      private final List<EndPillarGrids.Piece> pieces;
      private final EndPillarGrids.PieceFrame[] cells;

      PillarFrame(EndPillarGrids.Frame var1, int var2, EndPillarGrids.Pillar var3) {
         this.frame = var1;
         this.pieces = var3.pieces;
         this.cells = new EndPillarGrids.PieceFrame[this.pieces.size()];
         this.axes = var1.layout.rotation(var2);
         Vec3 var4 = var3.centre;
         this.centre = EndPillarGrids.storage(
            var1.layout, var2, new Vec3(var4.x * var1.cosine + var4.z * var1.sine, var4.y, -var4.x * var1.sine + var4.z * var1.cosine)
         );
         this.bounds = this.rotatedBounds(-6.0, -25.0, -6.0, 6.0, 25.0, 6.0);
      }

      List<EndPillarGrids.Collider> near(AABB var1) {
         ArrayList var2 = new ArrayList();

         for (int var3 = 0; var3 < this.cells.length; var3++) {
            EndPillarGrids.PieceFrame var4 = this.cells[var3];
            AABB var5 = this.pieces.get(var3).bounds;
            if (var4 == null) {
               var4 = new EndPillarGrids.PieceFrame(this.rotatedBounds(var5.minX, var5.minY, var5.minZ, var5.maxX, var5.maxY, var5.maxZ));
               this.cells[var3] = var4;
            }

            if (var1.intersects(var4.bounds)) {
               if (var4.colliders == null) {
                  int var6 = Math.min(Math.abs(this.frame.sine), Math.abs(this.frame.cosine)) < 1.0E-7 ? 1 : 4;
                  var4.colliders = new EndPillarGrids.Collider[var6 * var6];
                  double var7 = var5.getXsize() / var6;
                  double var9 = var5.getZsize() / var6;

                  for (int var11 = 0; var11 < var6; var11++) {
                     for (int var12 = 0; var12 < var6; var12++) {
                        double var13 = var5.minX + var11 * var7;
                        double var15 = var5.minZ + var12 * var9;
                        var4.colliders[var11 * var6 + var12] = new EndPillarGrids.Collider(
                           this.rotatedBounds(var13, var5.minY, var15, var13 + var7, var5.maxY, var15 + var9)
                        );
                     }
                  }
               }

               EndPillarGrids.Collider[] var19 = var4.colliders;
               int var8 = var4.colliders.length;

               for (int var18 = 0; var18 < var8; var18++) {
                  EndPillarGrids.Collider var17 = var19[var18];
                  if (var1.intersects(var17.box)) {
                     var2.add(var17);
                  }
               }
            }
         }

         return var2;
      }

      private AABB rotatedBounds(double var1, double var3, double var5, double var7, double var9, double var11) {
         double var13 = (var1 + var7) * 0.5;
         double var15 = (var3 + var9) * 0.5;
         double var17 = (var5 + var11) * 0.5;
         int[] var19 = this.axes;
         double var20 = this.frame.cosine;
         double var22 = this.frame.sine;
         double var24 = (var7 - var1) * 0.5;
         double var26 = (var9 - var3) * 0.5;
         double var28 = (var11 - var5) * 0.5;
         double var30 = var20 * var13 + var22 * var17;
         double var32 = -var22 * var13 + var20 * var17;
         double var34 = Math.abs(var20) * var24 + Math.abs(var22) * var28;
         double var36 = Math.abs(var22) * var24 + Math.abs(var20) * var28;
         double var38 = this.centre.x + var19[0] * var30 + var19[3] * var15 + var19[6] * var32;
         double var40 = this.centre.y + var19[1] * var30 + var19[4] * var15 + var19[7] * var32;
         double var42 = this.centre.z + var19[2] * var30 + var19[5] * var15 + var19[8] * var32;
         double var44 = Math.abs(var19[0]) * var34 + Math.abs(var19[3]) * var26 + Math.abs(var19[6]) * var36;
         double var46 = Math.abs(var19[1]) * var34 + Math.abs(var19[4]) * var26 + Math.abs(var19[7]) * var36;
         double var48 = Math.abs(var19[2]) * var34 + Math.abs(var19[5]) * var26 + Math.abs(var19[8]) * var36;
         return new AABB(var38 - var44, var40 - var46, var42 - var48, var38 + var44, var40 + var46, var42 + var48);
      }
   }
}
