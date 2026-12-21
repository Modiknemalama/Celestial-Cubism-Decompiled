package dev.cubism.mixin.worldgen;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;
import dev.cubism.cube.SeamLayout;
import dev.cubism.worldgen.VanillaHeights;
import java.util.function.Consumer;
import net.minecraft.core.BlockPos.MutableBlockPos;
import net.minecraft.world.level.LevelHeightAccessor;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.BlockColumn;
import net.minecraft.world.level.levelgen.SurfaceSystem;
import net.minecraft.world.level.levelgen.WorldGenerationContext;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(SurfaceSystem.class)
public abstract class MaterialSystemMixin {
   @Unique
   private static final double TAPER = 16.0;

   @WrapOperation(
      method = "buildSurface",
      at = @At(
         value = "INVOKE",
         target = "Lnet/minecraft/world/level/levelgen/SurfaceSystem;erodedBadlandsExtension(Lnet/minecraft/world/level/chunk/BlockColumn;IIILnet/minecraft/world/level/LevelHeightAccessor;)V"
      )
   )
   private void cubism$hoodoosOnOwnGround(
      SurfaceSystem var1,
      BlockColumn var2,
      int var3,
      int var4,
      int var5,
      LevelHeightAccessor var6,
      Operation<Void> var7,
      @Local(argsOnly = true) WorldGenerationContext var8
   ) {
      cubism$inWedge(var8, var2, var3, var4, var5, var6x -> var7.call(new Object[]{var1, var6x, var3, var4, var5, var6}));
   }

   @WrapOperation(
      method = "buildSurface",
      at = @At(
         value = "INVOKE",
         target = "Lnet/minecraft/world/level/levelgen/SurfaceSystem;frozenOceanExtension(ILnet/minecraft/world/level/biome/Biome;Lnet/minecraft/world/level/chunk/BlockColumn;Lnet/minecraft/core/BlockPos$MutableBlockPos;III)V"
      )
   )
   private void cubism$icebergsOnOwnGround(
      SurfaceSystem var1,
      int var2,
      Biome var3,
      BlockColumn var4,
      MutableBlockPos var5,
      int var6,
      int var7,
      int var8,
      Operation<Void> var9,
      @Local(argsOnly = true) WorldGenerationContext var10
   ) {
      cubism$inWedge(var10, var4, var6, var7, var8, var8x -> var9.call(new Object[]{var1, var2, var3, var8x, var5, var6, var7, var8}));
   }

   @WrapOperation(method = "erodedBadlandsExtension", at = @At(value = "INVOKE", target = "Ljava/lang/Math;min(DD)D", ordinal = 1))
   private double cubism$taperHoodoo(
      double var1, double var3, Operation<Double> var5, @Local(argsOnly = true, ordinal = 0) int var6, @Local(argsOnly = true, ordinal = 1) int var7
   ) {
      return (Double)var5.call(new Object[]{var1, var3}) * cubism$taper(var6, var7);
   }

   @WrapOperation(method = "frozenOceanExtension", at = @At(value = "INVOKE", target = "Ljava/lang/Math;min(DD)D", ordinal = 1))
   private double cubism$taperIceberg(
      double var1, double var3, Operation<Double> var5, @Local(argsOnly = true, ordinal = 1) int var6, @Local(argsOnly = true, ordinal = 2) int var7
   ) {
      return (Double)var5.call(new Object[]{var1, var3}) * cubism$taper(var6, var7);
   }

   @Unique
   private static double cubism$taper(int var0, int var1) {
      SeamLayout var2 = SeamLayout.active();
      if (var2 != null && var2.inRegion(var0, var1)) {
         int var3 = Math.max(Math.abs(var0 - var2.offsetX(var2.faceIndexAt(var0))), Math.abs(var1));
         return Math.clamp((var2.radius - var3) / 16.0, 0.0, 1.0);
      } else {
         return 1.0;
      }
   }

   @Unique
   private static void cubism$inWedge(WorldGenerationContext var0, final BlockColumn var1, final int var2, final int var3, int var4, Consumer<BlockColumn> var5) {
      final SeamLayout var6 = ((VanillaHeights)var0).cubism$layout();
      if (var6 == null) {
         var5.accept(var1);
      } else if (var6.insideWedge(var2, var4 - 1, var3)) {
         BlockColumn var7 = new BlockColumn() {
            public BlockState getBlock(int var1x) {
               return var1.getBlock(var1x);
            }

            public void setBlock(int var1x, BlockState var2x) {
               if (var6.insideWedge(var2, var1x, var3)) {
                  var1.setBlock(var1x, var2x);
               }
            }
         };
         SeamLayout.withActive(var6, () -> {
            var5.accept(var7);
            return null;
         });
      }
   }
}
