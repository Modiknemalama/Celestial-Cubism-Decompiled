package dev.cubism.worldgen;

import dev.cubism.cube.CubePlanetMath;
import dev.cubism.cube.SeamLayout;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.function.BooleanSupplier;
import net.minecraft.core.Holder;
import net.minecraft.core.HolderGetter;
import net.minecraft.core.Vec3i;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.biome.Climate;
import net.minecraft.world.level.biome.MultiNoiseBiomeSource;
import net.minecraft.world.level.biome.Climate.TargetPoint;
import net.minecraft.world.level.levelgen.NoiseGeneratorSettings;
import net.minecraft.world.level.levelgen.RandomState;
import net.minecraft.world.level.levelgen.DensityFunction.SinglePointContext;
import net.minecraft.world.level.levelgen.synth.NormalNoise.NoiseParameters;
import org.jspecify.annotations.Nullable;

public final class CubeBiomeMap {
   private static final int[] CAVE_LAYERS_VANILLA_Y = new int[]{0, -40};
   private static final int CAVE_STEP = 4;
   public final int cells;
   public final Holder<Biome>[][] surface;
   public final Set<Holder<Biome>> present;
   public final List<Set<Holder<Biome>>> presentOnFace;

   private CubeBiomeMap(int var1, Holder<Biome>[][] var2, Set<Holder<Biome>> var3, List<Set<Holder<Biome>>> var4) {
      this.cells = var1;
      this.surface = var2;
      this.present = var3;
      this.presentOnFace = var4;
   }

   public static Vec3i[] axes(int var0) {
      Vec3i[] var1 = CubePregen.viewAxes(SeamLayout.FACES[var0]);
      return new Vec3i[]{var1[0], var1[1]};
   }

   public static final class Sampler {
      private final MultiNoiseBiomeSource biomes;
      private final RandomState randomState;
      private final long seed;
      private final net.minecraft.world.level.biome.Climate.Sampler climate;
      private final SeamLayout layout;
      private final int edgeRounding;
      private final @Nullable CubeClimate rules;

      public Sampler(HolderGetter<NoiseParameters> var1, NoiseGeneratorSettings var2, MultiNoiseBiomeSource var3, CubeSettings var4, long var5) {
         this.biomes = var3;
         this.seed = var5;
         this.layout = SeamLayout.of(var4);
         this.edgeRounding = var4.edgeRounding();
         this.rules = CubeClimate.of(var4, ((CubeClimate.Source)var3).cubism$parameters(), this.layout);
         this.randomState = RandomState.create(var2, var1, var5);
         this.climate = CubeDensityFunctions.sampler(this.randomState.sampler(), this.layout, false, var4.temperature(), var4.humidity());
      }

      public RandomState randomState() {
         return this.randomState;
      }

      public long seed() {
         return this.seed;
      }

      public Holder<Biome> surfaceBiomeAt(int var1, int var2, int var3) {
         return this.surfaceBiome(new int[]{var1, var2, var3});
      }

