package dev.cubism.network;

import dev.cubism.client.CubismClient;
import dev.cubism.cube.CelestialWorlds;
import dev.cubism.cube.HollowTerrain;
import dev.cubism.cube.MoonOrbit;
import dev.cubism.cube.SeamLayout;
import dev.cubism.gravity.HollowGravity;
import dev.cubism.seam.ItemAim;
import dev.cubism.worldgen.CubeSettings;
import dev.cubism.worldgen.PlanetMap;
import dev.cubism.worldgen.PlanetSurvey;
import io.netty.buffer.ByteBuf;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Objects;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload.Type;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.network.ServerGamePacketListenerImpl;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.piston.PistonMovingBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;
import net.neoforged.neoforge.event.server.ServerStoppedEvent;
import net.neoforged.neoforge.event.tick.LevelTickEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.network.PacketDistributor;
import net.neoforged.neoforge.network.registration.NetworkRegistry;
import net.neoforged.neoforge.network.registration.PayloadRegistrar;
import org.slf4j.LoggerFactory;

public final class CubeNetworking {
   private static final StreamCodec<ByteBuf, Vec3> POSITION_CODEC = StreamCodec.composite(
      ByteBufCodecs.DOUBLE, Vec3::x, ByteBufCodecs.DOUBLE, Vec3::y, ByteBufCodecs.DOUBLE, Vec3::z, Vec3::new
   );
   private static final List<CubeNetworking.PendingMovingBlock> PENDING_MOVING_BLOCKS = new ArrayList<>();

   private CubeNetworking() {
   }

   public static void broadcastMoonClock(MinecraftServer var0, MoonOrbit.Clock var1) {
      CubeNetworking.MoonClockPayload var2 = new CubeNetworking.MoonClockPayload(var1);

      for (ServerPlayer var3 : var0.getPlayerList().getPlayers()) {
         if (canSend(var3, CubeNetworking.MoonClockPayload.TYPE)) {
            PacketDistributor.sendToPlayer(var3, var2, new CustomPacketPayload[0]);
         }
      }
   }

   private static void sendHollowMass(ServerPlayer var0, ResourceLocation var1, byte[] var2) {
      if (canSend(var0, CubeNetworking.HollowMassPayload.TYPE)) {
         int var3 = 0;

         do {
            int var4 = Math.min(var2.length, var3 + 60000);
            PacketDistributor.sendToPlayer(
               var0,
               new CubeNetworking.HollowMassPayload(var1, Arrays.copyOfRange(var2, var3, var4), var3 == 0, var4 == var2.length),
               new CustomPacketPayload[0]
            );
            var3 = var4;
         } while (var3 < var2.length);
      }
   }

   private static void flushHollowMass(ServerLevel var0) {
      SeamLayout var1 = var0.dimension() == Level.OVERWORLD ? SeamLayout.of(var0) : null;
      if (var1 != null) {
         for (SeamLayout var2 : var1.grids()) {
            if (HollowTerrain.hasMass(var2)) {
               HollowGravity var4 = HollowGravity.get(var0, var2.gridId());
               if (var4.takeDirty()) {
                  byte[] var5 = var4.snapshot();

                  for (ServerPlayer var6 : var0.getServer().getPlayerList().getPlayers()) {
                     sendHollowMass(var6, var2.gridId(), var5);
                  }
               }
            }
         }
      }
   }

   public static void sendMovingBlock(ServerLevel var0, PistonMovingBlockEntity var1) {
      PENDING_MOVING_BLOCKS.add(
         new CubeNetworking.PendingMovingBlock(
            var0,
            new CubeNetworking.MovingBlockPayload(
               var1.getBlockPos(), var1.getBlockState(), var1.getMovedState(), var1.getDirection(), var1.isExtending(), var1.isSourcePiston()
            )
         )
      );
   }

   public static boolean canSend(ServerPlayer var0, Type<?> var1) {
      return NetworkRegistry.hasChannel(var0.connection, var1.id());
   }

