package dev.cubism.worldgen;

import dev.cubism.cube.HollowTerrain;
import dev.cubism.cube.MarsTerrain;
import dev.cubism.cube.PlanetTerrain;
import dev.cubism.cube.SeamLayout;
import dev.cubism.cube.TerminusTerrain;
import dev.cubism.network.CubeNetworking;
import java.nio.ByteBuffer;
import java.util.BitSet;
import java.util.HashMap;
import java.util.Map;
import net.minecraft.core.BlockPos;
import net.minecraft.core.BlockPos.MutableBlockPos;
import net.minecraft.core.HolderLookup.Provider;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.datafix.DataFixTypes;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.biome.Biome.Precipitation;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.level.levelgen.Heightmap.Types;
import net.minecraft.world.level.material.MapColor;
import net.minecraft.world.level.saveddata.SavedData;
import net.minecraft.world.level.saveddata.SavedData.Factory;
import net.neoforged.neoforge.network.PacketDistributor;

public final class PlanetSurvey extends SavedData {
   private static final Factory<PlanetSurvey> FACTORY = new Factory<>(PlanetSurvey::new, PlanetSurvey::load, DataFixTypes.SAVED_DATA_COMMAND_STORAGE);
   private final Map<ResourceLocation, byte[]> maps = new HashMap<>();
   private final Map<ResourceLocation, BitSet> dirty = new HashMap<>();

   private PlanetSurvey() {
   }

   private static PlanetSurvey load(CompoundTag var0, Provider var1) {
      PlanetSurvey var2 = new PlanetSurvey();
      CompoundTag var3 = var0.getCompound("maps");

      for (String var4 : var3.getAllKeys()) {
         ResourceLocation var6 = ResourceLocation.tryParse(var4);
         byte[] var7 = var3.getByteArray(var4);
         if (var6 != null && var7.length == PlanetMap.MAP_BYTES) {
            var2.maps.put(var6, var7);
         }
      }

      return var2;
   }

   public CompoundTag save(CompoundTag var1, Provider var2) {
      CompoundTag var3 = new CompoundTag();
      this.maps.forEach((var1x, var2x) -> var3.putByteArray(var1x.toString(), var2x));
      var1.put("maps", var3);
      return var1;
   }

   private static PlanetSurvey get(ServerLevel var0) {
      return (PlanetSurvey)var0.getDataStorage().computeIfAbsent(FACTORY, "cubism_planet_survey");
   }

   public static byte[] snapshot(ServerLevel var0, ResourceLocation var1, byte[] var2) {
      byte[] var3 = get(var0).maps.get(var1);
      if (var3 == null) {
         return var2;
      }

      byte[] var4 = (byte[])var2.clone();
      boolean var5 = MoonDust.MOON.equals(var1);

      for (byte var6 = 0; var6 < var3.length; var6 += 6) {
         if ((var3[var6 + 5] & 2) != 0 && (var2[var6 + 5] & 4) == 0) {
            System.arraycopy(var3, var6, var4, var6, 6);
            if (var5 && legacyLunarColor(var3, var6)) {
               System.arraycopy(var2, var6 + 2, var4, var6 + 2, 3);
            }
         }
      }

      return var4;
   }

   private static boolean legacyLunarColor(byte[] var0, int var1) {
      int var2 = (var0[var1 + 2] & 255) << 16 | (var0[var1 + 3] & 255) << 8 | var0[var1 + 4] & 255;
      return var2 == Blocks.END_STONE.defaultMapColor().col || var2 == 11907240 || var2 == 7565679;
   }

   public static void blockChanged(ServerLevel var0, LevelChunk var1, BlockPos var2) {
      SeamLayout var3 = SeamLayout.at(var0, var2);
      if (var0.dimension() == Level.OVERWORLD && var3 != null && var3.inRegion(var2.getX(), var2.getZ())) {
         int var4 = var3.faceIndexAt(var2.getX());
         int var5 = var2.getX() - var3.offsetX(var4);
         int var6 = node(var3.radius, var5);
         int var7 = node(var3.radius, var2.getZ());
         if (var6 >= 0 && var7 >= 0) {
            get(var0).sample(var0, var1, var3, var4, var6, var7, var2.getX(), var2.getZ());
         }
      }
   }

   public static void chunkLoaded(ServerLevel var0, LevelChunk var1) {
      if (var0.dimension() == Level.OVERWORLD) {
         int var2 = var1.getPos().getMinBlockX();
         int var3 = var1.getPos().getMinBlockZ();
         SeamLayout var4 = SeamLayout.at(var0, var2 + 8, var3 + 8);
         if (var4 != null && var4.inRegion(var2 + 8, var3 + 8)) {
            int var5 = var4.faceIndexAt(var2 + 8);
            int var6 = var4.offsetX(var5);
            if (var2 + 15 >= var6 - var4.radius && var2 <= var6 + var4.radius && var3 + 15 >= -var4.radius && var3 <= var4.radius) {
               PlanetSurvey var7 = get(var0);

               for (int var8 = lowerNode(var4.radius, var2 - var6); var8 < 65; var8++) {
                  int var9 = var6 + PlanetMap.sampleCoordinate(var4.radius, var8);
                  if (var9 > var2 + 15) {
                     break;
                  }

                  for (int var10 = lowerNode(var4.radius, var3); var10 < 65; var10++) {
                     int var11 = PlanetMap.sampleCoordinate(var4.radius, var10);
                     if (var11 <= var3 + 15) {
                        var7.sample(var0, var1, var4, var5, var8, var10, var9, var11);
                        continue;
                     }
                  }
               }
            }
         }
      }
   }

