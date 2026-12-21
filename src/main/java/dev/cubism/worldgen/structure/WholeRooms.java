package dev.cubism.worldgen.structure;

import dev.cubism.cube.SeamLayout;
import java.util.List;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.level.levelgen.structure.PoolElementStructurePiece;
import net.minecraft.world.level.levelgen.structure.StructurePiece;
import net.minecraft.world.level.levelgen.structure.StructureStart;
import net.minecraft.world.level.levelgen.structure.pieces.PiecesContainer;
import net.minecraft.world.level.levelgen.structure.pools.SinglePoolElement;
import net.minecraft.world.level.levelgen.structure.pools.StructurePoolElement;

public final class WholeRooms {
   private static final int SMALL_HEIGHT = 4;
   private static final String[] PASSAGES = new String[]{
      "trial_chambers/corridor/", "trial_chambers/hallway/", "ancient_city/walls/", "ancient_city/city_center/walls/", "ancient_city/city/entrance/"
   };
   private static final int FLAT_HEIGHT = 3;
   private static final int MAX_NUDGE = 4;

   private WholeRooms() {
   }

   public static boolean refusesChild(SeamLayout var0, StructurePoolElement var1, BoundingBox var2, BoundingBox var3, BoundingBox var4) {
      if (var0.splitsAtEdge(var2, var3.getYSpan() > 3)) {
         return true;
      }

      int var5 = var0.hingeDepth((var0.nether ? var2 : var4).getCenter().getY());
      return var5 != 0 && isRoom(var1, var2) && !onOneFace(var0, var2, var5);
   }

   public static StructureStart offEdge(SeamLayout var0, StructureStart var1) {
      List<StructurePiece> var2 = var1.getPieces();
      if (var2.isEmpty()) {
         return var1;
      }

      BoundingBox var3 = ((StructurePiece)var2.getFirst()).getBoundingBox();
      if (!var0.splitsAtEdge(var3, var3.getYSpan() > 3)) {
         return var1;
      }

      int var4 = var0.offsetX(var0.faceIndexAt((var3.minX() + var3.maxX()) / 2));
      int var5 = nudge(var3.minX() - var4, var3.maxX() - var4, var0.radius);
      int var6 = nudge(var3.minZ(), var3.maxZ(), var0.radius);
      if (var5 == 0 && var6 == 0) {
         return var1;
      }

      for (StructurePiece var7 : var2) {
         BoundingBox var9 = var7.getBoundingBox().moved(var5, 0, var6);
         if (var0.splitsAtEdge(var9, var9.getYSpan() > 3)) {
            return var1;
         }
      }

      var2.forEach(var2x -> var2x.move(var5, 0, var6));
      return new StructureStart(var1.getStructure(), var1.getChunkPos(), var1.getReferences(), new PiecesContainer(var2));
   }

   private static int nudge(int var0, int var1, int var2) {
      int var3;
      if (var0 <= var2 && var1 > var2) {
         int var6 = var2 - var0 + 1;
         int var7 = var1 - var2;
         var3 = var7 >= var6 ? var6 : -var7;
      } else {
         if (var1 < -var2 || var0 >= -var2) {
            return 0;
         }

         int var4 = var1 + var2 + 1;
         int var5 = -var2 - var0;
         var3 = var5 >= var4 ? -var4 : var5;
      }

      return Math.abs(var3) <= 4 ? var3 : 0;
   }

   public static boolean isRoom(StructurePoolElement var0, BoundingBox var1) {
      if (var1.getYSpan() <= 4) {
         return false;
      } else if (!(var0 instanceof SinglePoolElement var2)) {
         return true;
      } else {
         String var3 = var2.template.left().<String>map(ResourceLocation::getPath).orElse("");
         if (var3.contains("/atrium/")) {
            return true;
         }

         String[] var7 = PASSAGES;
         int var6 = PASSAGES.length;

         for (int var5 = 0; var5 < var6; var5++) {
            String var4 = var7[var5];
            if (var3.startsWith(var4)) {
               return false;
            }
         }

         return true;
      }
   }

   public static boolean isRoom(StructurePiece var0) {
      return var0 instanceof PoolElementStructurePiece var1 && isRoom(var1.getElement(), var0.getBoundingBox());
   }

   public static boolean onOneFace(SeamLayout var0, BoundingBox var1, int var2) {
      int var3 = var0.faceIndexAt((var1.minX() + var1.maxX()) / 2);
      int var4 = (var1.minX() + var1.maxX()) / 2 - var0.offsetX(var3);
      int var5 = (var1.minZ() + var1.maxZ()) / 2;
      int var6 = Math.abs(var4) >= Math.abs(var5) ? (var4 > 0 ? 0 : 1) : (var5 > 0 ? 2 : 3);
      BoundingBox var7 = var0.fold.get(var3, var6).atDepth(var2).apply(var1);
      return inWedge(var0, var1) ^ inWedge(var0, var7);
   }

   public static boolean inWedge(SeamLayout var0, BoundingBox var1) {
      int[] var5;
      int var4 = (var5 = new int[]{var1.minY(), var1.maxY()}).length;

      for (int var3 = 0; var3 < var4; var3++) {
         int var2 = var5[var3];
         int[] var9;
         int var8 = (var9 = new int[]{var1.minX(), var1.maxX()}).length;

         for (int var7 = 0; var7 < var8; var7++) {
            int var6 = var9[var7];
            int[] var13;
            int var12 = (var13 = new int[]{var1.minZ(), var1.maxZ()}).length;

            for (int var11 = 0; var11 < var12; var11++) {
               int var10 = var13[var11];
               if (!var0.insideWedge(var6, var2, var10)) {
                  return false;
               }
            }
         }
      }

      return true;
   }
}
