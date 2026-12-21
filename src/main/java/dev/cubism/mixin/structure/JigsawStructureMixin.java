package dev.cubism.mixin.structure;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;
import dev.cubism.cube.SeamLayout;
import dev.cubism.worldgen.VanillaHeights;
import java.util.Optional;
import java.util.function.Consumer;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.QuartPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.levelgen.WorldGenerationContext;
import net.minecraft.world.level.levelgen.Heightmap.Types;
import net.minecraft.world.level.levelgen.heightproviders.HeightProvider;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.level.levelgen.structure.pieces.StructurePiecesBuilder;
import net.minecraft.world.level.levelgen.structure.BuiltinStructures;
import net.minecraft.world.level.levelgen.structure.Structure;
import net.minecraft.world.level.levelgen.structure.Structure.GenerationContext;
import net.minecraft.world.level.levelgen.structure.Structure.GenerationStub;
import net.minecraft.world.level.levelgen.structure.pools.DimensionPadding;
import net.minecraft.world.level.levelgen.structure.pools.StructureTemplatePool;
import net.minecraft.world.level.levelgen.structure.pools.alias.PoolAliasLookup;
import net.minecraft.world.level.levelgen.structure.structures.JigsawStructure;
import net.minecraft.world.level.levelgen.structure.templatesystem.LiquidSettings;
import org.jspecify.annotations.Nullable;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(JigsawStructure.class)
public abstract class JigsawStructureMixin {
   private static final int FLOOR_MARGIN = 32;
   private static final int STEP = 4;
   @Unique
   private static final int LAVA_CLEARANCE = 4;
   @Unique
   private static final int SURFACE_COVER = 16;
   @Unique
   private static final int CITY_BELOW_START = 25;
   @Unique
   private static final int CITY_ABOVE_START = 17;

   @WrapOperation(
      method = "findGenerationPoint",
      at = @At(
         value = "INVOKE",
         target = "Lnet/minecraft/world/level/levelgen/heightproviders/HeightProvider;sample(Lnet/minecraft/util/RandomSource;Lnet/minecraft/world/level/levelgen/WorldGenerationContext;)I"
      )
   )
   private int cubism$startInBiome(
      HeightProvider var1, RandomSource var2, WorldGenerationContext var3, Operation<Integer> var4, @Local(argsOnly = true) GenerationContext var5
   ) {
      if (((JigsawStructureAccessor)(Object)this).cubism$projectStartToHeightmap().isPresent()) {
         VanillaHeights var12 = (VanillaHeights)var3;
         SeamLayout var13 = var12.cubism$layout();
         var12.cubism$setLayout(null);

         try {
            return (Integer)var4.call(new Object[]{var1, var2, var3});
         } finally {
            var12.cubism$setLayout(var13);
         }
      } else {
         int var6 = (Integer)var4.call(new Object[]{var1, var2, var3});
         if (SeamLayout.of(var5.chunkGenerator()) != null && BuiltinStructures.ANCIENT_CITY.equals(this.cubism$key(var5))) {
            int var7 = QuartPos.fromBlock(var5.chunkPos().getMinBlockX());
            int var8 = QuartPos.fromBlock(var5.chunkPos().getMinBlockZ());

            for (int var9 = var6; var9 >= var5.heightAccessor().getMinBuildHeight() + 32; var9 -= 4) {
               if (var5.validBiome().test(var5.biomeSource().getNoiseBiome(var7, QuartPos.fromBlock(var9), var8, var5.randomState().sampler()))) {
                  return var9;
               }
            }

            return var6;
         } else {
            return var6;
         }
      }
   }

   @WrapOperation(
      method = "findGenerationPoint",
      at = @At(
         value = "INVOKE",
         target = "Lnet/minecraft/world/level/levelgen/structure/pools/JigsawPlacement;addPieces(Lnet/minecraft/world/level/levelgen/structure/Structure$GenerationContext;Lnet/minecraft/core/Holder;Ljava/util/Optional;ILnet/minecraft/core/BlockPos;ZLjava/util/Optional;ILnet/minecraft/world/level/levelgen/structure/pools/alias/PoolAliasLookup;Lnet/minecraft/world/level/levelgen/structure/pools/DimensionPadding;Lnet/minecraft/world/level/levelgen/structure/templatesystem/LiquidSettings;)Ljava/util/Optional;"
      )
   )
   private Optional<GenerationStub> cubism$clearOfTheLavaSea(
      GenerationContext var1,
      Holder<StructureTemplatePool> var2,
      Optional<ResourceLocation> var3,
      int var4,
      BlockPos var5,
      boolean var6,
      Optional<Types> var7,
      int var8,
      PoolAliasLookup var9,
      DimensionPadding var10,
      LiquidSettings var11,
      Operation<Optional<GenerationStub>> var12
   ) {
      SeamLayout var13 = SeamLayout.of(var1.chunkGenerator());
      ResourceKey var14 = var13 != null && !var13.nether ? this.cubism$key(var1) : null;
      boolean var15 = BuiltinStructures.ANCIENT_CITY.equals(var14);
      if (!var15 && !BuiltinStructures.TRIAL_CHAMBERS.equals(var14)) {
         return (Optional<GenerationStub>)var12.call(new Object[]{var1, var2, var3, var4, var5, var6, var7, var8, var9, var10, var11});
      }

      int var16 = var13.centerY + var13.innerBedrockRadius + 1 + 8 + 1 + 4;
      int var17 = var13.surfaceY - 16;
      int var18 = var15 ? cubism$lift(var5.getY() - 25, var5.getY() + 17, var16, var17) : 0;
      Optional<GenerationStub> var19 = var12.call(new Object[]{var1, var2, var3, var4, var5.above(var18), var6, var7, var8, var9, var10, var11});
      Optional<Consumer<StructurePiecesBuilder>> var20 = var19.flatMap(var0 -> var0.generator().left());
      return var20.isEmpty() ? var19 : Optional.of(new GenerationStub(((GenerationStub)var19.get()).position().below(var18), var3x -> {
         var20.get().accept(var3x);
         BoundingBox var4x = var3x.getBoundingBox();
         int var5x = cubism$lift(var4x.minY(), var4x.maxY(), var16, var17);
         if (var5x > 0) {
            var3x.offsetPiecesVertically(var5x);
         }
      }));
   }

   @Unique
   private static int cubism$lift(int var0, int var1, int var2, int var3) {
      return Math.max(0, Math.min(var2 - var0, var3 - var1));
   }

   @Unique
   private @Nullable ResourceKey<Structure> cubism$key(GenerationContext var1) {
      return (ResourceKey<Structure>)var1.registryAccess().registryOrThrow(Registries.STRUCTURE).getResourceKey((Structure)(Object)this).orElse(null);
   }
}
