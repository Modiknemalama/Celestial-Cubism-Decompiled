package dev.cubism.worldgen;

import com.mojang.datafixers.util.Pair;
import dev.cubism.cube.SeamLayout;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import net.minecraft.core.Holder;
import net.minecraft.core.QuartPos;
import net.minecraft.resources.ResourceKey;
import net.minecraft.tags.BiomeTags;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.biome.Climate;
import net.minecraft.world.level.biome.Climate.Parameter;
import net.minecraft.world.level.biome.Climate.ParameterList;
import net.minecraft.world.level.biome.Climate.ParameterPoint;
import net.minecraft.world.level.biome.Climate.TargetPoint;
import org.jspecify.annotations.Nullable;

public final class CubeClimate {
   private static final float EQUATOR_SHIFT = 0.45F;
   private static final float POLE_SHIFT = -0.75F;
   private static final float INV_SQRT_3 = 0.57735026F;
   private static final long SURFACE_DEPTH = Climate.quantizeCoord(0.0F);
   private static final long SURFACE_DEEP_DEPTH = Climate.quantizeCoord(1.0F);
   private final ParameterList<Holder<Biome>> all;
   private final SeamLayout layout;
   private final boolean poles;
   private final boolean flat;
   private final CubeClimate.@Nullable FaceRule[] faces;
   private final Map<Holder<Biome>, CubeClimate.Water> water = new HashMap<>();
   private final Set<Holder<Biome>> caves = new HashSet<>();

   private CubeClimate(ParameterList<Holder<Biome>> var1, SeamLayout var2, CubeSettings var3) {
      this.all = var1;
      this.layout = var2;
      this.poles = var3.climate() == CubeSettings.ClimateMode.POLES;
      this.flat = var3.flat().isPresent();

      for (Pair<ParameterPoint, Holder<Biome>> var4 : var1.values()) {
         CubeClimate.Water var6 = CubeClimate.Water.of((Holder<Biome>)var4.getSecond());
         if (var6 != null) {
            this.water.put((Holder<Biome>)var4.getSecond(), var6);
         }
      }

      this.caves.addAll(caveBiomes(var1));
      this.faces = new CubeClimate.FaceRule[SeamLayout.FACES.length];

      for (int var7 = 0; var7 < SeamLayout.FACES.length; var7++) {
         List<ResourceKey<Biome>> var8 = var3.faceBiomes().get(SeamLayout.FACES[var7]);
         if (var8 != null && !var8.isEmpty()) {
            this.faces[var7] = this.rule(Set.copyOf(var8));
         }
      }
   }

   public static @Nullable CubeClimate of(CubeSettings var0, ParameterList<Holder<Biome>> var1, SeamLayout var2) {
      return var0.climate() == CubeSettings.ClimateMode.EVEN && var0.faceBiomes().values().stream().allMatch(List::isEmpty)
         ? null
         : new CubeClimate(var1, var2, var0);
   }

   public static Set<Holder<Biome>> caveBiomes(ParameterList<Holder<Biome>> var0) {
      HashSet<Holder<Biome>> var1 = new HashSet<>();
      HashSet<Holder<Biome>> var2 = new HashSet<>();

      for (Pair<ParameterPoint, Holder<Biome>> var3 : var0.values()) {
         (isSurface((ParameterPoint)var3.getFirst()) ? var1 : var2).add((Holder)var3.getSecond());
      }

      var2.removeAll(var1);
      return var2;
   }

   public Holder<Biome> atStorage(int var1, int var2, int var3, TargetPoint var4) {
      int var5 = QuartPos.toBlock(var1) + 2;
      int var6 = QuartPos.toBlock(var3) + 2;
      int[] var7 = new int[3];
      this.layout.toCube(this.layout.faceIndexAt(var5), var5, QuartPos.toBlock(var2) + 2, var6, var7);
      return this.atCube(var7[0], var7[1], var7[2], var4);
   }

   public Holder<Biome> atCube(int var1, int var2, int var3, TargetPoint var4) {
      if (this.poles) {
         var4 = poles(var1, var2 - this.layout.centerY, var3, var4);
      }

      Holder var5 = (Holder)this.all.findValue(var4);
      CubeClimate.FaceRule var6 = this.faces[this.layout.ownerFace(var1, var2, var3)];
      if (var6 == null || this.caves.contains(var5)) {
         return var5;
      } else if (this.flat && var6.exact != null) {
         return (Holder<Biome>)var6.exact.findValue(var4);
      } else {
         CubeClimate.Water var7 = this.water.get(var5);
         if (var7 != null) {
            ParameterList var8 = var6.water.get(var7);
            return var8 != null && !var6.waterBiomes.contains(var5) ? (Holder)var8.findValue(var4) : var5;
         } else {
            return var6.landList != null && !var6.land.contains(var5) ? (Holder)var6.landList.findValue(var4) : var5;
         }
      }
   }

   private static TargetPoint poles(int var0, int var1, int var2, TargetPoint var3) {
      double var4 = Math.sqrt((double)var0 * var0 + (double)var1 * var1 + (double)var2 * var2);
      if (var4 == 0.0) {
         return var3;
      }

      float var6 = (float)(Math.abs(var0 + var1 + var2) * 0.57735026F / var4);
      float var7 = 0.45F + -1.2F * var6;
      return new TargetPoint(
         var3.temperature() + Climate.quantizeCoord(var7), var3.humidity(), var3.continentalness(), var3.erosion(), var3.depth(), var3.weirdness()
      );
   }

