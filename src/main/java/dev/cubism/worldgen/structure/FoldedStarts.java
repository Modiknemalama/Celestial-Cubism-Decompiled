package dev.cubism.worldgen.structure;

import com.mojang.serialization.Codec;
import dev.cubism.cube.SeamLayout;
import dev.cubism.debug.StructureAudit;
import dev.cubism.mixin.structure.PoolElementStructurePieceAccessor;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.WeakHashMap;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.Predicate;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Holder;
import net.minecraft.core.RegistryAccess;
import net.minecraft.core.SectionPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtOps;
import net.minecraft.nbt.Tag;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.LevelHeightAccessor;
import net.minecraft.world.level.StructureManager;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.chunk.ChunkAccess;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.chunk.ChunkGeneratorStructureState;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.levelgen.LegacyRandomSource;
import net.minecraft.world.level.levelgen.WorldgenRandom;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.level.levelgen.structure.PoolElementStructurePiece;
import net.minecraft.world.level.levelgen.structure.Structure;
import net.minecraft.world.level.levelgen.structure.StructurePiece;
import net.minecraft.world.level.levelgen.structure.StructureSet;
import net.minecraft.world.level.levelgen.structure.StructureStart;
import net.minecraft.world.level.levelgen.structure.StructureType;
import net.minecraft.world.level.levelgen.structure.StructureSet.StructureSelectionEntry;
import net.minecraft.world.level.levelgen.structure.pieces.PiecesContainer;
import net.minecraft.world.level.levelgen.structure.pieces.StructurePieceSerializationContext;
import net.minecraft.world.level.levelgen.structure.pieces.StructurePieceType;
import net.minecraft.world.level.levelgen.structure.pools.JigsawJunction;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructureTemplateManager;
import org.jspecify.annotations.Nullable;

public final class FoldedStarts {
   private static final int REACH = 128;
   private static final Set<StructurePieceType> MINESHAFT_PIECES = Set.of(
      StructurePieceType.MINE_SHAFT_CORRIDOR, StructurePieceType.MINE_SHAFT_CROSSING, StructurePieceType.MINE_SHAFT_ROOM, StructurePieceType.MINE_SHAFT_STAIRS
   );
   private static final Map<ChunkGeneratorStructureState, Map<Long, List<StructureStart>>> STARTS = Collections.synchronizedMap(new WeakHashMap<>());
   private static final int FLOOR_GAP = 6;

   private FoldedStarts() {
   }

   public static void addTo(
      ChunkGenerator var0, RegistryAccess var1, ChunkGeneratorStructureState var2, StructureManager var3, ChunkAccess var4, StructureTemplateManager var5
   ) {
      SeamLayout var6 = SeamLayout.of(var0);
      ChunkPos var7 = var4.getPos();
      if (var6 != null && var6.inRegion(var7.getMiddleBlockX(), var7.getMiddleBlockZ())) {
         int var8 = var6.faceIndexAt(var7.getMiddleBlockX());
         BlockPos var9 = new BlockPos(var7.getMiddleBlockX(), 0, var7.getMiddleBlockZ());

         for (int var10 = 0; var10 < SeamLayout.FACES.length; var10++) {
            for (int var11 = 0; var11 < 4; var11++) {
               SeamFold.Fold var12 = var6.fold.get(var10, var11);
               if (var12.to == var8) {
                  BoundingBox var13 = var12.strip(var4.getMinBuildHeight(), var4.getMaxBuildHeight() - 1);
                  if (var13.isInside(var9)) {
                     BlockPos var14 = var12.inverse(var9);
                     addFrom(var0, var1, var2, var3, var4, var5, var6, var12, var13, var14);
                  }
               }
            }
         }
      }
   }

   private static void addFrom(
      ChunkGenerator var0,
      RegistryAccess var1,
      ChunkGeneratorStructureState var2,
      StructureManager var3,
      ChunkAccess var4,
      StructureTemplateManager var5,
      SeamLayout var6,
      SeamFold.Fold var7,
      BoundingBox var8,
      BlockPos var9
   ) {
      int var10 = StructureMargins.faceReach(var6);
      int var11 = var6.offsetX(var7.from);
      SectionPos var12 = SectionPos.bottomOf(var4);
      int var13 = var6.nether ? -var6.openHeight : Math.min(var10, var6.surfaceY - var4.getMinBuildHeight());
      BlockPos var14 = new BlockPos(var4.getPos().getMiddleBlockX(), 0, var4.getPos().getMiddleBlockZ());
      BlockPos var15 = var7.atDepth(var13).inverse(var14);
      int var16 = Math.floorDiv(Math.min(var9.getX(), var15.getX()) - 128, 16);
      int var17 = Math.floorDiv(Math.max(var9.getX(), var15.getX()) + 128, 16);
      int var18 = Math.floorDiv(Math.min(var9.getZ(), var15.getZ()) - 128, 16);
      int var19 = Math.floorDiv(Math.max(var9.getZ(), var15.getZ()) + 128, 16);

      for (int var20 = var16; var20 <= var17; var20++) {
         for (int var21 = var18; var21 <= var19; var21++) {
            int var22 = var20 * 16 - var11;
            int var23 = var21 * 16;
            if (var22 >= -var10 && var22 < var10 && var23 >= -var10 && var23 < var10) {
               for (StructureStart var24 : startsOf(var0, var1, var2, var5, var4, var20, var21)) {
                  StructureStart var26 = copy(var24, var6, var7, var8, var4.getPos(), var1, var5);
                  if (var26 != null && var3.getStartForStructure(var12, var24.getStructure(), var4) == null) {
                     var3.setStartForStructure(var12, var24.getStructure(), var26, var4);
                  }
               }
            }
         }
      }
   }

