package dev.cubism.end;

import dev.cubism.cube.SeamLayout;
import net.minecraft.advancements.CriteriaTriggers;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderLookup.Provider;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtOps;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.boss.enderdragon.EnderDragon;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.dimension.end.EndDragonFight;
import net.minecraft.world.level.dimension.end.EndDragonFight.Data;
import net.minecraft.world.level.levelgen.Heightmap.Types;
import net.minecraft.world.level.portal.DimensionTransition;
import net.minecraft.world.level.saveddata.SavedData;
import net.minecraft.world.level.saveddata.SavedData.Factory;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.server.ServerStartedEvent;
import net.neoforged.neoforge.event.tick.LevelTickEvent;
import org.jspecify.annotations.Nullable;

public final class EndPlanet {
   public static final ResourceLocation ID = ResourceLocation.fromNamespaceAndPath("cubism", "end");
   private static final String VISITED = "cubism.end_planet_visited";
   private static final String FIGHT_FILE = "cubism_end_planet_fight";
   private static final Factory<EndPlanet.FightState> FIGHT = new Factory<>(
      () -> new EndPlanet.FightState(), (var0, var1) -> new EndPlanet.FightState((Data)Data.CODEC.parse(NbtOps.INSTANCE, var0).getOrThrow()), null
   );

   public static boolean isFightEntity(SeamLayout var0, Entity var1) {
      return var0.gridId().equals(ID) && (OrbitalPillars.isOrbital(var1) || var1 instanceof EnderDragon var2 && var2.getFightOrigin().equals(origin(var0)));
   }

   private EndPlanet() {
   }

   public static void register() {
      NeoForge.EVENT_BUS.addListener((ServerStartedEvent var0) -> {
         MinecraftServer var1 = var0.getServer();
         ServerLevel var2 = var1.overworld();
         SeamLayout var3 = grid(var2);
         if (var3 != null) {
            EndPlanet.FightState var4 = (EndPlanet.FightState)var2.getDataStorage().computeIfAbsent(FIGHT, "cubism_end_planet_fight");
            var2.setDragonFight(new EndDragonFight(var2, var2.getSeed(), var4.data, origin(var3)));
         }
      });
      NeoForge.EVENT_BUS
         .addListener(
            (LevelTickEvent.Post var0) -> {
               Level var2;
               if ((var2 = var0.getLevel()) instanceof ServerLevel) {
                  ServerLevel var1 = (ServerLevel)var2;
                  if (var1.dimension() == Level.OVERWORLD && var1.getDragonFight() != null) {
                     SeamLayout var3 = grid(var1);
                     if (var3 != null) {
                        BlockPos var4 = origin(var3);
                        if (var1.getGameTime() % 20L == 0L) {
                           for (ServerPlayer var5 : var1.players()) {
                              if ((var3.inRegion(var5.getBlockX(), var5.getBlockZ()) || var3.inSpace(var5.getBlockX(), var5.getBlockZ()))
                                 && var5.addTag("cubism.end_planet_visited")) {
                                 CriteriaTriggers.CHANGED_DIMENSION.trigger(var5, Level.OVERWORLD, Level.END);
                              }
                           }
                        }

                        OrbitalPillars.move(var1, var3, var4);
                     }
                  }
               }
            }
         );
   }

   public static @Nullable SeamLayout grid(ServerLevel var0) {
      if (var0.dimension() != Level.OVERWORLD) {
         return null;
      }

      SeamLayout var1 = SeamLayout.of(var0);
      return var1 == null ? null : var1.grids().stream().filter(var0x -> var0x.gridId().equals(ID)).findFirst().orElse(null);
   }

   public static BlockPos origin(SeamLayout var0) {
      return new BlockPos(var0.offsetX(0), 0, var0.offsetZ(0));
   }

   public static @Nullable BlockPos fightOrigin(ServerLevel var0) {
      SeamLayout var1 = var0.getDragonFight() == null ? null : grid(var0);
      return var1 == null ? null : origin(var1);
   }

   public static boolean isArena(SeamLayout var0, BlockPos var1) {
      return var0.inRegion(var1.getX(), var1.getZ())
         && var0.faceIndexAt(var1.getX()) == 0
         && Math.abs(var1.getX() - var0.offsetX(0)) < 128
         && Math.abs(var1.getZ() - var0.offsetZ(0)) < 128;
   }

   public static DimensionTransition arrive(ServerLevel var0, SeamLayout var1) {
      BlockPos var2 = origin(var1).offset(0, var1.surfaceY, 22);
      var0.getChunkAt(var2);
      BlockPos var3 = var0.getHeightmapPos(Types.MOTION_BLOCKING, var2);
      return new DimensionTransition(
         var0,
         Vec3.atBottomCenterOf(var3),
         Vec3.ZERO,
         Direction.NORTH.toYRot(),
         0.0F,
         DimensionTransition.PLAY_PORTAL_SOUND.then(DimensionTransition.PLACE_PORTAL_TICKET)
      );
   }

   public static DimensionTransition leave(ServerLevel var0, Entity var1) {
      if (var1 instanceof ServerPlayer var2) {
         return var2.findRespawnPositionAndUseSpawnBlock(false, DimensionTransition.PLAY_PORTAL_SOUND);
      } else {
         BlockPos var3 = var1.adjustSpawnLocation(var0, var0.getSharedSpawnPos());
         return new DimensionTransition(var0, Vec3.atBottomCenterOf(var3), Vec3.ZERO, var0.getSharedSpawnAngle(), 0.0F, DimensionTransition.PLACE_PORTAL_TICKET);
      }
   }

   public static void saveFight(ServerLevel var0, Data var1) {
      EndPlanet.FightState var2 = (EndPlanet.FightState)var0.getDataStorage().computeIfAbsent(FIGHT, "cubism_end_planet_fight");
      var2.data = var1;
      var2.setDirty();
   }

   private static final class FightState extends SavedData {
      private Data data;

      private FightState() {
         this(Data.DEFAULT);
      }

      private FightState(Data var1) {
         this.data = var1;
      }

      public CompoundTag save(CompoundTag var1, Provider var2) {
         return (CompoundTag)Data.CODEC.encodeStart(NbtOps.INSTANCE, this.data).getOrThrow();
      }
   }
}
