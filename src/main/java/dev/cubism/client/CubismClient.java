package dev.cubism.client;

import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import dev.cubism.client.debug.GravityHud;
import dev.cubism.client.debug.LoadTraceClient;
import dev.cubism.client.render.CelestialShaders;
import dev.cubism.client.render.CubeSky;
import dev.cubism.client.render.EndPillarRenderer;
import dev.cubism.client.render.MoonDustTint;
import dev.cubism.client.render.PlanetView;
import dev.cubism.client.render.SeamTerrainRenderer;
import dev.cubism.cube.CelestialWorlds;
import dev.cubism.cube.CubePlanetMath;
import dev.cubism.cube.PlanetCatalog;
import dev.cubism.cube.SeamLayout;
import dev.cubism.debug.LoadTrace;
import dev.cubism.gravity.HollowGravity;
import dev.cubism.network.CubeNetworking;
import dev.cubism.worldgen.MoonDust;
import java.io.File;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.util.HashMap;
import java.util.Map;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Screenshot;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.ItemLike;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.piston.MovingPistonBlock;
import net.minecraft.world.level.block.piston.PistonMovingBlockEntity;
import net.minecraft.world.phys.Vec3;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.common.Mod;
import net.neoforged.fml.event.lifecycle.FMLClientSetupEvent;
import net.neoforged.fml.loading.FMLEnvironment;
import net.neoforged.neoforge.client.event.RenderLevelStageEvent.Stage;
import net.neoforged.neoforge.client.event.RegisterColorHandlersEvent;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.ClientPlayerNetworkEvent;
import net.neoforged.neoforge.client.event.RegisterClientCommandsEvent;
import net.neoforged.neoforge.client.event.RegisterShadersEvent;
import net.neoforged.neoforge.client.event.RenderLevelStageEvent;
import net.neoforged.neoforge.event.level.LevelEvent;
import net.neoforged.neoforge.event.BuildCreativeModeTabContentsEvent;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.network.handling.IPayloadContext;

@Mod(value = "cubism", dist = Dist.CLIENT)
public class CubismClient {
   private static final ResourceLocation MARTIAN_SAND = ResourceLocation.fromNamespaceAndPath("cubism", "martian_sand");
   private static final MoonDustTint LUNAR_TINT = new MoonDustTint(false);
   private static final MoonDustTint MARS_TINT = new MoonDustTint(true);

   public CubismClient(IEventBus var1) {
      GravityHud.register(var1);
      var1.addListener((RegisterShadersEvent var0) -> {
         try {
            CelestialShaders.register(var0);
         } catch (IOException var2) {
            throw new UncheckedIOException("Failed to load Cubism sky shaders", var2);
         }
      });
      var1.addListener((RegisterColorHandlersEvent.Block var0) -> {
         BuiltInRegistries.BLOCK.getOptional(MoonDust.ID).ifPresent(var1x -> var0.register(LUNAR_TINT, new Block[]{var1x}));
         BuiltInRegistries.BLOCK.getOptional(MARTIAN_SAND).ifPresent(var1x -> var0.register(MARS_TINT, new Block[]{var1x}));
      });
      var1.addListener((RegisterColorHandlersEvent.Item var0) -> {
         BuiltInRegistries.ITEM.getOptional(MoonDust.ID).ifPresent(var1x -> var0.register((var0xx, var1xx) -> LUNAR_TINT.itemColor(), new ItemLike[]{var1x}));
         BuiltInRegistries.ITEM.getOptional(MARTIAN_SAND).ifPresent(var1x -> var0.register((var0xx, var1xx) -> MARS_TINT.itemColor(), new ItemLike[]{var1x}));
      });
      var1.addListener((FMLClientSetupEvent var1x) -> var1x.enqueueWork(this::onInitializeClient));
   }

