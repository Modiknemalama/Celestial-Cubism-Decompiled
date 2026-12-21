package dev.cubism.mixin.worldgen;

import com.google.common.base.Suppliers;
import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.mojang.datafixers.util.Function3;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import dev.cubism.CubismMod;
import dev.cubism.cube.CubePlanetMath;
import dev.cubism.cube.HollowTerrain;
import dev.cubism.cube.IceShelfTerrain;
import dev.cubism.cube.MarsTerrain;
import dev.cubism.cube.PlanetTerrain;
import dev.cubism.cube.SeamLayout;
import dev.cubism.cube.TerminusTerrain;
import dev.cubism.worldgen.CubeSettings;
import dev.cubism.worldgen.FlatLayers;
import dev.cubism.worldgen.GridWorldgen;
import dev.cubism.worldgen.MoonDust;
import dev.cubism.worldgen.structure.SeamFold;
import java.util.EnumSet;
import java.util.Optional;
import java.util.OptionalInt;
import java.util.Map.Entry;
import java.util.concurrent.CompletableFuture;
import java.util.function.Predicate;
import java.util.function.Supplier;
import net.minecraft.core.BlockPos.MutableBlockPos;
import net.minecraft.core.Holder.Reference;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.WorldGenRegion;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.LevelHeightAccessor;
import net.minecraft.world.level.NoiseColumn;
import net.minecraft.world.level.StructureManager;
import net.minecraft.world.level.biome.BiomeManager;
import net.minecraft.world.level.biome.BiomeSource;
import net.minecraft.world.level.biome.Biomes;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.ChunkAccess;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.chunk.LevelChunkSection;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.NoiseBasedChunkGenerator;
import net.minecraft.world.level.levelgen.NoiseChunk;
import net.minecraft.world.level.levelgen.NoiseGeneratorSettings;
import net.minecraft.world.level.levelgen.NoiseSettings;
import net.minecraft.world.level.levelgen.RandomState;
import net.minecraft.world.level.levelgen.Aquifer.FluidPicker;
import net.minecraft.world.level.levelgen.Aquifer.FluidStatus;
import net.minecraft.world.level.levelgen.GenerationStep.Carving;
import net.minecraft.world.level.levelgen.Heightmap.Types;
import net.minecraft.world.level.levelgen.blending.Blender;
import net.minecraft.world.level.levelgen.synth.SimplexNoise;
import org.apache.commons.lang3.mutable.MutableObject;
import org.jspecify.annotations.Nullable;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Mutable;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(NoiseBasedChunkGenerator.class)
public abstract class NoiseBasedChunkGeneratorMixin implements CubeSettings.Holder {
   @Shadow
   @Final
   @Mutable
   public static MapCodec<NoiseBasedChunkGenerator> CODEC;
   @Unique
   private @Nullable CubeSettings cubism$settings;
   @Unique
   private volatile @Nullable SeamLayout cubism$layout;
   @Unique
   private volatile @Nullable NoiseSettings cubism$column;
   @Unique
   private static final int SEA_BARRIER_RANGE = 24;
   @Unique
   private static final int SEA_SURFACE_DEPTH = 8;
   @Unique
   private static final int AQUIFER_CELL_WIDTH = 16;
   @Shadow
   @Final
   @Mutable
   private Supplier<FluidPicker> globalFluidPicker;
   @Unique
   private static final float LAVA_SHORE_WOBBLE = 12.0F;
   @Unique
   private static final float LAVA_SHORE_WAVELENGTH = 96.0F;
   @Unique
   private static final float LAVA_SHORE_RAMP_IN = 16.0F;
   @Unique
   private static final float LAVA_SHORE_RAMP_OUT = 20.0F;
   @Unique
   private static final SimplexNoise LAVA_SHORE_NOISE = new SimplexNoise(RandomSource.create(27764202L));