   private CubeClimate.FaceRule rule(Set<ResourceKey<Biome>> var1) {
      ArrayList<Pair<ParameterPoint, Holder<Biome>>> var2 = new ArrayList<>();
      ArrayList<Pair<ParameterPoint, Holder<Biome>>> var3 = new ArrayList<>();
      long var4 = Long.MAX_VALUE;
      long var6 = Long.MIN_VALUE;

      for (Pair<ParameterPoint, Holder<Biome>> var8 : this.all.values()) {
         Holder<Biome> var10 = var8.getSecond();
         if (!var10.unwrapKey().filter(var1::contains).isEmpty() && !this.caves.contains(var10)) {
            if (this.water.containsKey(var10)) {
               var3.add(var8);
            } else if (isSurface((ParameterPoint)var8.getFirst())) {
               var2.add(var8);
               var4 = Math.min(var4, ((ParameterPoint)var8.getFirst()).temperature().min());
               var6 = Math.max(var6, ((ParameterPoint)var8.getFirst()).temperature().max());
            }
         }
      }

      EnumMap<CubeClimate.Water, ParameterList<Holder<Biome>>> var15 = new EnumMap<>(CubeClimate.Water.class);
      HashSet<Holder<Biome>> var16 = new HashSet<>();
      CubeClimate.Water[] var13;
      int var12 = (var13 = CubeClimate.Water.values()).length;

      for (int var11 = 0; var11 < var12; var11++) {
         CubeClimate.Water var17 = var13[var11];
         List<Pair<ParameterPoint, Holder<Biome>>> var14 = this.ofKind(var3, var17);
         if (var14.isEmpty() && !var2.isEmpty()) {
            var14 = this.suited(var17, var4, var6);
         }

         if (!var14.isEmpty()) {
            var15.put(var17, new ParameterList(var14));
            var14.forEach(var1x -> var16.add(var1x.getSecond()));
         }
      }

      HashSet<Holder<Biome>> var18 = new HashSet<>();
      var2.forEach(var1x -> var18.add(var1x.getSecond()));
      ArrayList<Pair<ParameterPoint, Holder<Biome>>> var19 = new ArrayList<>(var2);
      var19.addAll(var3);
      return new CubeClimate.FaceRule(var18, var2.isEmpty() ? null : new ParameterList(var2), var16, var15, var19.isEmpty() ? null : new ParameterList(var19));
   }

   private List<Pair<ParameterPoint, Holder<Biome>>> suited(CubeClimate.Water var1, long var2, long var4) {
      List<Pair<ParameterPoint, Holder<Biome>>> var6 = this.ofKind(this.all.values(), var1);
      long var7 = Long.MAX_VALUE;

      for (Pair<ParameterPoint, Holder<Biome>> var9 : var6) {
         var7 = Math.min(var7, gap(((ParameterPoint)var9.getFirst()).temperature(), var2, var4));
      }

      long var11 = var7;
      return var6.stream().filter(var6x -> gap(((ParameterPoint)var6x.getFirst()).temperature(), var2, var4) == var11).toList();
   }

   private static long gap(Parameter var0, long var1, long var3) {
      if (var0.max() > var1 && var0.min() < var3) {
         return 0L;
      } else {
         return var0.max() <= var1 ? var1 - var0.max() + 1L : var0.min() - var3 + 1L;
      }
   }

   private List<Pair<ParameterPoint, Holder<Biome>>> ofKind(List<Pair<ParameterPoint, Holder<Biome>>> var1, CubeClimate.Water var2) {
      return var1.stream().filter(var2x -> this.water.get(var2x.getSecond()) == var2).toList();
   }

   private static boolean isSurface(ParameterPoint var0) {
      Parameter var1 = var0.depth();
      return var1.min() == var1.max() && (var1.min() == SURFACE_DEPTH || var1.min() == SURFACE_DEEP_DEPTH);
   }

   private record FaceRule(
      Set<Holder<Biome>> land,
      @Nullable ParameterList<Holder<Biome>> landList,
      Set<Holder<Biome>> waterBiomes,
      Map<CubeClimate.Water, ParameterList<Holder<Biome>>> water,
      @Nullable ParameterList<Holder<Biome>> exact
   ) {
   }

   public interface Source {
      @Nullable CubeClimate cubism$climate();

      void cubism$setClimate(@Nullable CubeClimate var1);

      ParameterList<Holder<Biome>> cubism$parameters();
   }

   private enum Water {
      OCEAN,
      DEEP_OCEAN,
      RIVER,
      BEACH,
      SHORE;

      static CubeClimate.@Nullable Water of(Holder<Biome> var0) {
         String var1 = var0.unwrapKey().map(var0x -> var0x.location().getPath()).orElse("");
         boolean var2 = var0.unwrapKey().filter(var0x -> var0x.location().getNamespace().equals("minecraft")).isPresent();
         if (!var0.is(BiomeTags.IS_DEEP_OCEAN) && (!var2 || !var1.startsWith("deep_") || !var1.endsWith("ocean"))) {
            if (!var0.is(BiomeTags.IS_OCEAN) && (!var2 || !var1.endsWith("ocean"))) {
               if (!var0.is(BiomeTags.IS_RIVER) && (!var2 || !var1.endsWith("river"))) {
                  if (!var0.is(BiomeTags.IS_BEACH) && (!var2 || !var1.endsWith("beach"))) {
                     return var2 && var1.equals("stony_shore") ? SHORE : null;
                  } else {
                     return BEACH;
                  }
               } else {
                  return RIVER;
               }
            } else {
               return OCEAN;
            }
         } else {
            return DEEP_OCEAN;
         }
      }
   }
}
