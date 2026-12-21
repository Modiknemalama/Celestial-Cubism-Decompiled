package dev.cubism.worldgen;

import dev.cubism.cube.CelestialWorlds;
import dev.cubism.cube.CubePlanetMath;
import dev.cubism.cube.HollowTerrain;
import dev.cubism.cube.IceShelfTerrain;
import dev.cubism.cube.MarsTerrain;
import dev.cubism.cube.PlanetTerrain;
import dev.cubism.cube.SeamLayout;
import dev.cubism.cube.TerminusTerrain;
import java.io.ByteArrayOutputStream;
import java.io.DataOutputStream;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.util.IdentityHashMap;
import java.util.Map;
import java.util.Objects;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.BlockPos.MutableBlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.Mth;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.biome.BiomeSource;
import net.minecraft.world.level.biome.Biomes;
import net.minecraft.world.level.biome.Biome.Precipitation;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.levelgen.NoiseBasedChunkGenerator;
import net.minecraft.world.level.levelgen.NoiseGeneratorSettings;
import net.minecraft.world.level.levelgen.RandomState;
import net.minecraft.world.level.levelgen.Heightmap.Types;
import org.slf4j.LoggerFactory;

public final class PlanetMap {
   public static final int CELLS = 64;
   public static final int BYTES_PER_NODE = 6;
   public static final int NODES = 65;
   public static final int NODE_COUNT = SeamLayout.FACES.length * 65 * 65;
   public static final int MAP_BYTES = NODE_COUNT * 6;
   public static final int PATCH_BYTES = 10;
   public static final int SURVEYED = 2;
   public static final int OPEN = 4;
   private static final int SNOW_TINT = 13227226;
   private static final int ROCK_TINT = 8750720;
   private static final int OCEAN_TINT = 3234697;
   private static final ExecutorService WORKER = Executors.newSingleThreadExecutor(var0 -> {
      Thread var1 = new Thread(var0, "Cubism planet map");
      var1.setDaemon(true);
      return var1;
   });
   private static final Map<SeamLayout, CompletableFuture<byte[]>> MAPS = new IdentityHashMap<>();

   private PlanetMap() {
   }

   public static CompletableFuture<byte[]> of(ServerLevel var0) {
      return of(var0, Objects.requireNonNull(SeamLayout.of(var0)));
   }

   public static synchronized CompletableFuture<byte[]> of(ServerLevel var0, SeamLayout var1) {
      return MAPS.computeIfAbsent(var1, var1x -> {
         PlanetTerrain var2 = var1x.planetTerrain();
         if (var2 != null) {
            return CompletableFuture.completedFuture(buildProfile(var1x, var2, var0.getSeed()));
         }

         PlanetMapCache var3 = PlanetMapCache.forWorld(var0, var1x);
         return CompletableFuture.supplyAsync(() -> {
            byte[] var3x = var3 == null ? null : var3.read();
            if (var3x != null) {
               LoggerFactory.getLogger("cubism").debug("Loaded cached orbital map for {}", var1x.gridId());
               return var3x;
            }

            byte[] var4 = build(var0, var1x);
            if (var3 != null) {
               var3.save(var4);
            }

            return var4;
         }, WORKER);
      });
   }

   public static synchronized void clear() {
      MAPS.clear();
   }

   // $VF: Could not inline inconsistent finally blocks
   // Please report this to the Vineflower issue tracker, at https://github.com/Vineflower/vineflower/issues with a copy of the class file (if you have the rights to distribute it!)
   private static byte[] build(ServerLevel var0, SeamLayout var1) {
      long var2 = System.nanoTime();
      GridWorldgen var4 = GridWorldgen.of(var1);
      ChunkGenerator var5 = var4 == null ? var0.getChunkSource().getGenerator() : var4.generator();
      RandomState var6 = var4 == null ? var0.getChunkSource().randomState() : var4.randomState();
      BiomeSource var7 = var5.getBiomeSource();
      int var8 = var5.getSeaLevel();
      boolean var9 = var5 instanceof NoiseBasedChunkGenerator var10
         && ((NoiseGeneratorSettings)var10.generatorSettings().value()).defaultFluid().is(Blocks.LAVA);
      FlatLayers var11 = var1.flat();
      MutableBlockPos var12 = new MutableBlockPos();
      ByteArrayOutputStream var13 = new ByteArrayOutputStream(MAP_BYTES);

      try {
         Throwable var14 = null;
         Object var15 = null;

         try {
            DataOutputStream var16 = new DataOutputStream(var13);

            try {
               for (int var17 = 0; var17 < SeamLayout.FACES.length; var17++) {
                  for (int var18 = 0; var18 <= 64; var18++) {
                     int var19 = var1.offsetX(var17) + sampleCoordinate(var1.radius, var18);

                     for (int var20 = 0; var20 <= 64; var20++) {
                        int var21 = sampleCoordinate(var1.radius, var20);
                        if (var11 != null) {
                           writeFlatNode(var16, var0, var1, var11, var19, var21);
                        } else {
                           int var22 = var5.getBaseHeight(var19, var21, Types.OCEAN_FLOOR_WG, var0, var6);
                           boolean var23 = var22 < var8;
                           int var24 = var23 ? var8 : var22;
                           Holder var25 = var7.getNoiseBiome(var19 >> 2, var24 >> 2, var21 >> 2, var6.sampler());
                           Biome var26 = (Biome)var25.value();
                           CelestialWorlds.Definition var27 = var1.celestialDefinition();
                           var12.set(var19, var24, var21);
                           boolean var28 = var1.hasAtmosphere() && var26.getPrecipitationAt(var12) == Precipitation.SNOW;
                           int var29 = MoonDust.MOON.equals(var1.gridId())
                              ? LunarSurface.orbitalColor(LunarSurface.light(var1, var19, var21))
                              : (
                                 var27 != null && var27.custom() == null
                                    ? 10920861
                                    : (var9 ? netherColor(var25, var23) : color(var26, var12, var8, var22 <= var8, var8 - var22, var28))
                              );
                           writeNode(var16, var24 - var1.surfaceY, var29, var28);
                        }
                     }
                  }
               }
            } finally {
               if (var16 != null) {
                  var16.close();
               }
            }
         } catch (Throwable var37) {
            if (var14 == null) {
               var14 = var37;
            } else if (var14 != var37) {
               var14.addSuppressed(var37);
            }

            throw var14;
         }
      } catch (IOException var38) {
         throw new UncheckedIOException(var38);
      }

      LoggerFactory.getLogger("cubism").info("Planet map made in {} ms", (System.nanoTime() - var2) / 1000000L);
      return var13.toByteArray();
   }