   @Inject(method = "<clinit>", at = @At("TAIL"))
   private static void cubism$codecWithSettings(CallbackInfo var0) {
      CODEC = RecordCodecBuilder.mapCodec(
         var0x -> var0x.group(
               BiomeSource.CODEC.fieldOf("biome_source").forGetter(ChunkGenerator::getBiomeSource),
               NoiseGeneratorSettings.CODEC.fieldOf("settings").forGetter(NoiseBasedChunkGenerator::generatorSettings),
               CubeSettings.CODEC.optionalFieldOf("cubism").forGetter(var0xx -> Optional.ofNullable(((CubeSettings.Holder)var0xx).cubism$settings()))
            )
            .apply(var0x, var0x.stable((Function3)(var0xx, var1, var2) -> {
               NoiseBasedChunkGenerator var3 = new NoiseBasedChunkGenerator(var0xx, var1);
               ((CubeSettings.Holder)var3).cubism$setSettings((CubeSettings)var2.orElse(null));
               return var3;
            }))
      );
   }

   @Override
   public @Nullable CubeSettings cubism$settings() {
      return this.cubism$settings;
   }

   @Override
   public void cubism$setSettings(@Nullable CubeSettings var1) {
      this.cubism$settings = var1;
      this.cubism$column = null;
   }

   @ModifyExpressionValue(
      method = {"iterateNoiseColumn", "fillFromNoise", "getGenDepth", "getMinY"},
      at = @At(
         value = "INVOKE",
         target = "Lnet/minecraft/world/level/levelgen/NoiseGeneratorSettings;noiseSettings()Lnet/minecraft/world/level/levelgen/NoiseSettings;"
      )
   )
   private NoiseSettings cubism$deepColumn(NoiseSettings var1) {
      NoiseSettings var2 = this.cubism$column;
      if (var2 == null) {
         CubeSettings var3 = this.cubism$settings;
         int var4 = var3 != null && ((NoiseBasedChunkGenerator)(Object)this).generatorSettings().is(CubismMod.SEAM_SETTINGS)
            ? Math.min(var1.minY(), var3.columnMinY())
            : var1.minY();
         var2 = var4 == var1.minY()
            ? var1
            : NoiseSettings.create(var4, var1.height() + var1.minY() - var4, var1.noiseSizeHorizontal(), var1.noiseSizeVertical());
         this.cubism$column = var2;
      }

      return var2;
   }

   @Override
   public @Nullable SeamLayout cubism$layout() {
      return this.cubism$layout;
   }

   @Override
   public void cubism$setLayout(@Nullable SeamLayout var1) {
      this.cubism$layout = var1;
   }

   @Inject(method = "<init>", at = @At("TAIL"))
   private void cubism$roundedSea(CallbackInfo var1) {
      Supplier var2 = this.globalFluidPicker;
      this.globalFluidPicker = Suppliers.memoize(() -> {
         FluidPicker var2x = (FluidPicker)var2.get();
         NoiseBasedChunkGenerator var3 = (NoiseBasedChunkGenerator)(Object)this;
         SeamLayout var4 = SeamLayout.of(var3);
         if (var4 == null) {
            return var2x;
         }

         int var5 = ((NoiseGeneratorSettings)var3.generatorSettings().value()).seaLevel();
         BlockState var6 = ((NoiseGeneratorSettings)var3.generatorSettings().value()).defaultFluid();
         return (var4x, var5x, var6x) -> {
            FluidStatus var7 = var2x.computeFluid(var4x, var5x, var6x);
            if (var7.fluidType.is(Blocks.LAVA)) {
               if (var4.nether) {
                  return var7;
               }

               if (cubism$inLavaSea(var4, var4x, var5x, var6x)) {
                  return new FluidStatus(var4.centerY + var4.innerBedrockRadius + 1 + 8 + 1, var7.fluidType);
               }
            }

            return new FluidStatus(var4.seaLevelAt(var4x, var6x, var5), var6);
         };
      });
   }

   @Unique
   private static boolean cubism$inLavaSea(SeamLayout var0, int var1, int var2, int var3) {
      int[] var4 = new int[3];
      var0.toCube(var0.faceIndexAt(var1), var1, var2, var3, var4);
      int var5 = var0.innerBedrockRadius + 1;
      return cubism$top(var4, var0.centerY) - var5 <= 8 && cubism$pastShore(var4, var0.centerY, var5) <= 0.0F;
   }

   @Unique
   private static int cubism$top(int[] var0, int var1) {
      return Math.max(Math.abs(var0[0]), Math.max(Math.abs(var0[1] - var1), Math.abs(var0[2])));
   }

