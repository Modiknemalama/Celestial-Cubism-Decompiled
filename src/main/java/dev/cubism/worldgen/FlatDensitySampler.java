package dev.cubism.worldgen;

import dev.cubism.cube.SeamLayout;
import net.minecraft.util.KeyDispatchDataCodec;
import net.minecraft.world.level.levelgen.DensityFunction;
import net.minecraft.world.level.levelgen.DensityFunctions;
import net.minecraft.world.level.levelgen.DensityFunction.FunctionContext;
import net.minecraft.world.level.levelgen.DensityFunction.SimpleFunction;

public record FlatDensitySampler(SeamLayout layout) implements SimpleFunction {
   public double compute(FunctionContext var1) {
      return this.layout.inRegion(var1.blockX(), var1.blockZ()) ? this.layout.depthAt(var1.blockX(), var1.blockY(), var1.blockZ()) : -1.0;
   }

   public double minValue() {
      return -2.1474836E9F;
   }

   public double maxValue() {
      return 2.147483647E9;
   }

   public KeyDispatchDataCodec<? extends DensityFunction> codec() {
      return DensityFunctions.zero().codec();
   }
}