   // $VF: Could not inline inconsistent finally blocks
   // Please report this to the Vineflower issue tracker, at https://github.com/Vineflower/vineflower/issues with a copy of the class file (if you have the rights to distribute it!)
   private static byte[] buildProfile(SeamLayout var0, PlanetTerrain var1, long var2) {
      PlanetTerrain.Relief var4 = var1.noise().orElse(null);
      IceShelfTerrain var5 = var1.iceShelf().orElse(null);
      double[] var6 = new double[3];
      boolean var7 = HollowTerrain.isHollow(var0);
      boolean var8 = HollowTerrain.DRIFT.equals(var0.gridId());
      boolean var9 = TerminusTerrain.isTerminus(var0);
      boolean var10 = MarsTerrain.isMars(var0);
      int var11 = var1.surface().defaultMapColor().col;
      ByteArrayOutputStream var12 = new ByteArrayOutputStream(MAP_BYTES);

      try {
         Throwable var13 = null;
         Object var14 = null;

         try {
            DataOutputStream var15 = new DataOutputStream(var12);

            try {
               for (int var16 = 0; var16 < SeamLayout.FACES.length; var16++) {
                  int[] var17 = var0.rotation(var16);

                  for (int var18 = 0; var18 <= 64; var18++) {
                     int var19 = sampleCoordinate(var0.radius, var18);

                     for (int var20 = 0; var20 <= 64; var20++) {
                        int var21 = sampleCoordinate(var0.radius, var20);
                        int var22 = var1.elevation(var16, var19, var21);
                        if (var4 != null || var5 != null || var7 || var8 || var9 || var10) {
                           int var23 = var0.radius;
                           CubePlanetMath.roundedCubeSurfacePoint(
                              var17[0] * var19 + var17[1] * var23 + var17[2] * var21,
                              var17[3] * var19 + var17[4] * var23 + var17[5] * var21,
                              var17[6] * var19 + var17[7] * var23 + var17[8] * var21,
                              var23,
                              var0.edgeRounding(),
                              var6
                           );
                           if (var10) {
                              var22 += (int)Math.round(MarsTerrain.relief(var2, var6));
                              writeNode(var15, var22, MarsTerrain.color(var16, var19, var21, var0.radius), false);
                              continue;
                           }

                           if (var7 || var8) {
                              double var40 = var7 ? HollowTerrain.cut(var6[0], var6[1], var6[2], 0.0) : 10.0;
                              int var26 = (int)Math.round(HollowTerrain.elevation(var8, var6[0], var6[1], var6[2]));
                              boolean var27 = var7 && HollowTerrain.cut(var6[0], var6[1], var6[2], 23.0) < 0.0;
                              int var28 = var40 < 0.0 ? (var27 ? 2696242 : 4734802) : (var8 && var6[1] > 0.0 ? 10796493 : var11);
                              writeNode(var15, var40 < 0.0 ? (var27 ? -26 : var26 - 8) : var26, var28, var27 ? 4 : 0);
                              continue;
                           }

                           if (var9) {
                              TerminusTerrain.Surface var39 = TerminusTerrain.sample(var23, var6[0], var6[1], var6[2], var2);
                              writeNode(var15, var39.mapHeight(), var39.color(), false);
                              continue;
                           }

                           if (var5 != null) {
                              IceShelfTerrain.Column var24 = var5.sample(var2, var6[0], var6[1], var6[2]);
                              writeNode(var15, var24.mapHeight(), var24.mapColor(), false);
                              continue;
                           }

                           var22 += (int)Math.round(var4.height(var2, var6[0], var6[1], var6[2]));
                        }

                        writeNode(var15, var22, var11, false);
                     }
                  }
               }
            } finally {
               if (var15 != null) {
                  var15.close();
               }
            }
         } catch (Throwable var36) {
            if (var13 == null) {
               var13 = var36;
            } else if (var13 != var36) {
               var13.addSuppressed(var36);
            }

            throw var13;
         }
      } catch (IOException var37) {
         throw new UncheckedIOException(var37);
      }

      return var12.toByteArray();
   }

