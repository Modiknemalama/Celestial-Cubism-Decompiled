package dev.cubism.worldgen.structure;

import dev.cubism.cube.SeamLayout;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.WeakHashMap;
import net.minecraft.core.Holder;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.chunk.ChunkGeneratorStructureState;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.level.levelgen.structure.BuiltinStructures;
import net.minecraft.world.level.levelgen.structure.Structure;
import net.minecraft.world.level.levelgen.structure.StructurePiece;
import net.minecraft.world.level.levelgen.structure.StructureSet;
import net.minecraft.world.level.levelgen.structure.StructureStart;
import net.minecraft.world.level.levelgen.structure.StructureType;
import net.minecraft.world.level.levelgen.structure.StructureSet.StructureSelectionEntry;
import net.minecraft.world.level.levelgen.structure.pieces.PiecesContainer;
import net.minecraft.world.level.levelgen.structure.pieces.StructurePieceType;
import net.minecraft.world.level.levelgen.structure.placement.StructurePlacement;
import org.jspecify.annotations.Nullable;

public final class StructureMargins {
   public static final int NONE = -1;
   private static final int DEFAULT = 40;
   private static final int MONUMENT = 45;
   private static final int MANSION = 86;
   private static final Map<StructurePlacement, Integer> MARGINS = Collections.synchronizedMap(new WeakHashMap<>());
   private static final Map<ChunkGeneratorStructureState, SeamLayout> CUBE_STATES = Collections.synchronizedMap(new WeakHashMap<>());
   public static final int MAX_INWARD = 4;
   private static final int MINESHAFT_TOP = 53;

   private StructureMargins() {
   }

   public static @Nullable SeamLayout layout(ChunkGeneratorStructureState var0) {
      return CUBE_STATES.get(var0);
   }

   public static void register(ChunkGeneratorStructureState var0, SeamLayout var1) {
      CUBE_STATES.put(var0, var1);

      for (Holder var2 : var0.possibleStructureSets()) {
         int var4 = -1;

         for (StructureSelectionEntry var5 : ((StructureSet)var2.value()).structures()) {
            var4 = Math.max(var4, of(var5.structure()));
         }

         MARGINS.put(((StructureSet)var2.value()).placement(), var4);
      }
   }

   public static int of(StructurePlacement var0) {
      return MARGINS.getOrDefault(var0, -1);
   }

   public static int of(Holder<Structure> var0) {
      StructureType var1 = ((Structure)var0.value()).type();
      if (var1 == StructureType.JIGSAW
         || var1 == StructureType.MINESHAFT
         || var1 == StructureType.FORTRESS
         || var1 == StructureType.STRONGHOLD
         || var1 == StructureType.BURIED_TREASURE) {
         return -1;
      } else if (var0.is(BuiltinStructures.OCEAN_MONUMENT)) {
         return 45;
      } else {
         return var0.is(BuiltinStructures.WOODLAND_MANSION) ? 86 : 40;
      }
   }

   public static int faceReach(SeamLayout var0) {
      return var0.nether ? var0.radius + var0.openHeight / 2 : var0.radius;
   }

   public static ChunkPos squeeze(SeamLayout var0, int var1, ChunkPos var2) {
      int var3 = var2.getMiddleBlockX();
      int var4 = var2.getMiddleBlockZ();
      int var5 = faceReach(var0);
      if (var0.inRegion(var3, var4) && var1 < var5) {
         int var6 = var0.offsetX(var0.faceIndexAt(var3));
         double var7 = (double)(var5 - var1) / (var0.spacing / 2);
         int var9 = Math.floorDiv(var6 + (int)Math.round((var3 - var6) * var7), 16);
         int var10 = Math.floorDiv((int)Math.round(var4 * var7), 16);
         return var9 == var2.x && var10 == var2.z ? var2 : new ChunkPos(var9, var10);
      } else {
         return var2;
      }
   }

   public static int maxSqueeze(SeamLayout var0, int var1) {
      return Math.max(0, var0.spacing / 2 - (faceReach(var0) - var1));
   }

   public static ChunkPos inward(SeamLayout var0, BoundingBox var1, ChunkPos var2, int var3) {
      int var4 = var0.offsetX(var0.faceIndexAt(var2.getMiddleBlockX()));
      int var5 = var0.nether ? var1.minY() - var0.centerY : Math.min(var0.radius, var1.minY() - var0.centerY);
      int var6 = var1.maxX() - var4 > var5 ? -1 : (var1.minX() - var4 < -var5 ? 1 : 0);
      int var7 = var1.maxZ() > var5 ? -1 : (var1.minZ() < -var5 ? 1 : 0);
      return new ChunkPos(var2.x + var6 * var3, var2.z + var7 * var3);
   }

