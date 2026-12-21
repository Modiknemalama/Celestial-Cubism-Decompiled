package dev.cubism.worldgen.structure;

import com.mojang.datafixers.util.Pair;
import dev.cubism.cube.SeamLayout;
import dev.cubism.cube.SeamPaths;
import dev.cubism.mixin.structure.ChunkGeneratorInvoker;
import java.util.Map;
import java.util.Set;
import java.util.Map.Entry;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.SectionPos;
import net.minecraft.core.Vec3i;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.Mth;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.StructureManager;
import net.minecraft.world.level.levelgen.structure.Structure;
import net.minecraft.world.level.levelgen.structure.placement.RandomSpreadStructurePlacement;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

public final class CubeStructureSearch {
   private CubeStructureSearch() {
   }

   public static @Nullable Pair<BlockPos, Holder<Structure>> nearest(
      ServerLevel var0, SeamLayout var1, long var2, Map<RandomSpreadStructurePlacement, Set<Holder<Structure>>> var4, BlockPos var5, int var6, boolean var7
   ) {
      Vec3 var8 = Vec3.atCenterOf(var5);
      if (!var1.inRegion(var5.getX(), var5.getZ())) {
         var8 = var1.ownerStorage(var8);
         if (!var1.inRegion(Mth.floor(var8.x), Mth.floor(var8.z))) {
            return null;
         }
      }

      int var9 = var1.faceIndexAt(Mth.floor(var8.x));
      Vec3 var10 = var1.storageToCube(var9, var8.x, var1.centerY + var1.radius + 0.5, var8.z);
      int var11 = var1.spacing / 2;
      int var12 = SeamLayout.FACES.length;
      int[] var13 = new int[var12];
      int[] var14 = new int[var12];
      double[] var15 = new double[var12];
      int[] var16 = new int[3];

      for (int var17 = 0; var17 < var12; var17++) {
         var1.toStorage(var17, Mth.floor(var10.x), Mth.floor(var10.y) + var1.centerY, Mth.floor(var10.z), var16);
         int var18 = var1.offsetX(var17);
         var13[var17] = var18 + Math.clamp(var16[0] - var18, -var11 + 1, var11 - 1);
         var14[var17] = Math.clamp(var16[2], -var11 + 1, var11 - 1);
         var15[var17] = var17 == var9 ? 0.0 : Math.max(0.0, var1.radius - (var16[1] - var1.centerY));
      }

      StructureManager var45 = var0.structureManager();
      Pair var46 = null;
      double var19 = Double.MAX_VALUE;

      for (int var21 = 0; var21 <= var6; var21++) {
         boolean var22 = false;

         for (Entry var23 : var4.entrySet()) {
            RandomSpreadStructurePlacement var25 = (RandomSpreadStructurePlacement)var23.getKey();
            int var26 = var25.spacing();
            int var27 = StructureMargins.of(var25);
            int var28 = var27 == -1 ? 0 : StructureMargins.maxSqueeze(var1, var27);
            double var29 = Math.max(0.0, (var21 - 1) * var26 * 16.0 - var28 - 16.0);

            for (int var31 = 0; var31 < var12; var31++) {
               if (!(Math.hypot(var15[var31], var29) >= var19)) {
                  var22 = true;
                  int var32 = Math.floorDiv(SectionPos.blockToSectionCoord(var13[var31]), var26);
                  int var33 = Math.floorDiv(SectionPos.blockToSectionCoord(var14[var31]), var26);
                  int var34 = var1.offsetX(var31);

                  for (int var35 = -var21; var35 <= var21; var35++) {
                     boolean var36 = var35 == -var21 || var35 == var21;

                     for (int var37 = -var21; var37 <= var21; var37++) {
                        if (var36 || var37 == -var21 || var37 == var21) {
                           int var38 = var32 + var35;
                           int var39 = var33 + var37;
                           if ((var38 + 1) * var26 * 16 > var34 - var11
                              && var38 * var26 * 16 < var34 + var11
                              && (var39 + 1) * var26 * 16 > -var11
                              && var39 * var26 * 16 < var11) {
                              ChunkPos var40 = var25.getPotentialStructureChunk(var2, var38 * var26, var39 * var26);
                              int var41 = var40.getMiddleBlockX();
                              if (var1.inRegion(var41, var40.getMiddleBlockZ()) && var1.faceIndexAt(var41) == var31) {
                                 Pair var42 = ChunkGeneratorInvoker.cubism$structureGeneratingAt(
                                    (Set<Holder<Structure>>)var23.getValue(), var0, var45, var7, var25, var40
                                 );
                                 if (var42 != null) {
                                    double var43 = SeamPaths.distance(var1, var8, Vec3.atCenterOf((Vec3i)var42.getFirst()));
                                    if (var43 >= 0.0 && var43 < var19) {
                                       var19 = var43;
                                       var46 = var42;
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

         if (!var22) {
            break;
         }
      }

      return var46;
   }
}