   private static StructureStart copy(
      StructureStart var0, SeamLayout var1, SeamFold.Fold var2, BoundingBox var3, ChunkPos var4, RegistryAccess var5, StructureTemplateManager var6
   ) {
      SeamFold.Fold var7 = var2.atDepth(var1.hingeDepth(((StructurePiece)var0.getPieces().getFirst()).getBoundingBox().getCenter().getY()));
      List var8 = var1.nether ? crossingHinges(var0, var1, var2, var3) : List.of();
      ArrayList var9 = new ArrayList();
      BoundingBox var10 = null;

      for (StructurePiece var11 : var0.getPieces()) {
         SeamFold.Fold var13 = var1.nether ? var2.atDepth(nearest(var8, var1.hingeDepth(var11.getBoundingBox().getCenter().getY()))) : var7;
         BoundingBox var14 = var13.apply(var11.getBoundingBox());
         if (var14.intersects(var3) && (!var1.nether || reachesWedge(var1, var14))) {
            Object var15;
            if (var11 instanceof PoolElementStructurePiece var16) {
               var15 = copyOf(var16, var13, var6);
            } else {
               if (!MINESHAFT_PIECES.contains(var11.getType()) && var0.getStructure().type() != StructureType.FORTRESS) {
                  return null;
               }

               var15 = taggedCopyOf(var11, var14, var13, var5, var6);
            }

            if (StructureAudit.ENABLED) {
               StructureAudit.copied((StructurePiece)var15, var11, var13);
            }

            BoundingBox var17 = intersection(var14, var3);
            var10 = var10 == null ? var17 : var10.encapsulate(var17);
            var9.add(var15);
         }
      }

      if (var10 == null) {
         return null;
      }

      BlockPos var18 = var10.getCenter();
      if (!new ChunkPos(var18).equals(var4)) {
         return null;
      }

      StructureStart var19 = new StructureStart(var0.getStructure(), var4, 0, new PiecesContainer(var9));
      ((StartClip)(Object)var19).cubism$setClip(var3);
      return var19;
   }

   private static List<Integer> crossingHinges(StructureStart var0, SeamLayout var1, SeamFold.Fold var2, BoundingBox var3) {
      ArrayList<Integer> var4 = new ArrayList<>();

      for (StructurePiece var5 : var0.getPieces()) {
         int var7 = var1.hingeDepth(var5.getBoundingBox().getCenter().getY());
         BoundingBox var8 = var2.atDepth(var7).apply(var5.getBoundingBox());
         if (reachesWedge(var1, var5.getBoundingBox()) && var8.intersects(var3) && reachesWedge(var1, var8)) {
            var4.add(var7);
         }
      }

      var4.sort(Collections.reverseOrder());
      ArrayList<Integer> var9 = new ArrayList<>();

      for (int var10 : var4) {
         if (var9.isEmpty() || (Integer)var9.getLast() - var10 > 6) {
            var9.add(var10);
         }
      }

      return var9;
   }

   private static int nearest(List<Integer> var0, int var1) {
      int var2 = var1;
      int var3 = Integer.MAX_VALUE;

      for (int var4 : var0) {
         if (Math.abs(var4 - var1) < var3) {
            var2 = var4;
            var3 = Math.abs(var4 - var1);
         }
      }

      return var2;
   }

   private static PoolElementStructurePiece copyOf(PoolElementStructurePiece var0, SeamFold.Fold var1, StructureTemplateManager var2) {
      PoolElementStructurePieceAccessor var3 = (PoolElementStructurePieceAccessor)var0;
      BlockPos var4 = var1.apply(var0.getPosition());
      Rotation var5 = var0.getRotation().getRotated(var1.rotation());
      BoundingBox var6 = var1.apply(var0.getBoundingBox());
      PoolElementStructurePiece var7 = new PoolElementStructurePiece(
         var2, var0.getElement(), var4, var0.getGroundLevelDelta(), var5, var6, var3.cubism$liquidSettings()
      );

      for (JigsawJunction var8 : var0.getJunctions()) {
         BlockPos var10 = var1.apply(new BlockPos(var8.getSourceX(), 0, var8.getSourceZ()));
         var7.addJunction(new JigsawJunction(var10.getX(), var8.getSourceGroundY(), var10.getZ(), var8.getDeltaY(), var8.getDestProjection()));
      }

      return var7;
   }