   public static @Nullable StructureStart settle(SeamLayout var0, Holder<Structure> var1, StructureStart var2) {
      StructureType var3 = ((Structure)var1.value()).type();
      if (var3 == StructureType.FORTRESS && var0.nether) {
         List<StructurePiece> var10 = var2.getPieces();
         StructurePiece var11 = var10.stream().filter(var0x -> var0x.getType() == StructurePieceType.NETHER_FORTRESS_MONSTER_THRONE).findFirst().orElse(null);
         return var11 != null && placeRoom(var0, var10, var11.getBoundingBox(), var2.getChunkPos(), 0, 0) ? var2 : null;
      } else if (var3 != StructureType.MINESHAFT && var3 != StructureType.STRONGHOLD) {
         return fits(var0, var1, var2) ? var2 : null;
      } else {
         List<StructurePiece> var4 = var2.getPieces();
         BoundingBox var5 = StructurePiece.createBoundingBox(var4.stream());
         int var6 = var0.centerY + var0.innerBedrockRadius + 1;
         if (var3 == StructureType.MINESHAFT) {
            return lift(var0, var4, ((StructurePiece)var4.getFirst()).getBoundingBox(), var5, var6) ? var2 : null;
         } else if (lift(var0, var4, var5, var5, var6)) {
            return var2;
         } else {
            StructurePiece var7 = var4.stream().filter(var0x -> var0x.getType() == StructurePieceType.STRONGHOLD_PORTAL_ROOM).findFirst().orElse(null);
            BoundingBox var8 = var7 == null ? null : var7.getBoundingBox();
            if (var8 != null && placeRoom(var0, var4, var8, var2.getChunkPos(), Math.max(0, var6 + 1 - var8.minY()), 53 - var8.maxY())) {
               List<StructurePiece> var9 = var4.stream().filter(var3x -> {
                  BoundingBox var4x = var3x.getBoundingBox();
                  return var3x == var7 || var4x.minY() > var6 && var4x.maxY() <= 53 && WholeRooms.inWedge(var0, var4x);
               }).toList();
               return new StructureStart((Structure)var1.value(), var2.getChunkPos(), var2.getReferences(), new PiecesContainer(var9));
            } else {
               return null;
            }
         }
      }
   }

   private static boolean placeRoom(SeamLayout var0, List<StructurePiece> var1, BoundingBox var2, ChunkPos var3, int var4, int var5) {
      int var6 = var0.offsetX(var0.faceIndexAt(var3.getMiddleBlockX()));

      for (int var7 = var4; var7 <= Math.max(var4, var5); var7++) {
         int var8 = var2.minY() + var7 - var0.centerY;
         int var9 = (var0.nether ? var8 : Math.min(var0.radius, var8)) - 1;
         int var10 = shift(var2.minX() - var6, var2.maxX() - var6, var9);
         int var11 = shift(var2.minZ(), var2.maxZ(), var9);
         if (var10 != Integer.MIN_VALUE && var11 != Integer.MIN_VALUE) {
            BoundingBox var12 = var2.moved(var10, var7, var11);
            if (WholeRooms.inWedge(var0, var12)) {
               for (StructurePiece var13 : var1) {
                  var13.move(var10, var7, var11);
               }

               return true;
            }
         }
      }

      return false;
   }

   private static int shift(int var0, int var1, int var2) {
      if (var1 - var0 > 2 * var2) {
         return Integer.MIN_VALUE;
      } else {
         return var0 < -var2 ? -var2 - var0 : (var1 > var2 ? var2 - var1 : 0);
      }
   }

   private static boolean lift(SeamLayout var0, List<StructurePiece> var1, BoundingBox var2, BoundingBox var3, int var4) {
      int var5 = var0.nether ? 0 : Math.max(0, var4 + 1 - var3.minY());

      for (int var6 = var5; var6 <= Math.max(var5, 53 - var3.maxY()); var6++) {
         if (WholeRooms.inWedge(var0, new BoundingBox(var2.minX(), var2.minY() + var6, var2.minZ(), var2.maxX(), var2.minY() + var6, var2.maxZ()))) {
            if (var6 > 0) {
               for (StructurePiece var7 : var1) {
                  var7.move(0, var6, 0);
               }
            }

            return true;
         }
      }

      return false;
   }

   public static boolean fits(SeamLayout var0, Holder<Structure> var1, StructureStart var2) {
      if (var1.is(BuiltinStructures.ANCIENT_CITY)) {
         List var6 = var2.getPieces();
         return var6.isEmpty() || WholeRooms.inWedge(var0, ((StructurePiece)var6.getFirst()).getBoundingBox());
      }

      if (of(var1) == -1) {
         return true;
      }

      int var3 = var0.offsetX(var0.faceIndexAt(var2.getChunkPos().getMiddleBlockX()));
      BoundingBox var4 = var2.getBoundingBox();
      boolean var5 = var0.nether
         || var4.minX() >= var3 - var0.radius && var4.maxX() <= var3 + var0.radius && var4.minZ() >= -var0.radius && var4.maxZ() <= var0.radius;
      return var5 && WholeRooms.inWedge(var0, var4);
   }
}