   public static void register(IEventBus var0) {
      var0.addListener(
         (RegisterPayloadHandlersEvent var0x) -> {
            PayloadRegistrar var1 = var0x.registrar("1");
            var1.playToServer(
               CubeNetworking.ItemEyePayload.TYPE,
               CubeNetworking.ItemEyePayload.CODEC,
               (var0xx, var1x) -> ItemAim.receive(var1x.player(), var0xx.sequence(), var0xx.offset())
            );
            var1.playToClient(CubeNetworking.SeamPayload.TYPE, CubeNetworking.SeamPayload.CODEC, (var0xx, var1x) -> CubismClient.handle(var0xx, var1x));
            var1.playToClient(
               CubeNetworking.BodyTransferPayload.TYPE, CubeNetworking.BodyTransferPayload.CODEC, (var0xx, var1x) -> CubismClient.handle(var0xx, var1x)
            );
            var1.playToClient(
               CubeNetworking.MoonClockPayload.TYPE, CubeNetworking.MoonClockPayload.CODEC, (var0xx, var1x) -> CubismClient.handle(var0xx, var1x)
            );
            var1.playToClient(
               CubeNetworking.MovingBlockPayload.TYPE, CubeNetworking.MovingBlockPayload.CODEC, (var0xx, var1x) -> CubismClient.handle(var0xx, var1x)
            );
            var1.playToClient(CubeNetworking.PlanetPayload.TYPE, CubeNetworking.PlanetPayload.CODEC, (var0xx, var1x) -> CubismClient.handle(var0xx, var1x));
            var1.playToClient(
               CubeNetworking.PlanetPatchPayload.TYPE, CubeNetworking.PlanetPatchPayload.CODEC, (var0xx, var1x) -> CubismClient.handle(var0xx, var1x)
            );
            var1.playToClient(
               CubeNetworking.HollowMassPayload.TYPE, CubeNetworking.HollowMassPayload.CODEC, (var0xx, var1x) -> CubismClient.handle(var0xx, var1x)
            );
         }
      );
      // The orbital map cache is scoped to one server lifecycle.
      NeoForge.EVENT_BUS.addListener((ServerStoppedEvent var0x) -> PlanetMap.clear());
      NeoForge.EVENT_BUS.addListener((LevelTickEvent.Post var0x) -> {
         Level var2;
         if ((var2 = var0x.getLevel()) instanceof ServerLevel) {
            ServerLevel var1 = (ServerLevel)var2;
            flushHollowMass(var1);
            PlanetSurvey.flush(var1);
            if (!PENDING_MOVING_BLOCKS.isEmpty()) {
               PENDING_MOVING_BLOCKS.removeIf(var1x -> {
                  if (var1x.level() != var1) {
                     return false;
                  }

                  PacketDistributor.sendToPlayersTrackingChunk(var1, new ChunkPos(var1x.payload().pos()), var1x.payload(), new CustomPacketPayload[0]);
                  return true;
               });
            }
         }
      });
      NeoForge.EVENT_BUS
         .addListener(
            (PlayerEvent.PlayerLoggedInEvent var0x) -> {
               Player var2;
               if ((var2 = var0x.getEntity()) instanceof ServerPlayer) {
                  ServerPlayer var1 = (ServerPlayer)var2;
                  ServerGamePacketListenerImpl var3 = var1.connection;
                  MinecraftServer var4 = var1.serverLevel().getServer();
                  SeamLayout var5 = SeamLayout.of(var4.overworld());
                  if (var5 != null) {
                     boolean var6 = CelestialWorlds.EXTENSION != null;
                     boolean var7 = var5.grids().stream().anyMatch(HollowTerrain::hasMass);
                     if (var6
                        && (
                           !canSend(var3.player, CubeNetworking.SeamPayload.TYPE)
                              || !canSend(var3.player, CubeNetworking.MoonClockPayload.TYPE)
                              || !canSend(var3.player, CubeNetworking.BodyTransferPayload.TYPE)
                              || var7 && !canSend(var3.player, CubeNetworking.HollowMassPayload.TYPE)
                        )) {
                        var3.disconnect(Component.literal("Install the same version of Celestial Cubism as the server."));
                        return;
                     }

                     CubeSettings var8 = CubeSettings.of(var4.overworld().getChunkSource().getGenerator());
                     ServerLevel var9 = var4.getLevel(Level.NETHER);
                     List var10 = var5.grids()
                        .stream()
                        .map(SeamLayout::celestialDefinition)
                        .filter(Objects::nonNull)
                        .filter(var0xx -> var0xx.custom() != null)
                        .toList();
                     PacketDistributor.sendToPlayer(
                        var1,
                        new CubeNetworking.SeamPayload(
                           var8.diameterChunks(),
                           var8.edgeRounding(),
                           var8.layerDepths()[0],
                           var8.layerDepths()[1],
                           var9 != null && SeamLayout.of(var9) != null,
                           var6,
                           var10
                        ),
                        new CustomPacketPayload[0]
                     );
                     if (var6) {
                        PacketDistributor.sendToPlayer(var3.player, new CubeNetworking.MoonClockPayload(var5.moonClock()), new CustomPacketPayload[0]);
                     }

                     sendPlanetMap(var4.overworld(), var5, var3);

                     for (SeamLayout var11 : var5.grids()) {
                        if (HollowTerrain.hasMass(var11)) {
                           sendHollowMass(var3.player, var11.gridId(), HollowGravity.get(var4.overworld(), var11.gridId()).snapshot());
                        }

                        sendPlanetMap(var4.overworld(), var11, var3);
                     }
                  }
               }
            }
         );
   }

