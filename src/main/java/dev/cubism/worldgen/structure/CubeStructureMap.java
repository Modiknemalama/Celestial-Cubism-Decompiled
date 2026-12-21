package dev.cubism.worldgen.structure;

import dev.cubism.cube.SeamLayout;
import dev.cubism.mixin.structure.SpreadingPlacementAccessor;
import dev.cubism.worldgen.CubeBiomeMap;
import dev.cubism.worldgen.CubeSettings;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.function.BooleanSupplier;
import net.minecraft.core.Holder;
import net.minecraft.core.HolderLookup;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.biome.Biomes;
import net.minecraft.world.level.biome.MultiNoiseBiomeSource;
import net.minecraft.world.level.chunk.ChunkGeneratorStructureState;
import net.minecraft.world.level.levelgen.structure.BuiltinStructures;
import net.minecraft.world.level.levelgen.structure.Structure;
import net.minecraft.world.level.levelgen.structure.StructureSet;
import net.minecraft.world.level.levelgen.structure.StructureType;
import net.minecraft.world.level.levelgen.structure.placement.RandomSpreadStructurePlacement;
import net.minecraft.world.level.levelgen.structure.placement.StructurePlacement;
import org.joml.Vector3f;
import org.jspecify.annotations.Nullable;

public final class CubeStructureMap {
   private static final double EXPECTED_PLACES = 5.0;
   private static final double CAVE_SHARE = 0.05;
   private static final int SCAN_RADIUS = 1024;

   private CubeStructureMap() {
   }

   public static List<Holder<StructureSet>> candidates(HolderLookup<StructureSet> var0, MultiNoiseBiomeSource var1) {
      Set<Holder<Biome>> var2 = var1.possibleBiomes();
      return var0.listElements()
         .filter(var0x -> ((StructureSet)var0x.value()).placement() instanceof RandomSpreadStructurePlacement)
         .filter(
            var1x -> ((StructureSet)var1x.value())
               .structures()
               .stream()
               .anyMatch(var1xx -> ((Structure)var1xx.structure().value()).biomes().stream().anyMatch(var2::contains))
         )
         .map(var0x -> (Holder<StructureSet>)var0x)
         .toList();
   }

   public static Set<ResourceKey<StructureSet>> find(
      CubeBiomeMap.Sampler var0,
      CubeSettings var1,
      HolderLookup<StructureSet> var2,
      MultiNoiseBiomeSource var3,
      List<Holder<StructureSet>> var4,
      @Nullable Set<ResourceKey<StructureSet>> var5,
      @Nullable StructureVerifier var6,
      @Nullable CubeBiomeMap var7,
      BooleanSupplier var8
   ) {
      HashSet<ResourceKey<StructureSet>> var9 = new HashSet<>();
      List<Holder<StructureSet>> var10 = var4.stream().filter(var1x -> var5 == null || var1x.unwrapKey().map(var5::contains).orElse(false)).toList();
      scan(var0, var1, var2, var3, var10, var6, var8, (var1x, var2x) -> {
         var1x.unwrapKey().ifPresent(var9::add);
         return true;
      });
      if (var7 != null) {
         SeamLayout var11 = SeamLayout.of(var1);

         for (Holder<StructureSet> var12 : var10) {
            if (var12.unwrapKey().filter(var9::contains).isEmpty() && likelyBeyondScan(var12, var11, var7)) {
               var12.unwrapKey().ifPresent(var9::add);
            }
         }
      }

      return var9;
   }

   private static boolean likelyBeyondScan(Holder<StructureSet> var0, SeamLayout var1, CubeBiomeMap var2) {
      StructurePlacement var4;
      if (var1.radius > 1024 && (var4 = ((StructureSet)var0.value()).placement()) instanceof RandomSpreadStructurePlacement) {
         RandomSpreadStructurePlacement var3 = (RandomSpreadStructurePlacement)var4;
         double var5 = 2.0 * var1.radius;
         double var7 = 2048.0;
         double var9 = 16.0 * var3.spacing();
         double var11 = SeamLayout.FACES.length * (var5 * var5 - var7 * var7) / (var9 * var9) * ((SpreadingPlacementAccessor)var3).cubism$frequency();
         int var13 = 0;
         int var14 = 0;
         HashMap<Holder<Biome>, Boolean> var15 = new HashMap<>();
         Holder<Biome>[][] var19 = var2.surface;
         int var18 = var2.surface.length;

         for (int var17 = 0; var17 < var18; var17++) {
            Holder<Biome>[] var16 = var19[var17];
            Holder<Biome>[] var23 = var16;
            int var22 = var16.length;

            for (int var21 = 0; var21 < var22; var21++) {
               Holder<Biome> var20 = var23[var21];
               if (var20 != null) {
                  var13++;
                  if (var15.computeIfAbsent(var20, var1x -> fits(var0, List.of(var1x)))) {
                     var14++;
                  }
               }
            }
         }

         double var24 = var13 == 0 ? 0.0 : (double)var14 / var13;
         if (var24 == 0.0 && fits(var0, caveOnly(List.copyOf(var2.present)))) {
            var24 = 0.05;
         }

         return var11 * var24 >= 5.0;
      } else {
         return false;
      }
   }

   public static List<Vector3f> positions(
      CubeBiomeMap.Sampler var0,
      CubeSettings var1,
      HolderLookup<StructureSet> var2,
      MultiNoiseBiomeSource var3,
      Holder<StructureSet> var4,
      @Nullable StructureVerifier var5,
      BooleanSupplier var6
   ) {
      ArrayList<Vector3f> var7 = new ArrayList<>();
      SeamLayout var8 = SeamLayout.of(var1);
      scan(var0, var1, var2, var3, List.of(var4), var5, var6, (var2x, var3x) -> {
         var7.add(new Vector3f(var3x[0], var3x[1] - var8.centerY, var3x[2]).div(var8.radius));
         return false;
      });
      return var7;
   }

