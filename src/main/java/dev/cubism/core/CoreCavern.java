package dev.cubism.core;

import dev.cubism.cube.SeamLayout;
import java.util.ArrayList;
import net.minecraft.core.BlockPos;
import net.minecraft.core.BlockPos.MutableBlockPos;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.feature.Feature;
import net.minecraft.world.level.levelgen.feature.FeaturePlaceContext;
import net.minecraft.world.level.levelgen.feature.configurations.NoneFeatureConfiguration;

public final class CoreCavern extends Feature<NoneFeatureConfiguration> {
   public static final int BEDROCK_TOP = 1;
   public static final int LAVA_SEA_HEIGHT = 8;
   public static final int LAVA_SEA_EDGE_MARGIN = 40;
   private static final int SHELL = 2;
   private static final double BUDDING_EDGE = 0.016666666666666666;
   private static final double BUDDING_CORNER = 0.5;
   private static final double BUDDING_EDGE_MAX_SCALE = 4.0;
   private static final int BUDDING_EDGE_BASE_RADIUS = 64;
   private static final double PREGROWN_CHANCE = 0.3333333333333333;
   private static final int CORNER_REACH = 1;
   private static final int EDGE_REACH = 3;

   public CoreCavern() {
      super(NoneFeatureConfiguration.CODEC);
   }

   public boolean place(FeaturePlaceContext<NoneFeatureConfiguration> var1) {
      WorldGenLevel var2 = var1.level();
      var1.random();
      BlockPos var3 = var1.origin();
      SeamLayout var4 = SeamLayout.of(var2.getLevel());
      if (var4 != null && !var4.nether && !var4.isCompanion() && var4.inRegion(var3.getX(), var3.getZ())) {
         int var5 = var3.getX() & -16;
         int var6 = var3.getZ() & -16;
         int var7 = var4.faceIndexAt(var5);
         int var8 = var4.innerBedrockRadius + 1;
         int var9 = var4.centerY + var8 - 1;
         long var10 = var2.getSeed();
         double var12 = 0.016666666666666666 * Math.clamp(Math.sqrt(var4.innerBedrockRadius / 64.0), 1.0, 4.0);
         BlockState var14 = Blocks.BEDROCK.defaultBlockState();
         BlockState var15 = Blocks.AIR.defaultBlockState();
         BlockState var16 = ((Block)CoreBlocks.BUDDING_BEDROCK.get()).defaultBlockState();
         MutableBlockPos var17 = new MutableBlockPos();
         boolean var18 = false;
         ArrayList<int[]> var19 = new ArrayList<>();
         int[] var20 = new int[3];

         for (int var21 = 0; var21 < 16; var21++) {
            for (int var22 = 0; var22 < 16; var22++) {
               int var23 = var5 + var21;
               int var24 = var6 + var22;
               int var25 = columnFrom(var4, var2, var7, var23, var24);

               for (int var26 = var25; var26 <= var9 + 1; var26++) {
                  var4.toCube(var7, var23, var26, var24, var20);
                  if (var4.ownerFace(var20[0], var20[1], var20[2]) == var7) {
                     int var27 = var20[1] - var4.centerY;
                     int var28 = Math.abs(var20[0]);
                     int var29 = Math.abs(var27);
                     int var30 = Math.abs(var20[2]);
                     int var31 = Math.max(var28, Math.max(var29, var30));
                     BlockState var32 = var31 <= var8 - 2 ? var15 : var14;
                     if (var31 == var8) {
                        int var33 = Math.min(var28, Math.min(var29, var30));
                        int var34 = var28 + var29 + var30 - var31 - var33;
                        double var35 = var31 - var33 <= 1 ? 0.5 : (var31 - var34 <= 3 ? var12 : 0.0);
                        if (var35 > 0.0 && touchesAir(var4, var2, var17, var23, var26, var24) && unit(var10 + 31L, var20[0], var27, var20[2]) < var35) {
                           var32 = var16;
                           var19.add(new int[]{var23, var26, var24});
                        }
                     }

                     var17.set(var23, var26, var24);
                     if (var2.getBlockState(var17) != var32) {
                        var2.setBlock(var17, var32, 2);
                        var18 = true;
                     }
                  }
               }
            }
         }

         BlockState var37 = Blocks.HEAVY_CORE.defaultBlockState();
         int[] var38 = new int[3];

         for (int[] var39 : var19) {
            for (int var41 = 0; var41 < 6; var41++) {
               int var42 = var39[0] + (var41 == 0 ? 1 : (var41 == 1 ? -1 : 0));
               int var43 = var39[1] + (var41 == 2 ? 1 : (var41 == 3 ? -1 : 0));
               int var44 = var39[2] + (var41 == 4 ? 1 : (var41 == 5 ? -1 : 0));
               if (var42 >= var5 && var42 < var5 + 16 && var44 >= var6 && var44 < var6 + 16) {
                  var4.toCube(var7, var42, var43, var44, var38);
                  if (var4.ownerFace(var38[0], var38[1], var38[2]) == var7 && !(unit(var10 + 37L, var38[0], var38[1], var38[2]) >= 0.3333333333333333)) {
                     var17.set(var42, var43, var44);
                     if (var2.getBlockState(var17).isAir()) {
                        var2.setBlock(var17, var37, 2);
                     }
                  }
               }
            }
         }

         return var18;
      } else {
         return false;
      }
   }

   private static boolean touchesAir(SeamLayout var0, WorldGenLevel var1, MutableBlockPos var2, int var3, int var4, int var5) {
      for (int var6 = 0; var6 < 6; var6++) {
         var2.set(var3 + (var6 == 0 ? 1 : (var6 == 1 ? -1 : 0)), var4 + (var6 == 2 ? 1 : (var6 == 3 ? -1 : 0)), var5 + (var6 == 4 ? 1 : (var6 == 5 ? -1 : 0)));
         if (var0.insideWedge(var2.getX(), var2.getY(), var2.getZ()) && var1.getBlockState(var2).isAir()) {
            return true;
         }
      }

      return false;
   }

   private static int columnFrom(SeamLayout var0, WorldGenLevel var1, int var2, int var3, int var4) {
      int var5 = var3 - var0.offsetX(var2);
      return Math.max(var1.getMinBuildHeight(), var0.centerY + Math.max(Math.abs(var5), Math.abs(var4)));
   }

   private static double unit(long var0, int var2, int var3, int var4) {
      long var5 = var0 ^ var2 * 341873128712L ^ var3 * 132897987541L ^ var4 * 42317861L;
      var5 = (var5 ^ var5 >>> 33) * -49064778989728563L;
      var5 = (var5 ^ var5 >>> 33) * -4265267296055464877L;
      var5 ^= var5 >>> 33;
      return (var5 >>> 11) * 1.110223E-16F;
   }
}
