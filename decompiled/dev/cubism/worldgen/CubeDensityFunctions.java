package dev.cubism.worldgen;

import dev.cubism.cube.CubePlanetMath;
import dev.cubism.cube.SeamLayout;
import java.util.IdentityHashMap;
import java.util.Map;
import net.minecraft.util.KeyDispatchDataCodec;
import net.minecraft.util.Mth;
import net.minecraft.world.level.biome.Climate.Sampler;
import net.minecraft.world.level.levelgen.DensityFunction;
import net.minecraft.world.level.levelgen.DensityFunctions;
import net.minecraft.world.level.levelgen.NoiseRouter;
import net.minecraft.world.level.levelgen.Noises;
import net.minecraft.world.level.levelgen.DensityFunction.FunctionContext;
import net.minecraft.world.level.levelgen.DensityFunction.NoiseHolder;
import net.minecraft.world.level.levelgen.DensityFunction.SimpleFunction;
import net.minecraft.world.level.levelgen.DensityFunction.SinglePointContext;
import net.minecraft.world.level.levelgen.DensityFunction.Visitor;
import net.minecraft.world.level.levelgen.DensityFunctions.Noise;
import net.minecraft.world.level.levelgen.DensityFunctions.ShiftedNoise;
import net.minecraft.world.level.levelgen.DensityFunctions.YClampedGradient;
import net.minecraft.world.level.levelgen.synth.BlendedNoise;
import net.neoforged.fml.ModList;
import org.jspecify.annotations.Nullable;

public final class CubeDensityFunctions {
   private CubeDensityFunctions() {
   }

   static NoiseRouter withClimateShift(NoiseRouter var0, int var1, int var2) {
      return new NoiseRouter(
         var0.barrierNoise(),
         var0.fluidLevelFloodednessNoise(),
         var0.fluidLevelSpreadNoise(),
         var0.lavaNoise(),
         shifted(var0.temperature(), var1),
         shifted(var0.vegetation(), var2),
         var0.continents(),
         var0.erosion(),
         var0.depth(),
         var0.ridges(),
         var0.initialDensityWithoutJaggedness(),
         var0.finalDensity(),
         var0.veinToggle(),
         var0.veinRidged(),
         var0.veinGap()
      );
   }

   static Sampler sampler(Sampler var0, SeamLayout var1, boolean var2, int var3, int var4) {
      Visitor var5 = visitor(var1, var2);
      Sampler var6 = new Sampler(
         shifted(var0.temperature().mapAll(var5), var3),
         shifted(var0.humidity().mapAll(var5), var4),
         var0.continentalness().mapAll(var5),
         var0.erosion().mapAll(var5),
         var0.depth().mapAll(var5),
         var0.weirdness().mapAll(var5),
         var0.spawnTarget()
      );
      if (ModList.get().isLoaded("fabric_biome_api_v1")) {
         try {
            long var7 = (Long)Sampler.class.getMethod("fabric_getSeed").invoke(var0);
            Sampler.class.getMethod("fabric_setSeed", long.class).invoke(var6, var7);
         } catch (ReflectiveOperationException var9) {
            throw new IllegalStateException("Could not copy the Forgified Fabric API biome sampler seed", var9);
         }
      }

      return var6;
   }

   private static DensityFunction shifted(DensityFunction var0, int var1) {
      return var1 == 0 ? var0 : DensityFunctions.add(var0, DensityFunctions.constant(var1 / 100.0));
   }

   static Visitor visitor(final SeamLayout var0, final boolean var1) {
      return new Visitor() {
         private final Map<DensityFunction, DensityFunction> transformed = new IdentityHashMap<>();

         public DensityFunction apply(DensityFunction var1x) {
            return this.transformed.computeIfAbsent(var1x, this::transform);
         }

         private DensityFunction transform(DensityFunction var1x) {
            if (var1x instanceof YClampedGradient var2) {
               return new CubeDensityFunctions.RadialGradient(var2, var0, var1);
            } else if (var1x instanceof Noise var3) {
               if (var3.yScale() == 0.0) {
                  return new CubeDensityFunctions.SurfaceNoise(var3, var3.noise(), var3.xzScale(), null, null, null, var0, var1);
               } else {
                  return (DensityFunction)(var1 ? new SeamDensity(var3, var0, var3.yScale() != var3.xzScale()) : var3);
               }
            } else if (var1x instanceof ShiftedNoise var4 && var4.yScale() == 0.0) {
               return new CubeDensityFunctions.SurfaceNoise(var4, var4.noise(), var4.xzScale(), var4.shiftX(), var4.shiftY(), var4.shiftZ(), var0, var1);
            } else {
               return (DensityFunction)(var1 && var1x instanceof BlendedNoise ? new SeamDensity(var1x, var0, var0.nether) : var1x);
            }
         }
      };
   }

