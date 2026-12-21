package dev.cubism.cube;

import java.util.EnumSet;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.biome.Biomes;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.BlockBehaviour.Properties;
import net.minecraft.world.level.chunk.ChunkAccess;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.Heightmap.Types;
import net.minecraft.world.level.material.MapColor;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredBlock;
import net.neoforged.neoforge.registries.DeferredRegister;
import net.neoforged.neoforge.registries.DeferredRegister.Blocks;
import net.neoforged.neoforge.registries.DeferredRegister.Items;

public final class TerminusTerrain {
   public static final ResourceLocation ID = ResourceLocation.fromNamespaceAndPath("cubism", "terminus");
   private static final int MAX_HEIGHT = 38;
   private static final int WATER_LEVEL = 0;
   private static final int LAVA_LEVEL = -5;
   private static final Blocks MATERIALS = DeferredRegister.createBlocks("cubism");
   private static final Items ITEMS = DeferredRegister.createItems("cubism");
   private static final DeferredBlock<Block> SULFUR = MATERIALS.registerSimpleBlock(
      "sulfur", Properties.of().mapColor(MapColor.COLOR_YELLOW).strength(1.5F, 6.0F)
   );
   private static final DeferredBlock<Block> POTENT_SULFUR = MATERIALS.registerSimpleBlock(
      "potent_sulfur", Properties.of().mapColor(MapColor.COLOR_YELLOW).strength(1.5F, 6.0F)
   );
   private static final DeferredBlock<Block> CINNABAR = MATERIALS.registerSimpleBlock(
      "cinnabar", Properties.of().mapColor(MapColor.COLOR_RED).strength(1.5F, 6.0F)
   );

   public static void register(IEventBus var0) {
      ITEMS.registerSimpleBlockItem(SULFUR);
      ITEMS.registerSimpleBlockItem(POTENT_SULFUR);
      ITEMS.registerSimpleBlockItem(CINNABAR);
      ITEMS.register(var0);
      MATERIALS.register(var0);
   }

   private TerminusTerrain() {
   }

   public static boolean isTerminus(SeamLayout var0) {
      return var0 != null && ID.equals(var0.gridId());
   }

   public static TerminusTerrain.Zone zoneAt(int var0, double var1, double var3, double var5, long var7) {
      return zone(heat(var0, var1, noise(var7, var1, var3, var5, 73.0), noise(var7 + 1L, var1, var3, var5, 22.0)), noise(var7 + 2L, var1, var3, var5, 43.0));
   }

   private static double heat(int var0, double var1, double var3, double var5) {
      return Math.clamp(0.5 - 0.5 * var1 / var0 + 0.13 * var3 + 0.037 * var5, 0.0, 1.0);
   }

   private static TerminusTerrain.Zone zone(double var0, double var2) {
      if (var0 < 0.18) {
         return TerminusTerrain.Zone.ICE;
      } else if (var0 < 0.34) {
         return TerminusTerrain.Zone.TUNDRA;
      } else if (var0 < 0.57) {
         return var2 > -0.04 ? TerminusTerrain.Zone.FOREST : TerminusTerrain.Zone.PLAINS;
      } else if (var0 < 0.69) {
         return TerminusTerrain.Zone.SAVANNA;
      } else {
         return var0 < 0.85 ? TerminusTerrain.Zone.SULFUR : TerminusTerrain.Zone.WASTES;
      }
   }

   public static TerminusTerrain.Surface sample(int var0, double var1, double var3, double var5, long var7) {
      double var9 = noise(var7, var1, var3, var5, 73.0);
      double var11 = noise(var7 + 1L, var1, var3, var5, 22.0);
      double var13 = heat(var0, var1, var9, var11);
      double var15 = noise(var7 + 2L, var1, var3, var5, 43.0);
      double var17 = noise(var7 + 3L, var1, var3, var5, 55.0);
      double var19 = noise(var7 + 4L, var1, var3, var5, 21.0);
      double var21 = noise(var7 + 5L, var1, var3, var5, 8.0);
      double var23 = Math.abs(noise(var7 + 6L, var1, var3, var5, 48.0) + 0.15 * var11);
      double var25 = 1.0 - smooth((var13 - 0.08) / 0.27);
      double var27 = smooth((var13 - 0.52) / 0.25);
      double var29 = smooth((var13 - 0.63) / 0.12) * (1.0 - smooth((var13 - 0.8) / 0.15));
      double var31 = smooth((var13 - 0.8) / 0.15);
      double var33 = (1.0 - smooth(var23 / 0.44)) * var29;
      double var35 = (1.0 - smooth(var23 / 0.18)) * (1.0 - var27);
      int var37 = (int)Math.round(
         7.0
            + 10.0 * var17
            + (4.0 + 5.0 * var27) * var19
            + 2.5 * var21
            + var25 * (6.0 + 20.0 * (1.0 - Math.abs(var19)))
            - (10.0 + 11.0 * var25) * var35
            - 33.0 * var33
            + var31 * (4.0 + 17.0 * var17 + 9.0 * var19)
      );
      TerminusTerrain.Zone var38 = zone(var13, var15);
      double var39 = var13 + var11 * 0.039 + var21 * 0.025;
      int var41 = var13 < 0.59 && var37 < 0 ? 0 : (var13 > 0.86 && var37 < -5 ? -5 : Integer.MIN_VALUE);
      return new TerminusTerrain.Surface(var38, var37, var41, var39, var15, var21, var33, var23);
   }