   @Unique
   private static float cubism$pastShore(int[] var0, int var1, int var2) {
      int var3 = Math.abs(var0[0]);
      int var4 = Math.abs(var0[1] - var1);
      int var5 = Math.abs(var0[2]);
      int var6 = Math.max(var3, Math.max(var4, var5));
      int var7 = var3 + var4 + var5 - var6 - Math.min(var3, Math.min(var4, var5));
      double var8 = (double)var2 / Math.max(1, var6) / 96.0;
      float var10 = (float)LAVA_SHORE_NOISE.getValue(var0[0] * var8, (var0[1] - var1) * var8, var0[2] * var8) * 12.0F;
      return var7 - (var2 - 40) + var10;
   }

   @Unique
   private static @Nullable BlockState cubism$lavaShore(SeamLayout var0, int var1, int var2, int var3, @Nullable BlockState var4) {
      int var5 = var0.innerBedrockRadius + 1;
      if (var2 - var0.centerY <= var5 + 8 + 1 && var5 > 40) {
         int[] var6 = new int[3];
         var0.toCube(var0.faceIndexAt(var1), var1, var2, var3, var6);
         int var7 = cubism$top(var6, var0.centerY) - var5;
         if (var7 >= 1 && var7 <= 9) {
            float var8 = cubism$pastShore(var6, var0.centerY, var5);
            float var9 = 9.0F;
            float var10 = var8 <= 0.0F ? var9 * (1.0F + var8 / 16.0F) : var9 * (1.0F - var8 / 20.0F);
            if (var7 <= var10) {
               return null;
            } else {
               return var8 > 0.0F && var4 != null && var4.is(Blocks.LAVA) ? Blocks.AIR.defaultBlockState() : var4;
            }
         } else {
            return var4;
         }
      } else {
         return var4;
      }
   }

   @WrapOperation(
      method = "doFill",
      at = @At(
         value = "INVOKE",
         target = "Lnet/minecraft/world/level/levelgen/NoiseChunk;getInterpolatedState()Lnet/minecraft/world/level/block/state/BlockState;"
      )
   )
   private @Nullable BlockState cubism$seaInsteadOfBarrier(NoiseChunk var1, Operation<BlockState> var2) {
      BlockState var3 = (BlockState)var2.call(new Object[]{var1});
      if (var3 != null && (var3.isAir() || !var3.getFluidState().isEmpty())) {
         int var4 = var1.blockX();
         int var5 = var1.blockY();
         int var6 = var1.blockZ();
         NoiseBasedChunkGenerator var7 = (NoiseBasedChunkGenerator)(Object)this;
         SeamLayout var8 = SeamLayout.of(var7);
         if (var8 == null) {
            return var3;
         }

         if (!var8.nether) {
            BlockState var9 = cubism$lavaShore(var8, var4, var5, var6, var3);
            if (var9 != var3) {
               return var9;
            }
         }

         if (var3 != null && var3.is(Blocks.LAVA)) {
            return var3;
         }

         if (!var8.nearEdge(var4, var6, var8.edgeRounding() + 16)) {
            return var3;
         }

         FluidStatus var10 = this.globalFluidPicker.get().computeFluid(var4, var5, var6);
         return var5 >= var10.fluidLevel - 8 && var5 < ((NoiseGeneratorSettings)var7.generatorSettings().value()).seaLevel() ? var10.at(var5) : var3;
      } else {
         return var3;
      }
   }

   @WrapOperation(
      method = "iterateNoiseColumn",
      at = @At(
         value = "INVOKE",
         target = "Lnet/minecraft/world/level/levelgen/NoiseChunk;getInterpolatedState()Lnet/minecraft/world/level/block/state/BlockState;"
      )
   )
   private @Nullable BlockState cubism$airOutsideWedge(NoiseChunk var1, Operation<BlockState> var2) {
      SeamLayout var3 = SeamLayout.of((NoiseBasedChunkGenerator)(Object)this);
      return var3 != null && !var3.insideWedge(var1.blockX(), var1.blockY(), var1.blockZ())
         ? Blocks.AIR.defaultBlockState()
         : (BlockState)var2.call(new Object[]{var1});
   }

