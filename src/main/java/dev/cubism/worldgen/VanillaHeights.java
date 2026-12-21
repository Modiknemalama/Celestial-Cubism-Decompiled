package dev.cubism.worldgen;

import dev.cubism.cube.SeamLayout;
import dev.cubism.mixin.worldgen.TrapezoidHeightAccessor;
import dev.cubism.mixin.worldgen.UniformHeightAccessor;
import net.minecraft.world.level.levelgen.VerticalAnchor;
import net.minecraft.world.level.levelgen.WorldGenerationContext;
import net.minecraft.world.level.levelgen.VerticalAnchor.AboveBottom;
import net.minecraft.world.level.levelgen.VerticalAnchor.Absolute;
import net.minecraft.world.level.levelgen.VerticalAnchor.BelowTop;
import net.minecraft.world.level.levelgen.heightproviders.HeightProvider;
import org.jspecify.annotations.Nullable;

public interface VanillaHeights {
   int MIN_Y = -64;
   int TOP_Y = 319;
   int SEA_LEVEL = 63;

   @Nullable SeamLayout cubism$layout();

   void cubism$setLayout(@Nullable SeamLayout var1);

   static int toStorage(WorldGenerationContext var0, int var1) {
      SeamLayout var2 = ((VanillaHeights)var0).cubism$layout();
      return var2 == null ? var1 : var2.storageY(var1);
   }

   static float stretch(HeightProvider var0, WorldGenerationContext var1) {
      if (((VanillaHeights)var1).cubism$layout() == null) {
         return 1.0F;
      }

      VerticalAnchor var2;
      VerticalAnchor var3;
      if (var0 instanceof UniformHeightAccessor var4) {
         var2 = var4.cubism$min();
         var3 = var4.cubism$max();
      } else {
         if (!(var0 instanceof TrapezoidHeightAccessor var5)) {
            return 1.0F;
         }

         var2 = var5.cubism$min();
         var3 = var5.cubism$max();
      }

      Integer var6 = vanillaY(var2);
      Integer var7 = vanillaY(var3);
      if (var6 != null && var7 != null && var7 > var6) {
         int var8 = var3.resolveY(var1) - var2.resolveY(var1);
         return var8 <= 0 ? 1.0F : (float)var8 / (var7 - var6);
      } else {
         return 1.0F;
      }
   }

   private static @Nullable Integer vanillaY(VerticalAnchor var0) {
      return switch (var0) {
         case Absolute var13 -> {
            int var14;
            try {
               var14 = var13.y();
            } catch (Throwable var8) {
               throw new MatchException(var8.toString(), var8);
            }

            int var3 = var14;
            yield var3;
         }
         case AboveBottom var11 -> {
            int var12;
            try {
               var12 = var11.offset();
            } catch (Throwable var7) {
               throw new MatchException(var7.toString(), var7);
            }

            int var4 = var12;
            yield -64 + var4;
         }
         case BelowTop var9 -> {
            int var10;
            try {
               var10 = var9.offset();
            } catch (Throwable var6) {
               throw new MatchException(var6.toString(), var6);
            }

            int var5 = var10;
            yield 319 - var5;
         }
         default -> null;
      };
   }
}