   private static int blend(int var0, int var1, double var2) {
      int var4 = 0;

      for (byte var5 = 0; var5 < 24; var5 += 8) {
         var4 |= (int)Math.round(Mth.lerp(var2, var0 >> var5 & 0xFF, var1 >> var5 & 0xFF)) << var5;
      }

      return var4;
   }

   private static double noise(long var0, double var2, double var4, double var6, double var8) {
      return PlanetTerrain.Relief.sample(var0, var2 / var8, var4 / var8, var6 / var8);
   }

   private static double smooth(double var0) {
      double var2 = Math.clamp(var0, 0.0, 1.0);
      return var2 * var2 * (3.0 - 2.0 * var2);
   }

   public static void fill(ChunkAccess var0, SeamLayout var1, long var2) {
      int var4 = var0.getPos().getMinBlockX();
      int var5 = var0.getPos().getMinBlockZ();
      int var6 = var1.faceIndexAt(var4 + 8);
      int var7 = var1.centerY;
      int var8 = var1.radius;
      int var9 = var1.edgeRounding();
      int[] var10 = new int[3];
      double[] var11 = new double[3];

      for (int var12 = var4; var12 < var4 + 16; var12++) {
         for (int var13 = var5; var13 < var5 + 16; var13++) {
            if (var1.inRegion(var12, var13) && Math.abs(var12 - var1.offsetX(var6)) <= var8 + 38 && Math.abs(var13) <= var8 + 38) {
               boolean var14 = !var1.inRoundedEdgeBand(var12, var13);
               TerminusTerrain.Surface var15 = null;
               if (var14) {
                  var1.toCube(var6, var12, var1.surfaceY, var13, var10);
                  var15 = sample(var8, var10[0], var10[1] - var7, var10[2], var2);
               }

               int var16 = var1.wedgeFloor(var6, var12 - var1.offsetX(var6), var13);

               for (int var17 = Math.max(var16, var0.getMinBuildHeight()); var17 <= Math.min(var1.surfaceY + 38, var0.getMaxBuildHeight() - 1); var17++) {
                  var1.toCube(var6, var12, var17, var13, var10);
                  int var18 = var10[0];
                  int var19 = var10[1] - var7;
                  int var20 = var10[2];
                  double var21 = CubePlanetMath.roundedCubeDistance(var18, var19, var20, var8, var9);
                  if (!(var21 > 38.0)) {
                     BlockState var23;
                     if (var21 < -70.0) {
                        var23 = net.minecraft.world.level.block.Blocks.DEEPSLATE.defaultBlockState();
                     } else {
                        if (!var14) {
                           CubePlanetMath.roundedCubeSurfacePoint(var18, var19, var20, var8, var9, var11);
                           var15 = sample(var8, var11[0], var11[1], var11[2], var2);
                        }

                        double var24 = var15.gorge > 0.13 && var21 > var15.height - 35 ? noise(var2 + 925L, var18, var19, var20, 13.0) : 0.0;
                        var23 = var15.block(var21, var24);
                     }

                     if (!var23.isAir()) {
                        var0.getSection(var0.getSectionIndex(var17)).setBlockState(var12 & 15, var17 & 15, var13 & 15, var23, false);
                     }
                  }
               }
            }
         }
      }

      Heightmap.primeHeightmaps(var0, EnumSet.of(Types.WORLD_SURFACE_WG, Types.OCEAN_FLOOR_WG));
   }

   public record Surface(TerminusTerrain.Zone zone, int height, int liquid, double heat, double moisture, double rock, double gorge, double divide) {
      public int mapHeight() {
         return Math.max(this.height, this.liquid);
      }

      public int color() {
         if (this.liquid == -5) {
            return 14643247;
         } else if (this.liquid == 0) {
            return this.heat < 0.3 ? 8960207 : 3631993;
         } else {
            int var1 = this.zone == TerminusTerrain.Zone.FOREST ? TerminusTerrain.Zone.FOREST.color : TerminusTerrain.Zone.PLAINS.color;
            if (this.heat < 0.26) {
               return TerminusTerrain.blend(
                  TerminusTerrain.Zone.ICE.color, TerminusTerrain.Zone.TUNDRA.color, TerminusTerrain.smooth((this.heat - 0.11) / 0.15)
               );
            } else if (this.heat < 0.46) {
               return TerminusTerrain.blend(TerminusTerrain.Zone.TUNDRA.color, var1, TerminusTerrain.smooth((this.heat - 0.28) / 0.18));
            } else if (this.heat < 0.64) {
               return TerminusTerrain.blend(var1, TerminusTerrain.Zone.SAVANNA.color, TerminusTerrain.smooth((this.heat - 0.49) / 0.16));
            } else {
               return this.heat < 0.78
                  ? TerminusTerrain.blend(
                     TerminusTerrain.Zone.SAVANNA.color, TerminusTerrain.Zone.SULFUR.color, TerminusTerrain.smooth((this.heat - 0.63) / 0.15)
                  )
                  : TerminusTerrain.blend(
                     TerminusTerrain.Zone.SULFUR.color, TerminusTerrain.Zone.WASTES.color, TerminusTerrain.smooth((this.heat - 0.78) / 0.16)
                  );
            }
         }
      }

