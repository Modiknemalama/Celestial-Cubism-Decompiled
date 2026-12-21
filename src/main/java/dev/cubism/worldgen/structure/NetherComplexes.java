package dev.cubism.worldgen.structure;

import dev.cubism.cube.SeamLayout;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Optional;
import java.util.Random;
import java.util.function.Predicate;
import net.minecraft.core.Holder;
import net.minecraft.core.HolderSet;
import net.minecraft.core.QuartPos;
import net.minecraft.core.Vec3i;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.biome.BiomeResolver;
import net.minecraft.world.level.biome.Climate.Sampler;
import net.minecraft.world.level.levelgen.structure.BuiltinStructureSets;
import net.minecraft.world.level.levelgen.structure.BuiltinStructures;
import net.minecraft.world.level.levelgen.structure.Structure;
import net.minecraft.world.level.levelgen.structure.StructureSet;
import net.minecraft.world.level.levelgen.structure.StructureSet.StructureSelectionEntry;
import net.minecraft.world.level.levelgen.structure.placement.ConcentricRingsStructurePlacement;
import net.minecraft.world.level.levelgen.structure.placement.StructurePlacement.FrequencyReductionMethod;
import org.jspecify.annotations.Nullable;

public final class NetherComplexes {
   private static final int FORTRESS_SALT = 30084232;
   private static final int BASTION_SALT = 30084233;
   private static final int BIOME_Y = 33;
   private static final int[][] BIOME_SAMPLES = new int[][]{new int[2], {24, 24}, {24, -24}, {-24, 24}, {-24, -24}};

   private NetherComplexes() {
   }

   public static List<Holder<StructureSet>> split(List<Holder<StructureSet>> var0, boolean var1) {
      ArrayList var2 = new ArrayList(var0.size() + 2);

      for (Holder var3 : var0) {
         if (!var3.is(BuiltinStructureSets.NETHER_COMPLEXES) || var1) {
            var2.add(var3);
         }

         if (var3.is(BuiltinStructureSets.NETHER_COMPLEXES)) {
            for (StructureSelectionEntry var5 : ((StructureSet)var3.value()).structures()) {
               int var7 = var5.structure().is(BuiltinStructures.FORTRESS) ? 30084232 : 30084233;
               ConcentricRingsStructurePlacement var8 = new ConcentricRingsStructurePlacement(
                  Vec3i.ZERO, FrequencyReductionMethod.DEFAULT, 1.0F, var7, Optional.empty(), 0, 0, 0, HolderSet.empty()
               );
               var2.add(Holder.direct(new StructureSet(var5.structure(), var8)));
            }
         }
      }

      return var2;
   }

   public static boolean isComplex(StructureSet var0) {
      return var0.structures().size() == 1
         && var0.placement() instanceof ConcentricRingsStructurePlacement
         && (
            ((StructureSelectionEntry)var0.structures().get(0)).structure().is(BuiltinStructures.FORTRESS)
               || ((StructureSelectionEntry)var0.structures().get(0)).structure().is(BuiltinStructures.BASTION_REMNANT)
         );
   }

   public static List<ChunkPos> positions(SeamLayout var0, long var1, StructureSet var3, BiomeResolver var4, Sampler var5) {
      Random var6 = new Random(var1 * -7046029254386353131L + 20023L);
      ArrayList var7 = new ArrayList();

      for (int var8 = 0; var8 < SeamLayout.FACES.length; var8++) {
         var7.add(var8);
      }

      Collections.shuffle(var7, var6);
      int var19 = StrongholdPositions.smallCount(var0.overworldRadius() / 8);
      Holder var9 = ((StructureSelectionEntry)var3.structures().get(0)).structure();
      boolean var10 = var9.is(BuiltinStructures.FORTRESS);
      Predicate<ChunkPos> var11 = var3x -> {
         int[][] var7x = BIOME_SAMPLES;
         int var6x = BIOME_SAMPLES.length;

         for (int var5x = 0; var5x < var6x; var5x++) {
            int[] var4x = var7x[var5x];
            int var8x = var3x.getMinBlockX() + var4x[0];
            int var9x = var3x.getMinBlockZ() + var4x[1];
            if (!((Structure)var9.value())
               .biomes()
               .contains(var4.getNoiseBiome(QuartPos.fromBlock(var8x), QuartPos.fromBlock(33), QuartPos.fromBlock(var9x), var5))) {
               return false;
            }
         }

         return true;
      };
      int var12 = var10 ? StructureMargins.faceReach(var0) : Math.min(StructureMargins.faceReach(var0), var0.radius + 33 - BIOME_SAMPLES[1][0]);
      ArrayList var13 = new ArrayList();

      for (int var14 = 0; var14 < 2 * var19; var14++) {
         int var15 = Math.floorDiv(var0.offsetX((Integer)var7.get(var14)) + towardCenter(var6, var12), 16);
         int var16 = Math.floorDiv(towardCenter(var6, var12), 16);
         if (var14 < var19 == var10) {
            ChunkPos var17 = nearestValid(var0, new ChunkPos(var15, var16), (Integer)var7.get(var14), var12, var11);

            for (int var18 = 2 * var19; var17 == null && var18 < var7.size(); var18++) {
               var17 = nearestValid(var0, new ChunkPos(Math.floorDiv(var0.offsetX((Integer)var7.get(var18)), 16), 0), (Integer)var7.get(var18), var12, var11);
            }

            var13.add(var17 == null ? new ChunkPos(var15, var16) : var17);
         }
      }

      return var13;
   }

   private static int towardCenter(Random var0, int var1) {
      return (int)Math.round((var0.nextDouble() + var0.nextDouble() - 1.0) * var1);
   }

   private static @Nullable ChunkPos nearestValid(SeamLayout var0, ChunkPos var1, int var2, int var3, Predicate<ChunkPos> var4) {
      int var5 = var0.offsetX(var2) / 16;
      int var6 = var5 + Math.floorDiv(-var3, 16);
      int var7 = var5 + Math.floorDiv(var3 - 1, 16);
      int var8 = Math.floorDiv(-var3, 16);
      int var9 = Math.floorDiv(var3 - 1, 16);
      int var10 = Math.max(Math.max(var1.x - var6, var7 - var1.x), Math.max(var1.z - var8, var9 - var1.z));
      ChunkPos var11 = null;
      long var12 = Long.MAX_VALUE;

      for (int var14 = 0; var14 <= var10 && (long)var14 * var14 <= var12; var14++) {
         for (int var15 = -var14; var15 <= var14; var15++) {
            int var16 = var1.x + var15;
            if (var16 >= var6 && var16 <= var7) {
               int var17 = Math.abs(var15) == var14 ? 1 : Math.max(1, 2 * var14);

               for (int var18 = -var14; var18 <= var14; var18 += var17) {
                  int var19 = var1.z + var18;
                  if (var19 >= var8 && var19 <= var9) {
                     long var20 = (long)var15 * var15 + (long)var18 * var18;
                     boolean var22 = var11 != null && (var16 < var11.x || var16 == var11.x && var19 < var11.z);
                     if (var20 < var12 || var20 == var12 && var22) {
                        ChunkPos var23 = new ChunkPos(var16, var19);
                        if (var4.test(var23)) {
                           var11 = var23;
                           var12 = var20;
                        }
                     }
                  }
               }
            }
         }
      }

      return var11;
   }
}