   private static int lowerNode(int var0, int var1) {
      return Math.max(0, (int)Math.ceil((var1 - 0.5 + var0) * 64.0 / (2.0 * var0)));
   }

   private static int node(int var0, int var1) {
      int var2 = lowerNode(var0, var1);
      return var2 < 65 && var1 == PlanetMap.sampleCoordinate(var0, var2) ? var2 : -1;
   }

   private void sample(ServerLevel var1, LevelChunk var2, SeamLayout var3, int var4, int var5, int var6, int var7, int var8) {
      int var9 = var2.getHeight(Types.WORLD_SURFACE, var7 & 15, var8 & 15);
      MutableBlockPos var10 = new MutableBlockPos(var7, var9, var8);
      MapColor var11 = MapColor.NONE;

      while (var10.getY() >= var1.getMinBuildHeight()) {
         var11 = var2.getBlockState(var10).getMapColor(var1, var10);
         if (var11 != MapColor.NONE) {
            break;
         }

         var10.setY(var10.getY() - 1);
      }

      int var12 = var9 + 1 - var3.surfaceY;
      Biome var13 = (Biome)var2.getNoiseBiome(var7 >> 2, var10.getY() >> 2, var8 >> 2).value();
      PlanetTerrain var14 = var3.planetTerrain();
      boolean var15 = var14 != null && var14.iceShelf().isPresent();
      if (var11 != MapColor.NONE || !HollowTerrain.hasMass(var3) && (!var15 && !TerminusTerrain.isTerminus(var3) || !var3.inRoundedEdgeBand(var7, var8))) {
         boolean var16 = !var15 && var3.hasAtmosphere() && var13.getPrecipitationAt(var10) == Precipitation.SNOW;
         BlockState var17 = var2.getBlockState(var10);
         boolean var18 = MoonDust.MOON.equals(var3.gridId()) && (MoonDust.isDust(var17) || var17.is(Blocks.END_STONE));
         boolean var19 = MarsTerrain.isMars(var3)
            && BuiltInRegistries.BLOCK.getKey(var17.getBlock()).equals(ResourceLocation.fromNamespaceAndPath("cubism", "martian_sand"));
         int var20 = var19
            ? MarsTerrain.color(var4, var7 - var3.offsetX(var4), var8, var3.radius)
            : (
               var18
                  ? LunarSurface.orbitalColor(LunarSurface.light(var3, var7, var8))
                  : (
                     MoonDust.isDust(var17)
                        ? MoonDust.mapColor(var13, var7, var8)
                        : (
                           var11 == MapColor.NONE
                              ? 2697513
                              : (
                                 var11 == MapColor.WATER
                                    ? (var15 ? 1193041 : PlanetMap.waterTint(var13))
                                    : (
                                       var15 && var17.is(Blocks.BLUE_ICE)
                                          ? 8961756
                                          : (
                                             var15 && var17.is(Blocks.PACKED_ICE)
                                                ? 6659516
                                                : (
                                                   var15 && var11 == MapColor.SNOW
                                                      ? 14281202
                                                      : (
                                                         var11 == MapColor.SNOW
                                                            ? PlanetMap.snowTint()
                                                            : (var11 == MapColor.GRASS ? var13.getGrassColor(var7, var8) & 16777215 : var11.col)
                                                      )
                                                )
                                          )
                                    )
                              )
                        )
                  )
            );
         byte var21 = (byte)(2 | (var16 ? 1 : 0));
         int var22 = (var4 * 65 + var5) * 65 + var6;
         ResourceLocation var23 = var3.gridId();
         byte[] var24 = this.maps.computeIfAbsent(var23, var0 -> new byte[PlanetMap.MAP_BYTES]);
         int var25 = var22 * 6;
         if (var24[var25] != (byte)(var12 >> 8)
            || var24[var25 + 1] != (byte)var12
            || var24[var25 + 2] != (byte)(var20 >> 16)
            || var24[var25 + 3] != (byte)(var20 >> 8)
            || var24[var25 + 4] != (byte)var20
            || var24[var25 + 5] != var21) {
            var24[var25] = (byte)(var12 >> 8);
            var24[var25 + 1] = (byte)var12;
            var24[var25 + 2] = (byte)(var20 >> 16);
            var24[var25 + 3] = (byte)(var20 >> 8);
            var24[var25 + 4] = (byte)var20;
            var24[var25 + 5] = var21;
            this.dirty.computeIfAbsent(var23, var0 -> new BitSet(PlanetMap.NODE_COUNT)).set(var22);
            this.setDirty();
         }
      }
   }

   public static void flush(ServerLevel var0) {
      if (var0.dimension() == Level.OVERWORLD && var0.getGameTime() % 10L == 0L && SeamLayout.of(var0) != null) {
         PlanetSurvey var1 = get(var0);
         var1.dirty.forEach((var2, var3) -> {
            ByteBuffer var4 = ByteBuffer.allocate(var3.cardinality() * 10);
            byte[] var5 = var1.maps.get(var2);

            for (int var6 = var3.nextSetBit(0); var6 >= 0; var6 = var3.nextSetBit(var6 + 1)) {
               var4.putInt(var6).put(var5, var6 * 6, 6);
            }

            CubeNetworking.PlanetPatchPayload var9 = new CubeNetworking.PlanetPatchPayload(var2, var4.array());

            for (ServerPlayer var7 : var0.getServer().getPlayerList().getPlayers()) {
               if (CubeNetworking.canSend(var7, CubeNetworking.PlanetPatchPayload.TYPE)) {
                  PacketDistributor.sendToPlayer(var7, var9, new CustomPacketPayload[0]);
               }
            }
         });
         var1.dirty.clear();
      }
   }
}