   // Keep each NeoForge listener bound to its concrete client-side event type.
   private void onInitializeClient() {
      LoadTrace.enabled = LoadTrace.enabled | ClientConfig.traceLoads;
      CubeSky.init();
      NeoForge.EVENT_BUS.addListener((RenderLevelStageEvent var0) -> {
         if (var0.getStage() == Stage.AFTER_CUTOUT_BLOCKS) {
            Vec3 var1 = var0.getCamera().getPosition();
            EndPillarRenderer.prepare(var1);
            EndPillarRenderer.draw(var0.getModelViewMatrix(), var0.getProjectionMatrix(), var1);
         }
      });
      NeoForge.EVENT_BUS.addListener((ClientTickEvent.Post var0) -> GravityHud.tick(Minecraft.getInstance()));
      NeoForge.EVENT_BUS
         .addListener(
            (RegisterClientCommandsEvent var0) -> var0.getDispatcher()
               .register(
                  (LiteralArgumentBuilder)Commands.literal("cubetrace")
                     .then(Commands.argument("seconds", IntegerArgumentType.integer(1, 600)).executes(var0x -> {
                        LoadTrace.enabled = true;
                        LoadTraceClient.begin("/cubetrace");
                        LoadTrace.endAfter(IntegerArgumentType.getInteger(var0x, "seconds") * 1000L);
                        ((CommandSourceStack)var0x.getSource()).sendSuccess(() -> Component.literal("Tracing to logs/cubism-load-*.log"), false);
                        return 1;
                     }))
               )
         );
      if (ClientConfig.debugCommands) {
         NeoForge.EVENT_BUS
            .addListener(
               (RegisterClientCommandsEvent var0) -> var0.getDispatcher()
                  .register(
                     (LiteralArgumentBuilder)((LiteralArgumentBuilder)Commands.literal("cubevoxy")
                           .then(Commands.literal("hide").then(Commands.argument("mode", IntegerArgumentType.integer(0, 2)).executes(var0x -> {
                              ClientConfig.voxyHide = IntegerArgumentType.getInteger(var0x, "mode");
                              return 1;
                           }))))
                        .then(Commands.literal("only").then(Commands.argument("face", IntegerArgumentType.integer(-1, 6)).executes(var0x -> {
                           ClientConfig.voxyOnly = IntegerArgumentType.getInteger(var0x, "face");
                           return 1;
                        })))
                  )
            );
      }

      NeoForge.EVENT_BUS.addListener((ClientPlayerNetworkEvent.LoggingOut var0) -> {
         CubeFlight.clearGravityView();
         HollowGravity.clearClient();
         PlanetView.clear();
         EndPillarRenderer.close();
      });
      NeoForge.EVENT_BUS.addListener((LevelEvent.Load var0) -> {
         LevelAccessor var2;
         if ((var2 = var0.getLevel()) instanceof ClientLevel) {
            ClientLevel var1 = (ClientLevel)var2;
            SeamTerrainRenderer.clear();
            SeamClient.layout = SeamLayout.of(var1);
            if (SeamClient.layout != null) {
               SeamClient.layout.bindSolarLevel(var1);
            }
         }
      });
      if (!FMLEnvironment.production) {
         NeoForge.EVENT_BUS.addListener((ClientTickEvent.Post var0) -> {
            Minecraft var1 = Minecraft.getInstance();
            File var2 = new File(var1.gameDirectory, "screenshot.request");
            if (var2.delete()) {
               Screenshot.grab(var1.gameDirectory, var1.getMainRenderTarget(), var1.gui.getChat()::addMessage);
            }
         });
      }

      NeoForge.EVENT_BUS.addListener((ClientPlayerNetworkEvent.LoggingOut var0) -> {
         LoadTrace.end("disconnected");
         SeamClient.layout = null;
         SeamLayout.setClient(null, null, Map.of());
         SeamTerrainRenderer.clear();
      });
      NeoForge.EVENT_BUS.addListener((ClientPlayerNetworkEvent.LoggingIn var0) -> {
         SeamClient.layout = null;
         SeamLayout.setClient(null, null, Map.of());
         SeamTerrainRenderer.clear();
         PlanetView.clear();
      });
   }

   public static void handle(CubeNetworking.SeamPayload var0, IPayloadContext var1) {
      if (var0.extended() != (CelestialWorlds.EXTENSION != null)) {
         var1.disconnect(
            Component.literal(var0.extended() ? "Install Cubism Extended to join this world." : "This world uses the Cubism base without Cubism Extended.")
         );
      } else {
         CubePlanetMath.setEdgeRounding(var0.edgeRounding());
         SeamLayout var2 = new SeamLayout(var0.diameterChunks(), var0.deepslateDepth(), var0.coreDepth(), PlanetCatalog.validate(var0.planets()));
         HashMap var3 = new HashMap();

         for (CelestialWorlds.Definition var4 : CelestialWorlds.COMPANIONS) {
            if (var2.grids().stream().anyMatch(var1x -> var1x.gridId().equals(var4.id()))) {
               var3.put(var4.dimension(), SeamLayout.companion(var4, var2));
            }
         }

         SeamLayout.setClient(var2, var0.cubeNether() ? SeamLayout.nether(var2) : null, var3);
         ClientLevel var6 = Minecraft.getInstance().level;
         if (var6 != null) {
            var2.bindSolarLevel(var6);
         }

         SeamClient.layout = var6 == null ? null : SeamLayout.at(var6, (SeamClient.viewCenterX << 4) + 8, (SeamClient.viewCenterZ << 4) + 8);
      }
   }

   public static void handle(CubeNetworking.BodyTransferPayload var0, IPayloadContext var1) {
      ((SpaceHandoffReceiver)var1.listener()).cubism$receiveBodyTransfer(var0);
   }

   public static void handle(CubeNetworking.MoonClockPayload var0, IPayloadContext var1) {
      SeamLayout var2 = SeamLayout.clientOverworld();
      if (var2 != null) {
         var2.setMoonClock(var0.clock());
      }
   }

   public static void handle(CubeNetworking.HollowMassPayload var0, IPayloadContext var1) {
      HollowGravity.loadClient(var0.grid(), var0.data(), var0.first(), var0.last());
   }

   public static void handle(CubeNetworking.PlanetPatchPayload var0, IPayloadContext var1) {
      PlanetView.patch(var0.grid(), var0.samples());
   }

   public static void handle(CubeNetworking.PlanetPayload var0, IPayloadContext var1) {
      PlanetView.load(var0.dimension(), var0.data());
   }

   public static void handle(CubeNetworking.MovingBlockPayload var0, IPayloadContext var1) {
      ClientLevel var2 = Minecraft.getInstance().level;
      if (var2 != null) {
         BlockPos var3 = var0.pos();
         BlockEntity var5;
         if ((var5 = var2.getBlockEntity(var3)) instanceof PistonMovingBlockEntity) {
            PistonMovingBlockEntity var4 = (PistonMovingBlockEntity)var5;
            if (var4.getMovedState() == var0.movedState() && var4.getDirection() == var0.direction() && var4.isExtending() == var0.extending()) {
               return;
            }
         }

         var2.setBlock(var3, var0.pistonState(), 2);
         var2.setBlockEntity(
            MovingPistonBlock.newMovingBlockEntity(var3, var0.pistonState(), var0.movedState(), var0.direction(), var0.extending(), var0.source())
         );
      }
   }
}
