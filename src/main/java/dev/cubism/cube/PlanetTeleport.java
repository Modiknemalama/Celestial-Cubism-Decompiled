package dev.cubism.cube;

import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import java.util.stream.Stream;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.SharedSuggestionProvider;
import net.minecraft.commands.arguments.ResourceLocationArgument;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap.Types;
import net.minecraft.world.level.portal.DimensionTransition;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.RegisterCommandsEvent;
import org.jspecify.annotations.Nullable;

public final class PlanetTeleport {
   private static final ResourceLocation EARTH = ResourceLocation.withDefaultNamespace("earth");
   private static final int[] LANDING_OFFSETS = new int[]{0, 4, -4, 8, -8};

   private PlanetTeleport() {
   }

   public static void register() {
      NeoForge.EVENT_BUS
         .addListener(
            (RegisterCommandsEvent var0) -> var0.getDispatcher()
               .register(
                  (LiteralArgumentBuilder)((LiteralArgumentBuilder)Commands.literal("planet").requires(var0x -> var0x.hasPermission(2)))
                     .then(
                        Commands.literal("tp")
                           .then(
                              Commands.argument("destination", ResourceLocationArgument.id())
                                 .suggests(
                                    (var0x, var1) -> {
                                       SeamLayout var2 = SeamLayout.of(((CommandSourceStack)var0x.getSource()).getServer().overworld());
                                       return SharedSuggestionProvider.suggest(
                                          var2 == null
                                             ? Stream.empty()
                                             : Stream.concat(Stream.of("earth"), var2.grids().stream().map(PlanetTeleport::commandName)),
                                          var1
                                       );
                                    }
                                 )
                                 .executes(var0x -> teleport((CommandSourceStack)var0x.getSource(), ResourceLocationArgument.getId(var0x, "destination")))
                           )
                     )
               )
         );
   }

   private static String commandName(SeamLayout var0) {
      ResourceLocation var1 = var0.gridId();
      return var1.getNamespace().equals("cubism") && !var1.getPath().equals("earth") ? var1.getPath() : var1.toString();
   }

   private static @Nullable SeamLayout body(SeamLayout var0, ResourceLocation var1) {
      if (!var1.equals(EARTH) && !var1.equals(var0.gridId())) {
         ResourceLocation var2 = var1.getNamespace().equals("minecraft") ? ResourceLocation.fromNamespaceAndPath("cubism", var1.getPath()) : var1;

         for (SeamLayout var3 : var0.grids()) {
            if (var3.gridId().equals(var1)) {
               return var3;
            }
         }

         return var0.grids().stream().filter(var1x -> var1x.gridId().equals(var2)).findFirst().orElse(null);
      } else {
         return var0;
      }
   }

   private static int teleport(CommandSourceStack var0, ResourceLocation var1) throws CommandSyntaxException {
      ServerPlayer var2 = var0.getPlayerOrException();
      ServerLevel var3 = var0.getServer().overworld();
      SeamLayout var4 = SeamLayout.of(var3);
      if (var4 == null) {
         var0.sendFailure(Component.literal("Planet teleport is available in a Cubism overworld."));
         return 0;
      } else {
         SeamLayout var5 = body(var4, var1);
         if (var5 == null) {
            var0.sendFailure(Component.literal("Unknown planet: " + var1));
            return 0;
         } else {
            Vec3 var6 = findLanding(var3, var5, var2);
            if (var6 == null) {
               var0.sendFailure(Component.literal("No clear landing spot near the top-face centre of " + var5.gridId()));
               return 0;
            } else if (var2.changeDimension(new DimensionTransition(var3, var6, Vec3.ZERO, var2.getYRot(), 0.0F, var1x -> {
               var1x.setDeltaMovement(Vec3.ZERO);
               var2.setKnownMovement(Vec3.ZERO);
               DimensionTransition.PLACE_PORTAL_TICKET.onTransition(var1x);
            })) == null) {
               var0.sendFailure(Component.literal("Could not teleport to " + var5.gridId()));
               return 0;
            } else {
               var0.sendSuccess(() -> Component.literal("Arrived on " + (var5 == var4 ? "Earth" : var5.gridId())), false);
               return 1;
            }
         }
      }
   }

   static @Nullable Vec3 findLanding(ServerLevel var0, SeamLayout var1, ServerPlayer var2) {
      int[] var6 = LANDING_OFFSETS;
      int var5 = LANDING_OFFSETS.length;

      for (int var4 = 0; var4 < var5; var4++) {
         int var3 = var6[var4];
         int[] var10 = LANDING_OFFSETS;
         int var9 = LANDING_OFFSETS.length;

         for (int var8 = 0; var8 < var9; var8++) {
            int var7 = var10[var8];
            Vec3 var11 = landingAt(var0, var1, var2, var3, var7);
            if (var11 != null) {
               return var11;
            }
         }
      }

      for (byte var12 = 16; var12 <= Math.min(96, var1.radius / 2); var12 += 16) {
         for (int var13 = -var12; var13 <= var12; var13 += var12) {
            for (int var14 = -var12; var14 <= var12; var14 += var12) {
               if (var13 != 0 || var14 != 0) {
                  Vec3 var15 = landingAt(var0, var1, var2, var13, var14);
                  if (var15 != null) {
                     return var15;
                  }
               }
            }
         }
      }

      return null;
   }

   private static @Nullable Vec3 landingAt(ServerLevel var0, SeamLayout var1, ServerPlayer var2, int var3, int var4) {
      int var5 = var1.offsetX(0) + var3;
      var0.getChunkAt(new BlockPos(var5, var1.surfaceY, var4));
      int var6 = var0.getHeight(Types.MOTION_BLOCKING, var5, var4);
      if (var6 > var0.getMinBuildHeight() && var6 + 2 < var0.getMaxBuildHeight()) {
         BlockPos var7 = new BlockPos(var5, var6, var4);
         BlockPos var8 = var7.below();
         BlockState var9 = var0.getBlockState(var8);
         Vec3 var10 = Vec3.atBottomCenterOf(var7);
         return var9.getFluidState().isEmpty()
               && var9.isFaceSturdy(var0, var8, Direction.UP)
               && var0.getFluidState(var7).isEmpty()
               && var0.getFluidState(var7.above()).isEmpty()
               && var0.noCollision(var2, var2.getDimensions(Pose.STANDING).makeBoundingBox(var10))
            ? var10
            : null;
      } else {
         return null;
      }
   }
}