   public static List<Vector3f> strongholdPositions(CubeSettings var0, long var1) {
      SeamLayout var3 = SeamLayout.of(var0);
      ArrayList<Vector3f> var4 = new ArrayList<>();
      int[] var5 = new int[3];

      for (ChunkPos var6 : StrongholdPositions.positions(var3, var1)) {
         int var8 = var6.getMiddleBlockX();
         var3.toCube(var3.faceIndexAt(var8), var8, var3.centerY + var3.radius, var6.getMiddleBlockZ(), var5);
         var4.add(new Vector3f(var5[0], var5[1] - var3.centerY, var5[2]).div(var3.radius));
      }

      return var4;
   }

   private static boolean movesOntoFace(Holder<StructureSet> var0) {
      return ((StructureSet)var0.value())
         .structures()
         .stream()
         .allMatch(var0x -> ((Structure)var0x.structure().value()).type() == StructureType.JIGSAW && !var0x.structure().is(BuiltinStructures.ANCIENT_CITY));
   }

   private static boolean fits(Holder<StructureSet> var0, List<Holder<Biome>> var1) {
      return ((StructureSet)var0.value())
         .structures()
         .stream()
         .anyMatch(var1x -> var1.stream().anyMatch(var1xx -> ((Structure)var1x.structure().value()).biomes().contains(var1xx)));
   }

   private static List<Holder<Biome>> caveOnly(List<Holder<Biome>> var0) {
      return var0.stream().filter(var0x -> var0x.is(Biomes.DEEP_DARK) || var0x.is(Biomes.LUSH_CAVES) || var0x.is(Biomes.DRIPSTONE_CAVES)).toList();
   }

   private static void scan(
      CubeBiomeMap.Sampler var0,
      CubeSettings var1,
      HolderLookup<StructureSet> var2,
      MultiNoiseBiomeSource var3,
      List<Holder<StructureSet>> var4,
      @Nullable StructureVerifier var5,
      BooleanSupplier var6,
      CubeStructureMap.Hit var7
   ) {
      ChunkGeneratorStructureState var8 = ChunkGeneratorStructureState.createForNormal(var0.randomState(), var0.seed(), var3, var2);
      SeamLayout var9 = SeamLayout.of(var1);
      StructureMargins.register(var8, var9);
      SeamLayout.withActive(var9, () -> {
         scan(var0, var9, var8, var4, var5, var6, var7);
         return null;
      });
   }

   private static void scan(
      CubeBiomeMap.Sampler var0,
      SeamLayout var1,
      ChunkGeneratorStructureState var2,
      List<Holder<StructureSet>> var3,
      @Nullable StructureVerifier var4,
      BooleanSupplier var5,
      CubeStructureMap.Hit var6
   ) {
      HashSet<Holder<StructureSet>> var7 = new HashSet<>(var3);
      int var8 = Math.min(var1.radius, 1024);
      int var9 = var8 == var1.radius ? 64 : 0;
      HashSet<Holder<StructureSet>> var10 = new HashSet<>();
      var3.stream().filter(CubeStructureMap::movesOntoFace).forEach(var10::add);
      int[] var12 = new int[3];

      for (int var13 = 0; var13 < SeamLayout.FACES.length && !var7.isEmpty(); var13++) {
         int var14 = var1.offsetX(var13);

         for (int var15 = Math.floorDiv(var14 - var8 - var9, 16); var15 <= Math.floorDiv(var14 + var8 + var9, 16); var15++) {
            if (var5.getAsBoolean()) {
               return;
            }

            for (int var16 = Math.floorDiv(-var8 - var9, 16); var16 <= Math.floorDiv(var8 + var9, 16); var16++) {
               int var17 = var15 * 16;
               int var18 = var16 * 16;
               boolean var19 = Math.abs(var17 - var14) > var8 || Math.abs(var18) > var8;
               if (!var19 || Math.abs(var17 - var14) <= var8 + var9 && Math.abs(var18) <= var8 + var9 && var1.faceIndexAt(var17 + 8) == var13) {
                  Holder<Biome> var20 = null;
                  Holder<StructureSet>[] var24;
                  int var23 = (var24 = var7.toArray(new Holder[0])).length;

                  for (int var22 = 0; var22 < var23; var22++) {
                     Holder<StructureSet> var21 = var24[var22];
                     if ((!var19 || var10.contains(var21)) && ((StructureSet)var21.value()).placement().isStructureChunk(var2, var15, var16)) {
                        if (var20 == null) {
                           var1.toCube(var13, Math.clamp(var17, var14 - var8, var14 + var8), var1.centerY + var1.radius, Math.clamp(var18, -var8, var8), var12);
                           var20 = var0.surfaceBiomeAt(var12[0], var12[1], var12[2]);
                        }

                        Holder<Biome> var25 = var20;
                        if ((fits(var21, List.of(var25)) || fits(var21, caveOnly(var0.caveBiomesBelow(var12, SeamLayout.FACES[var13].getNormal()))))
                           && (var4 == null || var4.generates(var21, var15, var16))
                           && var6.accept(var21, var12)) {
                           var7.remove(var21);
                        }
                     }
                  }
               }
            }
         }
      }
   }

   private interface Hit {
      boolean accept(Holder<StructureSet> var1, int[] var2);
   }
}
