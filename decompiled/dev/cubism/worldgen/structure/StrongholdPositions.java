package dev.cubism.worldgen.structure;

import dev.cubism.cube.SeamLayout;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Random;
import net.minecraft.world.level.ChunkPos;

public final class StrongholdPositions {
   private static final int MIN_DIAMETER_CHUNKS = 24;
   private static final int MAX_DIAMETER_CHUNKS = 128;
   private static final int SMALL_MAX = 3;
   private static final int MAX_STRONGHOLDS = 128;
   private static final double AREA_PER_STRONGHOLD = 8388608.0;
   private static final double CELL_MARGIN = 0.2;
   private static final int REACH = 64;
   private static final int LEAST_DEPTH = 11;

   private StrongholdPositions() {
   }

   public static int smallCount(int var0) {
      double var1 = (var0 - 24) / 104.0;
      return Math.max(1, Math.min(3, (int)Math.round(1.0 + 2.0 * var1)));
   }

   public static int count(int var0) {
      double var1 = var0 * 16.0;
      int var3 = (int)Math.min(128L, Math.round(6.0 * var1 * var1 / 8388608.0));
      return Math.max(smallCount(var0), var3);
   }

   public static List<ChunkPos> positions(SeamLayout var0, long var1) {
      Random var3 = new Random(var1 * -7046029254386353131L + 22290L);
      ArrayList var4 = new ArrayList();

      for (int var5 = 0; var5 < SeamLayout.FACES.length; var5++) {
         var4.add(var5);
      }

      Collections.shuffle(var4, var3);
      int var23 = var0.radius;
      int var6 = Math.max(0, Math.max(Math.min(var23 / 3, var23 - 11 - 64), var23 - 11 - 128));
      ArrayList var7 = new ArrayList();
      int var8 = count(var0.radius / 8);
      int var9 = var4.size();

      for (int var10 = 0; var10 < var8; var10++) {
         int var11 = var8 / var9 + (var10 % var9 < var8 % var9 ? 1 : 0);
         int var12 = (int)Math.ceil(Math.sqrt(var11));
         int var13 = var10 / var9;
         double var14 = 2.0 * var6 / var12;
         double var16 = var12 > 1 ? 0.2 : 0.0;
         double var18 = -var6 + (var13 % var12 + var16 + (1.0 - 2.0 * var16) * var3.nextDouble()) * var14;
         double var20 = -var6 + (var13 / var12 + var16 + (1.0 - 2.0 * var16) * var3.nextDouble()) * var14;
         int var22 = var0.offsetX((Integer)var4.get(var10 % var9));
         var7.add(new ChunkPos(Math.floorDiv(var22 + (int)Math.round(var18), 16), Math.floorDiv((int)Math.round(var20), 16)));
      }

      return var7;
   }
}