   @WrapMethod(method = "iterateNoiseColumn")
   private OptionalInt cubism$foldedColumn(
      LevelHeightAccessor var1,
      RandomState var2,
      int var3,
      int var4,
      @Nullable MutableObject<NoiseColumn> var5,
      @Nullable Predicate<BlockState> var6,
      Operation<OptionalInt> var7
   ) {
      SeamLayout var8 = SeamLayout.of((NoiseBasedChunkGenerator)(Object)this);
      if (var8 != null) {
         SeamFold.Fold var9 = var8.foldOfColumn(var3, var4);
         if (var9 != null) {
            return (OptionalInt)var7.call(new Object[]{var1, var2, var9.x(var3, var4), var9.z(var3, var4), var5, var6});
         }
      }

      return (OptionalInt)var7.call(new Object[]{var1, var2, var3, var4, var5, var6});
   }

   @Inject(method = "createBiomes", at = @At("HEAD"), cancellable = true)
   private void cubism$voidInEmptyChunks(
      RandomState var1, Blender var2, StructureManager var3, ChunkAccess var4, CallbackInfoReturnable<CompletableFuture<ChunkAccess>> var5
   ) {
      SeamLayout var6 = SeamLayout.of((ChunkGenerator)(Object)this);
      if (var6 != null) {
         int var7 = var4.getPos().getMiddleBlockX();
         int var8 = var4.getPos().getMiddleBlockZ();
         SeamLayout var9 = var6.gridAt(var7, var8);
         if (var9.emptyChunk(var4.getPos())) {
            Reference var10 = var3.registryAccess().lookupOrThrow(Registries.BIOME).getOrThrow(Biomes.THE_VOID);
            var4.fillBiomesFromNoise((var1x, var2x, var3x, var4x) -> var10, var1.sampler());
            var5.setReturnValue(CompletableFuture.completedFuture(var4));
         } else {
            GridWorldgen var11 = var9 == var6 ? null : GridWorldgen.of(var9);
            if (var11 != null) {
               var5.setReturnValue(var11.generator().createBiomes(var11.randomState(), var2, var3, var4));
            }
         }
      }
   }

   @Inject(method = "fillFromNoise", at = @At("HEAD"), cancellable = true)
   private void cubism$noTerrainInEmptyChunks(
      Blender var1, RandomState var2, StructureManager var3, ChunkAccess var4, CallbackInfoReturnable<CompletableFuture<ChunkAccess>> var5
   ) {
      SeamLayout var6 = SeamLayout.of((NoiseBasedChunkGenerator)(Object)this);
      if (var6 != null) {
         int var7 = var4.getPos().getMiddleBlockX();
         int var8 = var4.getPos().getMiddleBlockZ();
         SeamLayout var9 = var6.gridAt(var7, var8);
         if (var9.emptyChunk(var4.getPos())) {
            var5.setReturnValue(CompletableFuture.completedFuture(var4));
         } else {
            PlanetTerrain var10 = var9.planetTerrain();
            if (var10 != null && var9.inRegion(var7, var8)) {
               GridWorldgen var15 = GridWorldgen.of(var9);
               long var12 = var15 == null ? 0L : var15.seed();
               IceShelfTerrain var14 = var10.iceShelf().orElse(null);
               if (HollowTerrain.hasMass(var9)) {
                  HollowTerrain.fill(var4, var9);
               } else if (TerminusTerrain.isTerminus(var9)) {
                  TerminusTerrain.fill(var4, var9, var12);
               } else if (var14 == null) {
                  cubism$fillPlanet(var4, var9, var10, var12);
               } else {
                  var14.fill(var4, var9, var12, var10.foundation().defaultBlockState());
               }

               var5.setReturnValue(CompletableFuture.completedFuture(var4));
            } else {
               GridWorldgen var11 = var9 == var6 ? null : GridWorldgen.of(var9);
               if (var11 != null) {
                  var5.setReturnValue(var11.generator().fillFromNoise(var1, var11.randomState(), var3, var4));
               }
            }
         }
      }
   }