   private static void sendPlanetMap(ServerLevel var0, SeamLayout var1, ServerGamePacketListenerImpl var2) {
      PlanetMap.of(var0, var1)
         .thenAccept(
            var3 -> var0.getServer()
               .execute(
                  () -> {
                     ServerPlayer var4 = var2.player;
                     if (var4.connection == var2 && canSend(var4, CubeNetworking.PlanetPayload.TYPE)) {
                        PacketDistributor.sendToPlayer(
                           var4, new CubeNetworking.PlanetPayload(var1.gridId(), PlanetSurvey.snapshot(var0, var1.gridId(), var3)), new CustomPacketPayload[0]
                        );
                     }
                  }
               )
         )
         .exceptionally(var1x -> {
            LoggerFactory.getLogger("cubism").error("Could not generate planet map for " + var0.dimension().location(), var1x);
            return null;
         });
   }

   public record BodyTransferPayload(long tick, Vec3 destination) implements CustomPacketPayload {
      public static final Type<CubeNetworking.BodyTransferPayload> TYPE = new Type(ResourceLocation.fromNamespaceAndPath("cubism", "body_transfer"));
      public static final StreamCodec<ByteBuf, CubeNetworking.BodyTransferPayload> CODEC = StreamCodec.composite(
         ByteBufCodecs.VAR_LONG,
         CubeNetworking.BodyTransferPayload::tick,
         CubeNetworking.POSITION_CODEC,
         CubeNetworking.BodyTransferPayload::destination,
         CubeNetworking.BodyTransferPayload::new
      );

      public Type<CubeNetworking.BodyTransferPayload> type() {
         return TYPE;
      }
   }

   public record HollowMassPayload(ResourceLocation grid, byte[] data, boolean first, boolean last) implements CustomPacketPayload {
      private static final int PART_SIZE = 60000;
      public static final Type<CubeNetworking.HollowMassPayload> TYPE = new Type(ResourceLocation.fromNamespaceAndPath("cubism", "gravity_mass"));
      public static final StreamCodec<RegistryFriendlyByteBuf, CubeNetworking.HollowMassPayload> CODEC = StreamCodec.composite(
         ResourceLocation.STREAM_CODEC,
         CubeNetworking.HollowMassPayload::grid,
         ByteBufCodecs.byteArray(60000),
         CubeNetworking.HollowMassPayload::data,
         ByteBufCodecs.BOOL,
         CubeNetworking.HollowMassPayload::first,
         ByteBufCodecs.BOOL,
         CubeNetworking.HollowMassPayload::last,
         CubeNetworking.HollowMassPayload::new
      );

      public Type<CubeNetworking.HollowMassPayload> type() {
         return TYPE;
      }
   }

   public record ItemEyePayload(int sequence, Vec3 offset) implements CustomPacketPayload {
      public static final Type<CubeNetworking.ItemEyePayload> TYPE = new Type(ResourceLocation.fromNamespaceAndPath("cubism", "item_eye"));
      public static final StreamCodec<RegistryFriendlyByteBuf, CubeNetworking.ItemEyePayload> CODEC = StreamCodec.composite(
         ByteBufCodecs.VAR_INT,
         CubeNetworking.ItemEyePayload::sequence,
         CubeNetworking.POSITION_CODEC,
         CubeNetworking.ItemEyePayload::offset,
         CubeNetworking.ItemEyePayload::new
      );

      public Type<CubeNetworking.ItemEyePayload> type() {
         return TYPE;
      }
   }

   public record MoonClockPayload(MoonOrbit.Clock clock) implements CustomPacketPayload {
      public static final Type<CubeNetworking.MoonClockPayload> TYPE = new Type(ResourceLocation.fromNamespaceAndPath("cubism", "moon_clock"));
      public static final StreamCodec<RegistryFriendlyByteBuf, CubeNetworking.MoonClockPayload> CODEC = StreamCodec.composite(
            ByteBufCodecs.VAR_LONG,
            MoonOrbit.Clock::anchorTick,
            ByteBufCodecs.DOUBLE,
            MoonOrbit.Clock::phaseTicks,
            ByteBufCodecs.DOUBLE,
            MoonOrbit.Clock::speed,
            MoonOrbit.Clock::new
         )
         .map(CubeNetworking.MoonClockPayload::new, CubeNetworking.MoonClockPayload::clock)
         .cast();

      public Type<CubeNetworking.MoonClockPayload> type() {
         return TYPE;
      }
   }

