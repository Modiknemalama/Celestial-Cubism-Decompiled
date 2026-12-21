package dev.cubism;

import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import dev.cubism.core.CoreBlocks;
import dev.cubism.core.CoreCavern;
import dev.cubism.cube.CelestialTravel;
import dev.cubism.cube.CelestialWorlds;
import dev.cubism.debug.StructureAudit;
import dev.cubism.extended.CubismExtended;
import dev.cubism.gravity.GravityLock;
import dev.cubism.loot.ExtraItemSources;
import dev.cubism.network.CubeNetworking;
import dev.cubism.seam.SeamCrossing;
import dev.cubism.seam.SeamLight;
import dev.cubism.seam.SeamTrackingView;
import dev.cubism.worldgen.PlanetSurvey;
import java.util.Comparator;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.TicketType;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.chunk.ChunkAccess;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.level.dimension.DimensionType;
import net.minecraft.world.level.levelgen.NoiseGeneratorSettings;
import net.minecraft.world.level.levelgen.placement.PlacedFeature;
import net.minecraft.world.level.levelgen.presets.WorldPreset;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.common.Mod;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.RegisterCommandsEvent;
import net.neoforged.neoforge.event.level.ChunkEvent;
import net.neoforged.neoforge.event.tick.LevelTickEvent;
import net.neoforged.neoforge.registries.RegisterEvent;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

@Mod("cubism")
public class CubismMod {
   public static final String MOD_ID = "cubism";
   private static final Logger LOGGER = LoggerFactory.getLogger("cubism");
   public static final ResourceKey<WorldPreset> CUBE_PRESET = ResourceKey.create(
      Registries.WORLD_PRESET, ResourceLocation.fromNamespaceAndPath("cubism", "cube")
   );
   public static final ResourceKey<DimensionType> CUBE_OVERWORLD_TYPE = ResourceKey.create(
      Registries.DIMENSION_TYPE, ResourceLocation.fromNamespaceAndPath("cubism", "cube_overworld")
   );
   public static final ResourceKey<NoiseGeneratorSettings> SEAM_SETTINGS = ResourceKey.create(
      Registries.NOISE_SETTINGS, ResourceLocation.fromNamespaceAndPath("cubism", "seam")
   );
   public static final ResourceKey<NoiseGeneratorSettings> NETHER_SEAM_SETTINGS = ResourceKey.create(
      Registries.NOISE_SETTINGS, ResourceLocation.fromNamespaceAndPath("cubism", "seam_nether")
   );
   public static final TicketType<ChunkPos> SEAM_TICKET = TicketType.create("cubism_seam", Comparator.comparingLong(ChunkPos::toLong), 60);
   public static final TicketType<ChunkPos> SEAM_SIMULATION_TICKET = TicketType.create("cubism_seam_simulation", Comparator.comparingLong(ChunkPos::toLong), 60);
   public static final ResourceKey<PlacedFeature> CORE_CAVERN = ResourceKey.create(
      Registries.PLACED_FEATURE, ResourceLocation.fromNamespaceAndPath("cubism", "core_cavern")
   );

   public static ResourceKey<DimensionType> cubeOverworldType(int var0) {
      return var0 == -64
         ? CUBE_OVERWORLD_TYPE
         : ResourceKey.create(Registries.DIMENSION_TYPE, ResourceLocation.fromNamespaceAndPath("cubism", "cube_overworld_" + -var0));
   }

   public static boolean isCubeOverworld(Holder<DimensionType> var0) {
      return var0.unwrapKey()
         .filter(var0x -> var0x.location().getNamespace().equals("cubism") && var0x.location().getPath().startsWith("cube_overworld"))
         .isPresent();
   }

   public CubismMod(IEventBus var1) {
      var1.addListener((RegisterEvent var0) ->
         var0.register(Registries.FEATURE, var0x -> var0x.register(ResourceLocation.fromNamespaceAndPath("cubism", "core_cavern"), new CoreCavern()))
      );
      CoreBlocks.register(var1);
      CubismExtended.register(var1);
      ExtraItemSources.register(var1);
      GravityLock.register(var1);
      CubeNetworking.register(var1);
      if (StructureAudit.ENABLED) {
         NeoForge.EVENT_BUS
            .addListener(
               (RegisterCommandsEvent var0) -> var0.getDispatcher()
                  .register(
                     (LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)Commands.literal("cubeaudit")
                              .requires(var0x -> var0x.hasPermission(2)))
                           .executes(var0x -> StructureAudit.print((CommandSourceStack)var0x.getSource())))
                        .then(Commands.literal("reset").executes(var0x -> {
                           StructureAudit.reset();
                           return 1;
                        }))
                  )
            );
      }

      NeoForge.EVENT_BUS.addListener((ChunkEvent.Load var0) -> {
         LevelAccessor var2;
         if ((var2 = var0.getLevel()) instanceof ServerLevel) {
            ServerLevel var1x = (ServerLevel)var2;
            ChunkAccess var4;
            if ((var4 = var0.getChunk()) instanceof LevelChunk) {
               LevelChunk var3 = (LevelChunk)var4;
               SeamLight.onChunkLoad(var1x, var3);
               PlanetSurvey.chunkLoaded(var1x, var3);
               return;
            }
         }
      });
      NeoForge.EVENT_BUS.addListener((LevelTickEvent.Post var0) -> {
         Level var2;
         if ((var2 = var0.getLevel()) instanceof ServerLevel) {
            ServerLevel var1x = (ServerLevel)var2;
            SeamCrossing.tick(var1x);
            CelestialTravel.tick(var1x);
            if (CelestialWorlds.SUN != null) {
               CelestialWorlds.SUN.heatPlayers(var1x);
            }

            if (var1x.getGameTime() % 20L == 0L) {
               SeamTrackingView.refreshTickets(var1x);
            }
         }
      });
   }
}
