package dev.cubism.worldgen;

import dev.cubism.cube.SeamLayout;
import net.minecraft.core.Direction;
import net.minecraft.core.Direction.Axis;
import net.minecraft.core.Direction.AxisDirection;
import net.minecraft.util.KeyDispatchDataCodec;
import net.minecraft.world.level.levelgen.DensityFunction;
import net.minecraft.world.level.levelgen.DensityFunction.FunctionContext;
import net.minecraft.world.level.levelgen.DensityFunction.SimpleFunction;
import net.minecraft.world.level.levelgen.DensityFunction.SinglePointContext;

public record SeamDensity(DensityFunction input, SeamLayout layout, boolean upright) implements SimpleFunction {
   private static final int BLEND = 16;

   public double compute(FunctionContext var1) {
      int[] var2 = new int[3];
      int var3 = this.layout.faceIndexAt(var1.blockX());
      this.layout.toCube(var3, var1.blockX(), var1.blockY(), var1.blockZ(), var2);
      if (!this.upright) {
         return this.input.compute(new SinglePointContext(var2[0], var2[1], var2[2]));
      }

      int[] var4 = new int[]{var2[0], var2[1] - this.layout.centerY, var2[2]};
      int var5 = Math.max(Math.abs(var4[0]), Math.max(Math.abs(var4[1]), Math.abs(var4[2])));
      int[] var6 = new int[3];
      double var7 = 0.0;
      int var9 = 0;

      for (int var10 = 0; var10 < 3; var10++) {
         int var11 = 16 - (var5 - Math.abs(var4[var10]));
         if (var11 > 0) {
            Direction var12 = Direction.fromAxisAndDirection(Axis.values()[var10], var4[var10] < 0 ? AxisDirection.NEGATIVE : AxisDirection.POSITIVE);
            int var13 = SeamLayout.indexOf(var12);
            double var14;
            if (var13 == var3) {
               var14 = this.input.compute(var1);
            } else {
               this.layout.toStorage(var13, var2[0], var2[1], var2[2], var6);
               var14 = this.input.compute(new SinglePointContext(var6[0], var6[1], var6[2]));
            }

            var7 += var11 * var14;
            var9 += var11;
         }
      }

      return var7 / var9;
   }

   public double minValue() {
      return this.input.minValue();
   }

   public double maxValue() {
      return this.input.maxValue();
   }

   public KeyDispatchDataCodec<? extends DensityFunction> codec() {
      return this.input.codec();
   }
}
