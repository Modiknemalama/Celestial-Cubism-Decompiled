package dev.cubism.seam;

import dev.cubism.cube.SeamLayout;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.SectionPos;
import net.minecraft.core.BlockPos.MutableBlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ThreadedLevelLightEngine;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.LightLayer;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.ChunkAccess;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.level.lighting.LayerLightEventListener;
import net.minecraft.world.level.lighting.LevelLightEngine;

public final class SeamLight {
   private static final LightLayer[] LAYERS = new LightLayer[]{LightLayer.SKY, LightLayer.BLOCK};

   private SeamLight() {
   }

   public static void onChunkLoad(ServerLevel var0, LevelChunk var1) {
      SeamLayout var2 = SeamLayout.at(var0, var1.getPos().getMiddleBlockX(), var1.getPos().getMiddleBlockZ());
      if (var2 != null) {
         ChunkPos var3 = var1.getPos();
         int var4 = var3.getMinBlockX();
         int var5 = var3.getMinBlockZ();
         int[][] var6 = new int[18][18];

         for (int var7 = 0; var7 < 18; var7++) {
            for (int var8 = 0; var8 < 18; var8++) {
               var6[var7][var8] = lowestInWedge(var2, var4 - 1 + var7, var5 - 1 + var8);
            }
         }

         ThreadedLevelLightEngine var33 = var0.getChunkSource().getLightEngine();
         MutableBlockPos var34 = new MutableBlockPos();
         MutableBlockPos var9 = new MutableBlockPos();
         int[] var10 = new int[3];

         for (int var11 = 1; var11 <= 16; var11++) {
            for (int var12 = 1; var12 <= 16; var12++) {
               int var13 = var6[var11][var12];
               if (var13 != Integer.MIN_VALUE) {
                  int var14 = Math.max(
                     var13, Math.max(Math.max(var6[var11 - 1][var12], var6[var11 + 1][var12]), Math.max(var6[var11][var12 - 1], var6[var11][var12 + 1])) - 1
                  );
                  int var15 = var4 - 1 + var11;
                  int var16 = var5 - 1 + var12;

                  for (int var17 = var13; var17 <= var14; var17++) {
                     Direction[] var21;
                     int var20 = (var21 = Direction.values()).length;

                     for (int var19 = 0; var19 < var20; var19++) {
                        Direction var18 = var21[var19];
                        int var22 = var11 + var18.getStepX();
                        int var23 = var12 + var18.getStepZ();
                        int var24 = var17 + var18.getStepY();
                        if (var24 < var6[var22][var23] && var2.ownerStorage(var15 + var18.getStepX(), var24, var16 + var18.getStepZ(), var10)) {
                           LevelChunk var25 = var0.getChunkSource()
                              .getChunkNow(SectionPos.blockToSectionCoord(var10[0]), SectionPos.blockToSectionCoord(var10[2]));
                           if (var25 != null) {
                              var34.set(var15, var17, var16);
                              var9.set(var10[0], var10[1], var10[2]);
                              LightLayer[] var29 = LAYERS;
                              int var28 = LAYERS.length;

                              for (int var27 = 0; var27 < var28; var27++) {
                                 LightLayer var26 = var29[var27];
                                 LayerLightEventListener var30 = var33.getLayerListener(var26);
                                 int var31 = var30.getLightValue(var34);
                                 int var32 = var30.getLightValue(var9);
                                 if (var31 - var32 >= 2) {
                                    check(var33, var25, var9);
                                 } else if (var32 - var31 >= 2) {
                                    check(var33, var1, var34);
                                 }
                              }
                           }
                        }
                     }
                  }
               }
            }
         }
      }
   }

   private static int lowestInWedge(SeamLayout var0, int var1, int var2) {
      int var3 = var0.wedgeFloor(var1, var2);
      return var3 == Integer.MAX_VALUE ? Integer.MIN_VALUE : var3;
   }

   private static void check(LevelLightEngine var0, ChunkAccess var1, BlockPos var2) {
      BlockState var3 = var1.getBlockState(var2);
      if (var3.getLightBlock(var1, var2) < 15 || var3.getLightEmission() > 0) {
         var0.checkBlock(var2.immutable());
      }
   }
}