   public static float land(float var0, int var1) {
      if (var1 == 0) {
         return var0;
      }

      float var2 = var1 < 0 ? Math.min(-0.22F, var0 * 0.4F - 0.62F) : Math.max(0.05F, var0 * 0.4F + 0.5F);
      return Mth.lerp(Math.abs(var1) / 100.0F, var0, var2);
   }

   private record RadialGradient(YClampedGradient original, SeamLayout layout, boolean storage) implements SimpleFunction {
      public double compute(FunctionContext var1) {
         int var2 = var1.blockX();
         int var3 = var1.blockY();
         int var4 = var1.blockZ();
         if (this.storage) {
            int[] var5 = new int[3];
            this.layout.toCube(this.layout.faceIndexAt(var2), var2, var3, var4, var5);
            var2 = var5[0];
            var3 = var5[1];
            var4 = var5[2];
         }

         int var11 = var3 - this.layout.centerY;
         double var6 = this.layout.nether && Math.max(this.original.fromY(), this.original.toY()) <= 64
            ? Math.max(Math.abs(var2), Math.max(Math.abs(var11), Math.abs(var4))) - this.layout.radius
            : CubePlanetMath.roundedCubeDistance(var2, var11, var4, this.layout.radius, this.layout.edgeRounding());
         int var8 = this.layout.radius - this.layout.innerBedrockRadius;
         double var9 = var6 >= 0.0
            ? this.layout.surfaceY + var6
            : this.layout.surfaceY - (var6 <= -var8 ? 128.0F : CubePlanetMath.vanillaDepth((float)(-var6), this.layout.deepslateDepth, var8));
         return Mth.clampedMap(var9, this.original.fromY(), this.original.toY(), this.original.fromValue(), this.original.toValue());
      }

      public double minValue() {
         return this.original.minValue();
      }

      public double maxValue() {
         return this.original.maxValue();
      }

      public KeyDispatchDataCodec<? extends DensityFunction> codec() {
         return this.original.codec();
      }
   }

   private record SurfaceNoise(
      DensityFunction original,
      NoiseHolder noise,
      double scale,
      @Nullable DensityFunction shiftX,
      @Nullable DensityFunction shiftY,
      @Nullable DensityFunction shiftZ,
      SeamLayout layout,
      boolean storage
   ) implements SimpleFunction {
      public double compute(FunctionContext var1) {
         int var2 = var1.blockX();
         int var3 = var1.blockY();
         int var4 = var1.blockZ();
         if (this.storage) {
            int[] var5 = new int[3];
            this.layout.toCube(this.layout.faceIndexAt(var2), var2, var3, var4, var5);
            var2 = var5[0];
            var3 = var5[1];
            var4 = var5[2];
         }

         double[] var15 = new double[3];
         int var6 = this.layout.nether ? this.layout.radius + this.layout.openHeight / 2 : this.layout.radius;
         CubePlanetMath.roundedCubeSurfacePoint(var2, var3 - this.layout.centerY, var4, var6, this.layout.edgeRounding(), var15);
         double var7 = 0.0;
         double var9 = 0.0;
         double var11 = 0.0;
         if (this.shiftX != null && this.shiftY != null && this.shiftZ != null) {
            SinglePointContext var13 = new SinglePointContext(Mth.floor(var15[0]), Mth.floor(var15[1]), Mth.floor(var15[2]));
            var7 = this.shiftX.compute(var13);
            var9 = this.shiftY.compute(var13);
            var11 = this.shiftZ.compute(var13);
         }

         double var16 = this.noise.getValue(var15[0] * this.scale + var7, var15[1] * this.scale + var9, var15[2] * this.scale + var11);
         return !this.noise.noiseData().is(Noises.CONTINENTALNESS) && !this.noise.noiseData().is(Noises.CONTINENTALNESS_LARGE)
            ? var16
            : CubeDensityFunctions.land((float)var16, this.layout.land());
      }

      public double minValue() {
         return Math.min(-2.0, this.original.minValue());
      }

      public double maxValue() {
         return Math.max(2.0, this.original.maxValue());
      }

      public KeyDispatchDataCodec<? extends DensityFunction> codec() {
         return this.original.codec();
      }
   }
}