      public @Nullable CubeBiomeMap sample(int var1, @Nullable Set<Holder<Biome>> var2, BooleanSupplier var3) {
         CubePlanetMath.setEdgeRounding(this.edgeRounding);
         Holder[][] var4 = new Holder[SeamLayout.FACES.length][var1 * var1];
         HashSet var5 = new HashSet();
         ArrayList var6 = new ArrayList();
         HashSet var7 = var2 == null ? null : new HashSet(var2);
         double var8 = 2.0 * this.layout.radius / var1;

         for (int var10 = 0; var10 < SeamLayout.FACES.length; var10++) {
            if (var3.getAsBoolean()) {
               return null;
            }

            Vec3i var11 = SeamLayout.FACES[var10].getNormal();
            Vec3i[] var12 = CubeBiomeMap.axes(var10);
            HashSet var13 = new HashSet();
            var6.add(var13);

            for (int var14 = 0; var14 < var1; var14++) {
               double var15 = -this.layout.radius + (var14 + 0.5) * var8;

               for (int var17 = 0; var17 < var1; var17++) {
                  double var18 = -this.layout.radius + (var17 + 0.5) * var8;
                  Holder var20 = this.surfaceBiome(this.point(var12, var11, var15, var18, this.layout.radius));
                  var4[var10][var14 * var1 + var17] = var20;
                  var13.add(var20);
                  if (var14 % 4 == 0 && var17 % 4 == 0) {
                     int[] var24 = CubeBiomeMap.CAVE_LAYERS_VANILLA_Y;
                     int var23 = CubeBiomeMap.CAVE_LAYERS_VANILLA_Y.length;

                     for (int var22 = 0; var22 < var23; var22++) {
                        int var21 = var24[var22];
                        var13.add(this.caveBiome(this.point(var12, var11, var15, var18, this.layout.radius - this.crustDepth(var21))));
                     }
                  }
               }
            }

            var5.addAll(var13);
            if (var7 != null && var7.removeIf(var5::contains) && var7.isEmpty()) {
               break;
            }
         }

         while (var6.size() < SeamLayout.FACES.length) {
            var6.add(Set.of());
         }

         return new CubeBiomeMap(var1, var4, var5, var6);
      }

      private float crustDepth(int var1) {
         return CubePlanetMath.crustDepth(64 - var1, this.layout.deepslateDepth, this.layout.coreDepth);
      }

      public List<Holder<Biome>> caveBiomesBelow(int[] var1, Vec3i var2) {
         ArrayList var3 = new ArrayList();
         int[] var7 = CubeBiomeMap.CAVE_LAYERS_VANILLA_Y;
         int var6 = CubeBiomeMap.CAVE_LAYERS_VANILLA_Y.length;

         for (int var5 = 0; var5 < var6; var5++) {
            int var4 = var7[var5];
            float var8 = this.crustDepth(var4);
            var3.add(
               this.caveBiome(
                  new int[]{
                     (int)Math.floor(var1[0] - var2.getX() * var8),
                     (int)Math.floor(var1[1] - var2.getY() * var8),
                     (int)Math.floor(var1[2] - var2.getZ() * var8)
                  }
               )
            );
         }

         return var3;
      }

      private Holder<Biome> caveBiome(int[] var1) {
         TargetPoint var2 = this.climate.sample(var1[0] >> 2, var1[1] >> 2, var1[2] >> 2);
         return this.rules == null ? this.biomes.getNoiseBiome(var2) : this.rules.atCube(var1[0], var1[1], var1[2], var2);
      }

      private Holder<Biome> surfaceBiome(int[] var1) {
         net.minecraft.world.level.biome.Climate.Sampler var2 = this.climate;
         SinglePointContext var3 = new SinglePointContext(var1[0], var1[1], var1[2]);
         TargetPoint var4 = Climate.target(
            (float)var2.temperature().compute(var3),
            (float)var2.humidity().compute(var3),
            (float)var2.continentalness().compute(var3),
            (float)var2.erosion().compute(var3),
            0.0F,
            (float)var2.weirdness().compute(var3)
         );
         return this.rules == null ? this.biomes.getNoiseBiome(var4) : this.rules.atCube(var1[0], var1[1], var1[2], var4);
      }

      private int[] point(Vec3i[] var1, Vec3i var2, double var3, double var5, double var7) {
         Vec3i var9 = var1[0];
         Vec3i var10 = var1[1];
         return new int[]{
            (int)Math.floor(var9.getX() * var3 + var10.getX() * var5 + var2.getX() * var7),
            (int)Math.floor(var9.getY() * var3 + var10.getY() * var5 + var2.getY() * var7) + this.layout.centerY,
            (int)Math.floor(var9.getZ() * var3 + var10.getZ() * var5 + var2.getZ() * var7)
         };
      }
   }
}