      BlockState block(double var1, double var3) {
         double var5 = this.height - var1;
         if (var5 < 0.0) {
            if (var1 > this.liquid) {
               return net.minecraft.world.level.block.Blocks.AIR.defaultBlockState();
            } else {
               return this.liquid == -5
                  ? net.minecraft.world.level.block.Blocks.LAVA.defaultBlockState()
                  : (this.heat < 0.31 && this.liquid - var1 < 1.0 ? net.minecraft.world.level.block.Blocks.ICE : net.minecraft.world.level.block.Blocks.WATER)
                     .defaultBlockState();
            }
         } else {
            if (this.heat > 0.64 && this.heat < 0.92 && this.gorge > 0.13 && var5 < 35.0) {
               double var7 = 4.0 + 13.0 * this.divide;
               double var9 = 1.0 - Math.abs(var5 - var7 - 4.0 * var3) / 9.0;
               if (var9 + var3 * 0.6 > 0.57 && (var5 > 3.0 || this.divide < 0.11)) {
                  return net.minecraft.world.level.block.Blocks.AIR.defaultBlockState();
               }

               if (var3 > 0.45 && var5 > 4.0 && var5 < 22.0) {
                  return ((Block)TerminusTerrain.POTENT_SULFUR.get()).defaultBlockState();
               }
            }

            if (this.heat < 0.2 && var5 < 16.0) {
               return var5 < 1.0 && this.rock > 0.1
                  ? net.minecraft.world.level.block.Blocks.SNOW_BLOCK.defaultBlockState()
                  : (this.rock < -0.27 ? net.minecraft.world.level.block.Blocks.BLUE_ICE : net.minecraft.world.level.block.Blocks.PACKED_ICE)
                     .defaultBlockState();
            }

            if (this.heat > 0.83) {
               if (var5 < 6.0 && this.rock > 0.22) {
                  return net.minecraft.world.level.block.Blocks.BLACKSTONE.defaultBlockState();
               } else {
                  return var5 < 4.0 && this.rock < -0.18
                     ? net.minecraft.world.level.block.Blocks.BASALT.defaultBlockState()
                     : (var5 < 29.0 ? net.minecraft.world.level.block.Blocks.NETHERRACK : net.minecraft.world.level.block.Blocks.DEEPSLATE).defaultBlockState();
               }
            } else if (!(this.heat > 0.66) || !(var5 < 4.0) && (!(this.gorge > 0.18) || !(var5 < 34.0))) {
               if (var5 < 1.0) {
                  if (this.liquid != Integer.MIN_VALUE) {
                     return net.minecraft.world.level.block.Blocks.GRAVEL.defaultBlockState();
                  } else if (this.heat < 0.31 && this.rock > -0.23) {
                     return net.minecraft.world.level.block.Blocks.SNOW_BLOCK.defaultBlockState();
                  } else {
                     return this.heat > 0.6 && this.moisture < -0.15
                        ? net.minecraft.world.level.block.Blocks.COARSE_DIRT.defaultBlockState()
                        : net.minecraft.world.level.block.Blocks.GRASS_BLOCK.defaultBlockState();
                  }
               } else {
                  return var5 < 5.0
                     ? net.minecraft.world.level.block.Blocks.DIRT.defaultBlockState()
                     : (var5 < 42.0 ? net.minecraft.world.level.block.Blocks.STONE : net.minecraft.world.level.block.Blocks.DEEPSLATE).defaultBlockState();
               }
            } else if (this.rock < -0.28) {
               return net.minecraft.world.level.block.Blocks.CALCITE.defaultBlockState();
            } else {
               return this.rock > 0.48 && var5 > 2.0
                  ? ((Block)TerminusTerrain.CINNABAR.get()).defaultBlockState()
                  : ((Block)TerminusTerrain.SULFUR.get()).defaultBlockState();
            }
         }
      }
   }

   public enum Zone {
      ICE(Biomes.FROZEN_PEAKS, 11523816),
      TUNDRA(Biomes.SNOWY_PLAINS, 13358792),
      PLAINS(Biomes.PLAINS, 7443539),
      FOREST(Biomes.FOREST, 5471561),
      SAVANNA(Biomes.SAVANNA, 11508566),
      SULFUR(ResourceKey.create(Registries.BIOME, ResourceLocation.fromNamespaceAndPath("cubism", "sulfur_caves")), 12426569),
      WASTES(Biomes.NETHER_WASTES, 7813942);

      public final ResourceKey<Biome> biome;
      final int color;

      Zone(ResourceKey<Biome> var3, int var4) {
         this.biome = var3;
         this.color = var4;
      }
   }
}