   @Inject(method = "spawnOriginalMobs", at = @At("HEAD"), cancellable = true)
   private void cubism$noMobsInEmptyChunks(WorldGenRegion var1, CallbackInfo var2) {
      SeamLayout var3 = SeamLayout.of((NoiseBasedChunkGenerator)(Object)this);
      if (var3 != null && (var3.emptyChunk(var1.getCenter()) || var3.gridAt(var1.getCenter().getMiddleBlockX(), var1.getCenter().getMiddleBlockZ()) != var3)) {
         var2.cancel();
      }
   }

   @ModifyReturnValue(method = "fillFromNoise", at = @At("RETURN"))
   private CompletableFuture<ChunkAccess> cubism$clearOutsideWedge(CompletableFuture<ChunkAccess> var1) {
      SeamLayout var2 = SeamLayout.of((NoiseBasedChunkGenerator)(Object)this);
      return var2 == null ? var1 : var1.thenApply(var1x -> {
         SeamLayout var2x = var2.gridAt(var1x.getPos().getMiddleBlockX(), var1x.getPos().getMiddleBlockZ());
         if (var2x.flat() != null) {
            fillFlat(var1x, var2x, var2x.flat());
         }

         if (var2x == var2 && MoonDust.MOON.equals(var2x.gridId()) && var2x.inRegion(var1x.getPos().getMiddleBlockX(), var1x.getPos().getMiddleBlockZ())) {
            GridWorldgen var3 = GridWorldgen.of(var2x);
            if (var3 != null) {
               cubism$carveLunarTubes(var1x, var2x, var3.seed());
            }
         }

         clearOutsideWedge(var1x, var2x);
         return (ChunkAccess)var1x;
      });
   }

   @Inject(
      method = "buildSurface(Lnet/minecraft/server/level/WorldGenRegion;Lnet/minecraft/world/level/StructureManager;Lnet/minecraft/world/level/levelgen/RandomState;Lnet/minecraft/world/level/chunk/ChunkAccess;)V",
      at = @At("HEAD"),
      cancellable = true
   )
   private void cubism$surfaceForGrid(WorldGenRegion var1, StructureManager var2, RandomState var3, ChunkAccess var4, CallbackInfo var5) {
      SeamLayout var6 = SeamLayout.of((NoiseBasedChunkGenerator)(Object)this);
      if (var6 != null) {
         ChunkPos var7 = var4.getPos();
         SeamLayout var8 = var6.gridAt(var7.getMiddleBlockX(), var7.getMiddleBlockZ());
         if (var8.emptyChunk(var7) || var8.flat() != null || var8.planetTerrain() != null) {
            var5.cancel();
         } else if (var8 != var6) {
            GridWorldgen var9 = GridWorldgen.of(var8);
            if (var9 != null) {
               var9.generator().buildSurface(var1, var2, var9.randomState(), var4);
               var5.cancel();
            }
         }
      }
   }

   @Inject(method = "applyCarvers", at = @At("HEAD"), cancellable = true)
   private void cubism$carversForGrid(
      WorldGenRegion var1, long var2, RandomState var4, BiomeManager var5, StructureManager var6, ChunkAccess var7, Carving var8, CallbackInfo var9
   ) {
      SeamLayout var10 = SeamLayout.of((NoiseBasedChunkGenerator)(Object)this);
      if (var10 != null) {
         ChunkPos var11 = var7.getPos();
         SeamLayout var12 = var10.gridAt(var11.getMiddleBlockX(), var11.getMiddleBlockZ());
         if (var12.emptyChunk(var11) || var12.flat() != null || var12.planetTerrain() != null || MoonDust.MOON.equals(var12.gridId())) {
            var9.cancel();
         } else if (var12 != var10) {
            GridWorldgen var13 = GridWorldgen.of(var12);
            if (var13 != null) {
               var13.generator()
                  .applyCarvers(
                     var1,
                     var2,
                     var13.randomState(),
                     var5.withDifferentSource(
                        (var1x, var2x, var3) -> var13.generator().getBiomeSource().getNoiseBiome(var1x, var2x, var3, var13.randomState().sampler())
                     ),
                     var6,
                     var7,
                     var8
                  );
               var9.cancel();
            }
         }
      }
   }