   private static void writeFlatNode(DataOutputStream var0, ServerLevel var1, SeamLayout var2, FlatLayers var3, int var4, int var5) throws IOException {
      int var6 = var2.coreDepth - 1;
      int var7 = !var3.surface().defaultBlockState().isAir()
         ? 0
         : (
            var2.deepslateDepth > 1 && !var3.top().defaultBlockState().isAir()
               ? 1
               : (var6 > var2.deepslateDepth && !var3.lower().defaultBlockState().isAir() ? var2.deepslateDepth : var6)
         );
      int var8 = Math.max(var1.getMinBuildHeight(), var2.centerY);
      int var9 = var2.surfaceY;

      while (var8 < var9) {
         int var10 = var8 + (var9 - var8 + 1) / 2;
         if (var2.depthAt(var4, var10, var5) > var7) {
            var8 = var10;
         } else {
            var9 = var10 - 1;
         }
      }

      double var13 = var2.depthAt(var4, var8, var5);
      int var12 = var13 > var7 ? var3.at(var13, var2.deepslateDepth, var6).getBlock().defaultMapColor().col : Blocks.BEDROCK.defaultMapColor().col;
      writeNode(var0, var8 + 1 - var2.surfaceY, var12, false);
   }

   private static void writeNode(DataOutputStream var0, int var1, int var2, boolean var3) throws IOException {
      writeNode(var0, var1, var2, var3 ? 1 : 0);
   }

   private static void writeNode(DataOutputStream var0, int var1, int var2, int var3) throws IOException {
      var0.writeShort(var1);
      var0.writeByte(var2 >> 16);
      var0.writeByte(var2 >> 8);
      var0.writeByte(var2);
      var0.writeByte(var3);
   }

   static int sampleCoordinate(int var0, int var1) {
      return Math.round(-var0 + 2.0F * var0 * var1 / 64.0F);
   }

   private static int netherColor(Holder<Biome> var0, boolean var1) {
      if (var1) {
         return 14442527;
      } else if (var0.is(Biomes.WARPED_FOREST)) {
         return 2649704;
      } else if (var0.is(Biomes.SOUL_SAND_VALLEY)) {
         return 7692373;
      } else if (var0.is(Biomes.BASALT_DELTAS)) {
         return 5328212;
      } else {
         return var0.is(Biomes.CRIMSON_FOREST) ? 8662590 : 7684420;
      }
   }

   static int color(Biome var0, BlockPos var1, int var2, boolean var3, int var4, boolean var5) {
      float var6 = var0.getBaseTemperature();
      if (var3) {
         float var11 = Mth.clamp(1.0F - var4 / 60.0F, 0.35F, 1.0F);
         return scale(waterTint(var0), var11);
      } else {
         int var7 = !var0.hasPrecipitation() && var6 >= 1.0F ? 13678466 : var0.getGrassColor(var1.getX(), var1.getZ()) & 16777215;
         int var8 = var1.getY() - var2;
         int var9 = mix(var7, 8750720, Mth.clamp((var8 - 65.0F) / 66.0F, 0.0F, 1.0F));
         if (var5) {
            float var10 = Mth.clamp(0.36F + 1.7F * (0.15F - var6) + (var8 - 85) * 0.003F, 0.25F, 0.88F);
            return mix(var9, 13227226, var10);
         } else {
            return var9;
         }
      }
   }

   static int waterTint(Biome var0) {
      return mix(3234697, var0.getWaterColor(), 0.46F);
   }

   static int snowTint() {
      return 13227226;
   }

   private static int mix(int var0, int var1, float var2) {
      int var3 = Math.round(Mth.lerp(var2, var0 >> 16 & 0xFF, var1 >> 16 & 0xFF));
      int var4 = Math.round(Mth.lerp(var2, var0 >> 8 & 0xFF, var1 >> 8 & 0xFF));
      int var5 = Math.round(Mth.lerp(var2, var0 & 0xFF, var1 & 0xFF));
      return var3 << 16 | var4 << 8 | var5;
   }

   private static int scale(int var0, float var1) {
      int var2 = (int)((var0 >> 16 & 0xFF) * var1);
      int var3 = (int)((var0 >> 8 & 0xFF) * var1);
      int var4 = (int)((var0 & 0xFF) * var1);
      return var2 << 16 | var3 << 8 | var4;
   }
}