   public record MovingBlockPayload(BlockPos pos, BlockState pistonState, BlockState movedState, Direction direction, boolean extending, boolean source)
      implements CustomPacketPayload {
      public static final Type<CubeNetworking.MovingBlockPayload> TYPE = new Type(ResourceLocation.fromNamespaceAndPath("cubism", "moving_block"));
      private static final StreamCodec<ByteBuf, BlockState> STATE = ByteBufCodecs.idMapper(Block.BLOCK_STATE_REGISTRY);
      public static final StreamCodec<RegistryFriendlyByteBuf, CubeNetworking.MovingBlockPayload> CODEC = StreamCodec.composite(
         BlockPos.STREAM_CODEC,
         CubeNetworking.MovingBlockPayload::pos,
         STATE,
         CubeNetworking.MovingBlockPayload::pistonState,
         STATE,
         CubeNetworking.MovingBlockPayload::movedState,
         Direction.STREAM_CODEC,
         CubeNetworking.MovingBlockPayload::direction,
         ByteBufCodecs.BOOL,
         CubeNetworking.MovingBlockPayload::extending,
         ByteBufCodecs.BOOL,
         CubeNetworking.MovingBlockPayload::source,
         CubeNetworking.MovingBlockPayload::new
      );

      public Type<CubeNetworking.MovingBlockPayload> type() {
         return TYPE;
      }
   }

   private record PendingMovingBlock(ServerLevel level, CubeNetworking.MovingBlockPayload payload) {
   }

   public record PlanetPatchPayload(ResourceLocation grid, byte[] samples) implements CustomPacketPayload {
      public static final Type<CubeNetworking.PlanetPatchPayload> TYPE = new Type(ResourceLocation.fromNamespaceAndPath("cubism", "planet_patch"));
      public static final StreamCodec<RegistryFriendlyByteBuf, CubeNetworking.PlanetPatchPayload> CODEC = StreamCodec.composite(
         ResourceLocation.STREAM_CODEC,
         CubeNetworking.PlanetPatchPayload::grid,
         ByteBufCodecs.byteArray(PlanetMap.NODE_COUNT * 10),
         CubeNetworking.PlanetPatchPayload::samples,
         CubeNetworking.PlanetPatchPayload::new
      );

      public Type<CubeNetworking.PlanetPatchPayload> type() {
         return TYPE;
      }
   }

   public record PlanetPayload(ResourceLocation dimension, byte[] data) implements CustomPacketPayload {
      public static final Type<CubeNetworking.PlanetPayload> TYPE = new Type(ResourceLocation.fromNamespaceAndPath("cubism", "planet"));
      public static final StreamCodec<RegistryFriendlyByteBuf, CubeNetworking.PlanetPayload> CODEC = StreamCodec.composite(
         ResourceLocation.STREAM_CODEC,
         CubeNetworking.PlanetPayload::dimension,
         ByteBufCodecs.BYTE_ARRAY,
         CubeNetworking.PlanetPayload::data,
         CubeNetworking.PlanetPayload::new
      );

      public Type<CubeNetworking.PlanetPayload> type() {
         return TYPE;
      }
   }

   public record SeamPayload(
      int diameterChunks, int edgeRounding, int deepslateDepth, int coreDepth, boolean cubeNether, boolean extended, List<CelestialWorlds.Definition> planets
   ) implements CustomPacketPayload {
      public static final Type<CubeNetworking.SeamPayload> TYPE = new Type(ResourceLocation.fromNamespaceAndPath("cubism", "extended_planet_catalog"));
      private static final StreamCodec<ByteBuf, List<CelestialWorlds.Definition>> PLANETS_CODEC = CelestialWorlds.Definition.STREAM_CODEC
         .apply(ByteBufCodecs.list(33));
      public static final StreamCodec<RegistryFriendlyByteBuf, CubeNetworking.SeamPayload> CODEC = StreamCodec.of(
         (var0, var1) -> {
            var0.writeVarInt(var1.diameterChunks());
            var0.writeVarInt(var1.edgeRounding());
            var0.writeVarInt(var1.deepslateDepth());
            var0.writeVarInt(var1.coreDepth());
            var0.writeBoolean(var1.cubeNether());
            var0.writeBoolean(var1.extended());
            PLANETS_CODEC.encode(var0, var1.planets());
         },
         var0 -> new CubeNetworking.SeamPayload(
            var0.readVarInt(),
            var0.readVarInt(),
            var0.readVarInt(),
            var0.readVarInt(),
            var0.readBoolean(),
            var0.readBoolean(),
            (List<CelestialWorlds.Definition>)PLANETS_CODEC.decode(var0)
         )
      );

      public Type<CubeNetworking.SeamPayload> type() {
         return TYPE;
      }
   }
}