   private static StructurePiece taggedCopyOf(StructurePiece var0, BoundingBox var1, SeamFold.Fold var2, RegistryAccess var3, StructureTemplateManager var4) {
      StructurePieceSerializationContext var5 = new StructurePieceSerializationContext(null, var3, var4);
      CompoundTag var6 = var0.createTag(var5);
      var6.put("BB", (Tag)BoundingBox.CODEC.encodeStart(NbtOps.INSTANCE, var1).getOrThrow());
      int var7 = var6.contains("O", 3) ? var6.getInt("O") : -1;
      if (var7 != -1) {
         var6.putInt("O", var2.rotation().rotate(Direction.from2DDataValue(var7)).get2DDataValue());
      }

      if (var6.contains("D", 3)) {
         Direction var8 = Direction.from2DDataValue(var6.getInt("D"));
         var6.putInt("D", var2.rotation().rotate(var8).get2DDataValue());
      }

      if (var6.contains("Entrances", 9)) {
         Codec<List<BoundingBox>> var9 = BoundingBox.CODEC.listOf();
         var9.parse(NbtOps.INSTANCE, var6.get("Entrances"))
            .result()
            .ifPresent(var3x -> var6.put("Entrances", (Tag)var9.encodeStart(NbtOps.INSTANCE, var3x.stream().map(var2::apply).toList()).getOrThrow()));
      }

      return var0.getType().load(var5, var6);
   }

   private static boolean reachesWedge(SeamLayout var0, BoundingBox var1) {
      int var2 = var0.offsetX(var0.faceIndexAt((var1.minX() + var1.maxX()) / 2));
      int var3 = nearestToZero(var1.minX() - var2, var1.maxX() - var2);
      int var4 = nearestToZero(var1.minZ(), var1.maxZ());
      return Math.max(var3, var4) <= var1.maxY() - var0.centerY;
   }

   private static int nearestToZero(int var0, int var1) {
      return var0 > 0 ? var0 : (var1 < 0 ? -var1 : 0);
   }

   private static BoundingBox intersection(BoundingBox var0, BoundingBox var1) {
      return new BoundingBox(
         Math.max(var0.minX(), var1.minX()),
         Math.max(var0.minY(), var1.minY()),
         Math.max(var0.minZ(), var1.minZ()),
         Math.min(var0.maxX(), var1.maxX()),
         Math.min(var0.maxY(), var1.maxY()),
         Math.min(var0.maxZ(), var1.maxZ())
      );
   }

   private static List<StructureStart> startsOf(
      ChunkGenerator var0, RegistryAccess var1, ChunkGeneratorStructureState var2, StructureTemplateManager var3, LevelHeightAccessor var4, int var5, int var6
   ) {
      Map<Long, List<StructureStart>> var7 = STARTS.computeIfAbsent(var2, var0x -> new ConcurrentHashMap<>());
      return var7.computeIfAbsent(
         ChunkPos.asLong(var5, var6),
         var7x -> {
            ArrayList<StructureStart> var8 = new ArrayList<>();

            for (Holder<StructureSet> var9 : var2.possibleStructureSets()) {
               StructureStart var11 = startOf(var9, var0, var1, var2, var3, var4, var5, var6);
               if (var11 != null
                  && (
                     var11.getStructure().type() == StructureType.JIGSAW
                        || var11.getStructure().type() == StructureType.MINESHAFT
                        || var11.getStructure().type() == StructureType.FORTRESS
                  )) {
                  var8.add(var11);
               }
            }

            return var8;
         }
      );
   }

   public static @Nullable StructureStart startOf(
      Holder<StructureSet> var0,
      ChunkGenerator var1,
      RegistryAccess var2,
      ChunkGeneratorStructureState var3,
      StructureTemplateManager var4,
      LevelHeightAccessor var5,
      int var6,
      int var7
   ) {
      if (!((StructureSet)var0.value()).placement().isStructureChunk(var3, var6, var7)) {
         return null;
      }

      ArrayList<StructureSelectionEntry> var8 = new ArrayList<>(var0.value().structures());
      WorldgenRandom var9 = new WorldgenRandom(new LegacyRandomSource(0L));
      var9.setLargeFeatureSeed(var3.getLevelSeed(), var6, var7);
      int var10 = 0;

      for (StructureSelectionEntry var11 : var8) {
         var10 += var11.weight();
      }

      while (!var8.isEmpty()) {
         int var18 = var8.size() == 1 ? 0 : var9.nextInt(var10);
         int var19 = 0;
         if (var8.size() > 1) {
            for (StructureSelectionEntry var13 : var8) {
               var18 -= var13.weight();
               if (var18 < 0) {
                  break;
               }

               var19++;
            }
         }

         StructureSelectionEntry var20 = (StructureSelectionEntry)var8.get(var19);
         Structure var21 = (Structure)var20.structure().value();
         Predicate<Holder<Biome>> var15 = var21.biomes()::contains;
         StructureStart var17 = var21.generate(
            var2, var1, var1.getBiomeSource(), var3.randomState(), var4, var3.getLevelSeed(), new ChunkPos(var6, var7), 0, var5, var15
         );
         if (var17.isValid()) {
            return var17;
         }

         var8.remove(var19);
         var10 -= var20.weight();
      }

      return null;
   }
}
