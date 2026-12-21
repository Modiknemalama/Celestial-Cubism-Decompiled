package dev.cubism.worldgen.structure;

import dev.cubism.cube.SeamLayout;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.levelgen.structure.BoundingBox;

public final class SeamFold {
   public static final int EDGES = 4;
   private final SeamLayout layout;
   private final SeamFold.Fold[][] folds = new SeamFold.Fold[SeamLayout.FACES.length][4];

   public SeamFold(SeamLayout var1) {
      this.layout = var1;

      for (int var2 = 0; var2 < SeamLayout.FACES.length; var2++) {
         for (int var3 = 0; var3 < 4; var3++) {
            this.folds[var2][var3] = this.build(var2, var3);
         }
      }
   }

   public SeamFold.Fold get(int var1, int var2) {
      return this.folds[var1][var2];
   }

   private SeamFold.Fold build(int var1, int var2) {
      int[] var3 = this.raw(var1, var2, this.layout.offsetX(var1), 0);
      int[] var4 = this.raw(var1, var2, this.layout.offsetX(var1) + 1, 0);
      int[] var5 = this.raw(var1, var2, this.layout.offsetX(var1), 1);
      int var6 = this.layout.offsetX(var1);
      int var7 = var4[0] - var3[0];
      int var8 = var4[1] - var3[1];
      int var9 = var5[0] - var3[0];
      int var10 = var5[1] - var3[1];
      int var11 = var3[0] - var7 * var6;
      int var12 = var3[1] - var8 * var6;
      int var13 = this.target(var1, var2);
      int var14 = this.layout.radius;
      int[] var15 = this.layout.rotation(var13);
      int[] var16 = this.layout.rotation(var1);
      int[] var17 = new int[]{var16[1], var16[4], var16[7]};
      int var18 = this.layout.offsetX(var13);
      int var19 = this.layout.nether ? this.layout.openHeight : 0;
      int[] var20 = this.range(var17, var15[0], var15[3], var15[6], var14, var19);
      int[] var21 = this.range(var17, var15[2], var15[5], var15[8], var14, var19);
      BoundingBox var22 = new BoundingBox(var18 + var20[0], 0, var21[0], var18 + var20[1], 0, var21[1]);
      int[] var23 = new int[]{var15[0], var15[3], var15[6]};
      int[] var24 = new int[]{var15[2], var15[5], var15[8]};
      return new SeamFold.Fold(var1, var2, var13, new int[]{var7, var9, var8, var10, var11, var12}, dot(var17, var23), dot(var17, var24), var22);
   }

   private int[] range(int[] var1, int var2, int var3, int var4, int var5, int var6) {
      int var7 = var1[0] * var2 + var1[1] * var3 + var1[2] * var4;
      if (var7 == 0) {
         return new int[]{-var5 - var6, var5 + var6};
      } else {
         return var7 > 0 ? new int[]{-var5, var5 - 1 + var6} : new int[]{-(var5 - 1) - var6, var5};
      }
   }

   private int[] edgeDirection(int[] var1, int var2) {
      return switch (var2) {
         case 0 -> new int[]{var1[0], var1[3], var1[6]};
         case 1 -> new int[]{-var1[0], -var1[3], -var1[6]};
         case 2 -> new int[]{var1[2], var1[5], var1[8]};
         default -> new int[]{-var1[2], -var1[5], -var1[8]};
      };
   }

   private int target(int var1, int var2) {
      int[] var3 = this.edgeDirection(this.layout.rotation(var1), var2);

      for (int var4 = 0; var4 < SeamLayout.FACES.length; var4++) {
         int[] var5 = this.layout.rotation(var4);
         if (var5[1] == var3[0] && var5[4] == var3[1] && var5[7] == var3[2]) {
            return var4;
         }
      }

      throw new IllegalStateException("No face over edge " + var2 + " of face " + var1);
   }