   @Unique
   private static void cubism$carveLunarTubes(ChunkAccess var0, SeamLayout var1, long var2) {
      MutableBlockPos var4 = new MutableBlockPos();
      int[] var5 = new int[3];
      int var6 = var0.getPos().getMinBlockX();
      int var7 = var0.getPos().getMinBlockZ();

      for (int var8 = var6; var8 < var6 + 16; var8++) {
         for (int var9 = var7; var9 < var7 + 16; var9++) {
            if (var1.inRegion(var8, var9)) {
               int var10 = var1.faceIndexAt(var8);
               int var11 = var0.getHeight(Types.WORLD_SURFACE_WG, var8 & 15, var9 & 15);

               for (int var12 = var11; var12 >= Math.max(var1.centerY, var11 - 63); var12--) {
                  var1.toCube(var10, var8, var12, var9, var5);
                  if (var1.ownerFace(var5[0], var5[1], var5[2]) == var10
                     && MarsTerrain.cave(var2 + 529L, var5[0], var5[1] - var1.centerY, var5[2], var11 - var12 + 1, false)) {
                     var0.setBlockState(var4.set(var8, var12, var9), Blocks.AIR.defaultBlockState(), false);
                  }
               }
            }
         }
      }
   }

   @Unique
   private static void cubism$fillPlanet(ChunkAccess var0, SeamLayout var1, PlanetTerrain var2, long var3) {
      int var5 = var0.getPos().getMinBlockX();
      int var6 = var0.getPos().getMinBlockZ();
      MutableBlockPos var7 = new MutableBlockPos();
      PlanetTerrain.Relief var8 = var2.noise().orElse(null);
      boolean var9 = MarsTerrain.isMars(var1);
      Block var10 = var9 ? (Block)BuiltInRegistries.BLOCK.get(ResourceLocation.fromNamespaceAndPath("cubism", "martian_basalt")) : var2.foundation();
      Block var11 = var9 ? (Block)BuiltInRegistries.BLOCK.get(ResourceLocation.fromNamespaceAndPath("cubism", "hematite_ore")) : null;
      double var12 = var9 ? 25.0 : (var8 == null ? 0.0 : var8.amplitude());
      int[] var14 = new int[3];
      double var15 = var1.polarScale();
      int var17 = var1.edgeRounding();
      int var18 = var1.offsetY(0);
      double[] var19 = new double[3];

      for (int var20 = 0; var20 < 16; var20++) {
         for (int var21 = 0; var21 < 16; var21++) {
            int var22 = var5 + var20;
            int var23 = var6 + var21;
            if (var1.inRegion(var22, var23)) {
               int var24 = var1.faceIndexAt(var22);
               int var25 = var22 - var1.offsetX(var24);
               int var26 = var2.elevation(var24, var25, var23);
               boolean var27 = var9 && MarsTerrain.region(MarsTerrain.color(var24, var25, var23, var1.radius)) == MarsTerrain.Region.BASALT;
               var1.toCube(var24, var22, var18, var23, var14);
               if (!(var1.terrainDistance(var14[0], var14[1] - var18, var14[2]) >= var26 + var12)) {
                  boolean var28 = var9 && Math.max(Math.abs(var25), Math.abs(var23)) <= var1.radius - var17;
                  double var29 = 0.0;
                  if (var28) {
                     var1.toCube(var24, var22, var1.surfaceY, var23, var14);
                     CubePlanetMath.roundedCubeSurfacePoint(var14[0], var14[1] - var18, var14[2], var1.radius, var17, var19);
                     var29 = MarsTerrain.relief(var3, var19);
                  }

                  int var31 = Math.min(var0.getMaxBuildHeight() - 1, var1.surfaceY + var26 + (int)Math.ceil(var28 ? var29 : var12));

                  for (int var32 = Math.max(var0.getMinBuildHeight(), var18); var32 <= var31; var32++) {
                     var1.toCube(var24, var22, var32, var23, var14);
                     if (var1.ownerFace(var14[0], var14[1], var14[2]) == var24) {
                        double var33 = (var14[1] - var18) / var15;
                        double var35 = -CubePlanetMath.roundedCubeDistance(var14[0], var33, var14[2], var1.radius, var17) + var26;
                        if (var28) {
                           var35 += var29;
                        } else if ((var9 || var8 != null) && var35 > -var12 && var35 <= var12 + (var9 ? 85 : 5)) {
                           CubePlanetMath.roundedCubeSurfacePoint(var14[0], var33, var14[2], var1.radius, var17, var19);
                           var35 += var9 ? MarsTerrain.relief(var3, var19) : var8.height(var3, var19[0], var19[1], var19[2]);
                        }

                        if (!(var35 <= 0.0) && (!var9 || !MarsTerrain.cave(var3, var14[0], var14[1] - var18, var14[2], var35, true))) {
                           Block var37 = var35 <= (var27 ? 1.0 : (var9 ? 3.0 : 1.0))
                              ? var2.surface()
                              : (var27 && var35 < 18.0 ? var10 : (var35 <= 5.0 ? var2.subsurface() : var2.foundation()));
                           if (var11 != null && MarsTerrain.hematite(var3, var14[0], var14[1] - var18, var14[2], var35)) {
                              var37 = var11;
                           }

                           var0.setBlockState(var7.set(var22, var32, var23), var37.defaultBlockState(), false);
                        }
                     }
                  }
               }
            }
         }
      }

      Heightmap.primeHeightmaps(var0, EnumSet.of(Types.WORLD_SURFACE_WG, Types.OCEAN_FLOOR_WG));
   }

