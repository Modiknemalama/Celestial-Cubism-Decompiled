package dev.cubism.mixin.navigation;

import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.mojang.datafixers.util.Pair;
import dev.cubism.cube.SeamLayout;
import dev.cubism.cube.SeamPaths;
import dev.cubism.worldgen.structure.CubeStructureSearch;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.Set;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.HolderSet;
import net.minecraft.core.Vec3i;
import net.minecraft.core.BlockPos.MutableBlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.chunk.ChunkGeneratorStructureState;
import net.minecraft.world.level.levelgen.structure.Structure;
import net.minecraft.world.level.levelgen.structure.placement.RandomSpreadStructurePlacement;
import net.minecraft.world.level.levelgen.structure.placement.StructurePlacement;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(ChunkGenerator.class)
public abstract class ChunkGeneratorDistanceMixin {
   @WrapMethod(method = "findNearestMapStructure")
   private @Nullable Pair<BlockPos, Holder<Structure>> cubism$searchInCube(
      ServerLevel var1, HolderSet<Structure> var2, BlockPos var3, int var4, boolean var5, Operation<Pair<BlockPos, Holder<Structure>>> var6
   ) {
      SeamLayout var7 = SeamLayout.of((ChunkGenerator)(Object)this);
      if (var7 == null) {
         return (Pair<BlockPos, Holder<Structure>>)var6.call(new Object[]{var1, var2, var3, var4, var5});
      }

      ChunkGeneratorStructureState var8 = var1.getChunkSource().getGeneratorState();
      LinkedHashMap<RandomSpreadStructurePlacement, Set<Holder<Structure>>> var9 = new LinkedHashMap<>();
      ArrayList<Holder<Structure>> var10 = new ArrayList<>();

      for (Holder<Structure> var11 : var2) {
         for (StructurePlacement var13 : var8.getPlacementsForStructure(var11)) {
            if (var13 instanceof RandomSpreadStructurePlacement var15) {
               var9.computeIfAbsent(var15, var0 -> new HashSet<>()).add(var11);
            } else if (!var10.contains(var11)) {
               var10.add(var11);
            }
         }
      }

      return SeamLayout.withActive(var7, () -> {
         Pair var9x = var10.isEmpty() ? null : (Pair)var6.call(new Object[]{var1, HolderSet.direct(var10), var3, var4, var5});
         if (!var9.isEmpty() && var1.getServer().getWorldData().worldGenOptions().generateStructures()) {
            Pair var10x = CubeStructureSearch.nearest(var1, var7, var8.getLevelSeed(), var9, var3, var4, var5);
            if (var9x != null && var10x != null) {
               Vec3 var11x = Vec3.atCenterOf(var3);
               double var12 = SeamPaths.distance(var7, var11x, Vec3.atCenterOf((Vec3i)var9x.getFirst()));
               double var14 = SeamPaths.distance(var7, var11x, Vec3.atCenterOf((Vec3i)var10x.getFirst()));
               return var12 >= 0.0 && var12 <= var14 ? var9x : var10x;
            } else {
               return var10x == null ? var9x : var10x;
            }
         } else {
            return var9x;
         }
      });
   }

   @WrapOperation(method = "findNearestMapStructure", at = @At(value = "INVOKE", target = "Lnet/minecraft/core/BlockPos;distSqr(Lnet/minecraft/core/Vec3i;)D"))
   private double cubism$surfaceDistance(BlockPos var1, Vec3i var2, Operation<Double> var3) {
      return this.cubism$distance(var1, var2, var3);
   }

   @WrapOperation(
      method = "getNearestGeneratedStructure",
      at = @At(value = "INVOKE", target = "Lnet/minecraft/core/BlockPos$MutableBlockPos;distSqr(Lnet/minecraft/core/Vec3i;)D"),
      require = 0
   )
   private double cubism$surfaceDistanceOfRing(MutableBlockPos var1, Vec3i var2, Operation<Double> var3) {
      return this.cubism$distance(var1, var2, var3);
   }

   private double cubism$distance(Vec3i var1, Vec3i var2, Operation<Double> var3) {
      SeamLayout var4 = SeamLayout.of((ChunkGenerator)(Object)this);
      if (var4 != null) {
         double var5 = SeamPaths.distance(var4, Vec3.atCenterOf(var1), Vec3.atCenterOf(var2));
         if (var5 >= 0.0) {
            return var5 * var5;
         }
      }

      return (Double)var3.call(new Object[]{var1, var2});
   }
}