   private int[] raw(int var1, int var2, int var3, int var4) {
      int var5 = this.layout.radius;
      int[] var6 = this.layout.rotation(var1);
      int var7 = this.target(var1, var2);
      int[] var8 = this.layout.rotation(var7);
      int var9 = var3 - this.layout.offsetX(var1);
      int[] var10 = new int[]{var6[1], var6[4], var6[7]};
      int[] var11;
      int var12;
      int var13;
      if (var2 < 2) {
         var12 = var2 == 0 ? var9 : -var9;
         var11 = new int[]{var6[2], var6[5], var6[8]};
         var13 = var4;
      } else {
         var12 = var2 == 2 ? var4 : -var4;
         var11 = new int[]{var6[0], var6[3], var6[6]};
         var13 = var9;
      }

      int var14 = 2 * var5 - var12;
      int[] var15 = new int[]{var8[0], var8[3], var8[6]};
      int[] var16 = new int[]{var8[2], var8[5], var8[8]};
      int var17 = var14 * dot(var10, var15) + var13 * dot(var11, var15);
      int var18 = var14 * dot(var10, var16) + var13 * dot(var11, var16);
      return new int[]{this.layout.offsetX(var7) + var17, var18};
   }

   private static int dot(int[] var0, int[] var1) {
      return var0[0] * var1[0] + var0[1] * var1[1] + var0[2] * var1[2];
   }

   public static final class Fold {
      public final int from;
      public final int edge;
      public final int to;
      private final int a;
      private final int b;
      private final int c;
      private final int d;
      private final int tx;
      private final int tz;
      private final int upX;
      private final int upZ;
      private final BoundingBox strip;

      private Fold(int var1, int var2, int var3, int[] var4, int var5, int var6, BoundingBox var7) {
         this.from = var1;
         this.edge = var2;
         this.to = var3;
         this.a = var4[0];
         this.b = var4[1];
         this.c = var4[2];
         this.d = var4[3];
         this.tx = var4[4];
         this.tz = var4[5];
         this.upX = var5;
         this.upZ = var6;
         this.strip = var7;
      }

      public SeamFold.Fold atDepth(int var1) {
         return var1 == 0
            ? this
            : new SeamFold.Fold(
               this.from,
               this.edge,
               this.to,
               new int[]{this.a, this.b, this.c, this.d, this.tx - 2 * var1 * this.upX, this.tz - 2 * var1 * this.upZ},
               this.upX,
               this.upZ,
               this.strip
            );
      }

      public int x(int var1, int var2) {
         return this.a * var1 + this.b * var2 + this.tx;
      }

      public int z(int var1, int var2) {
         return this.c * var1 + this.d * var2 + this.tz;
      }

      public BlockPos apply(BlockPos var1) {
         return new BlockPos(this.x(var1.getX(), var1.getZ()), var1.getY(), this.z(var1.getX(), var1.getZ()));
      }

      public BlockPos inverse(BlockPos var1) {
         int var2 = var1.getX() - this.tx;
         int var3 = var1.getZ() - this.tz;
         return new BlockPos(this.a * var2 + this.c * var3, var1.getY(), this.b * var2 + this.d * var3);
      }

      public BoundingBox apply(BoundingBox var1) {
         int var2 = this.x(var1.minX(), var1.minZ());
         int var3 = this.x(var1.maxX(), var1.maxZ());
         int var4 = this.z(var1.minX(), var1.minZ());
         int var5 = this.z(var1.maxX(), var1.maxZ());
         return new BoundingBox(Math.min(var2, var3), var1.minY(), Math.min(var4, var5), Math.max(var2, var3), var1.maxY(), Math.max(var4, var5));
      }

      public Rotation rotation() {
         if (this.a == 1) {
            return Rotation.NONE;
         } else if (this.a == -1) {
            return Rotation.CLOCKWISE_180;
         } else {
            return this.c == 1 ? Rotation.CLOCKWISE_90 : Rotation.COUNTERCLOCKWISE_90;
         }
      }

      public BoundingBox strip(int var1, int var2) {
         return new BoundingBox(this.strip.minX(), var1, this.strip.minZ(), this.strip.maxX(), var2, this.strip.maxZ());
      }
   }
}