   private static void fillFlat(ChunkAccess var0, SeamLayout var1, FlatLayers var2) {
      int var3 = var0.getPos().getMinBlockX();
      int var4 = var0.getPos().getMinBlockZ();

      for (int var5 = 0; var5 < 16; var5++) {
         for (int var6 = 0; var6 < 16; var6++) {
            if (var1.inRegion(var3 + var5, var4 + var6)) {
               for (int var7 = var0.getMinBuildHeight(); var7 < var0.getMaxBuildHeight(); var7++) {
                  BlockState var8 = var2.at(var1.depthAt(var3 + var5, var7, var4 + var6), var1.deepslateDepth, var1.coreDepth - 1);
                  LevelChunkSection var9 = var0.getSection(var0.getSectionIndex(var7));
                  if (var9.getBlockState(var5, var7 & 15, var6) != var8) {
                     var9.setBlockState(var5, var7 & 15, var6, var8, false);
                  }
               }
            }
         }
      }

      EnumSet var10 = EnumSet.noneOf(Types.class);

      for (Entry var11 : var0.getHeightmaps()) {
         var10.add((Types)var11.getKey());
         var0.setHeightmap((Types)var11.getKey(), new long[((Heightmap)var11.getValue()).getRawData().length]);
      }

      Heightmap.primeHeightmaps(var0, var10);
   }

   private static void clearOutsideWedge(ChunkAccess var0, SeamLayout var1) {
      BlockState var2 = Blocks.AIR.defaultBlockState();
      int var3 = var0.getPos().getMinBlockX();
      int var4 = var0.getPos().getMinBlockZ();
      boolean var5 = false;

      for (int var6 = 0; var6 < 16; var6++) {
         for (int var7 = 0; var7 < 16; var7++) {
            int var8 = Math.min(var0.getMaxBuildHeight(), var1.wedgeFloor(var3 + var6, var4 + var7));
            int var9 = var0.getMinBuildHeight();

            while (var9 < var8) {
               LevelChunkSection var10 = var0.getSection(var0.getSectionIndex(var9));
               int var11 = Math.min(var8, (var9 & -16) + 16);
               if (!var10.hasOnlyAir()) {
                  for (; var9 < var11; var9++) {
                     if (!var10.getBlockState(var6, var9 & 15, var7).isAir()) {
                        var10.setBlockState(var6, var9 & 15, var7, var2, false);
                        var5 = true;
                     }
                  }
               }

               var9 = var11;
            }
         }
      }

      if (var5) {
         EnumSet var12 = EnumSet.noneOf(Types.class);

         for (Entry var13 : var0.getHeightmaps()) {
            var12.add((Types)var13.getKey());
            var0.setHeightmap((Types)var13.getKey(), new long[((Heightmap)var13.getValue()).getRawData().length]);
         }

         Heightmap.primeHeightmaps(var0, var12);
      }
   }
}
