package dev.cubism.client.debug;

import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import dev.cubism.client.SeamClient;
import dev.cubism.client.render.CubeSky;
import dev.cubism.cube.CelestialBody;
import dev.cubism.cube.CubeGravity;
import dev.cubism.cube.SeamLayout;
import dev.cubism.gravity.GravityLock;
import dev.cubism.seam.SeamCrossing;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.client.gui.VanillaGuiLayers;
import net.neoforged.neoforge.client.event.RegisterGuiLayersEvent;
import net.neoforged.neoforge.client.event.RegisterClientCommandsEvent;
import net.neoforged.neoforge.common.NeoForge;

public final class GravityHud {
   private static final int WHITE = -722948;
   private static final int DIM = -4273702;
   private static final int HOME = -9257729;
   private static final int TRANSITION = -12685;
   private static final int COMPANION = -3036417;
   private static boolean visible;
   private static List<GravityHud.Line> lines = List.of();

   private GravityHud() {
   }

   public static void register(IEventBus var0) {
      // The HUD command belongs to the client dispatcher, not server command registration.
      var0.addListener(
         (RegisterGuiLayersEvent var0x) -> var0x.registerBelow(VanillaGuiLayers.CHAT, ResourceLocation.fromNamespaceAndPath("cubism", "gravity_debug"), GravityHud::extract)
      );
      NeoForge.EVENT_BUS
         .addListener(
            (RegisterClientCommandsEvent var0x) -> var0x.getDispatcher()
               .register(
                  (LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)Commands.literal("cubegravity").executes(var0xx -> {
                           visible = !visible;
                           return 1;
                        }))
                        .then(
                           Commands.literal("atmosphere")
                              .executes(
                                 var0xx -> {
                                    CubeSky.setAtmosphereVisible(!CubeSky.atmosphereVisible());
                                    ((CommandSourceStack)var0xx.getSource())
                                       .sendSuccess(
                                          () -> Component.literal(CubeSky.atmosphereVisible() ? "Cubism atmosphere enabled" : "Vanilla sky rendering enabled"),
                                          false
                                       );
                                    return 1;
                                 }
                              )
                        ))
                     .then(
                        Commands.literal("meshes")
                           .executes(
                              var0xx -> {
                                 CubeSky.setPlanetMeshesVisible(!CubeSky.planetMeshesVisible());
                                 ((CommandSourceStack)var0xx.getSource())
                                    .sendSuccess(
                                       () -> Component.literal(CubeSky.planetMeshesVisible() ? "Coarse sky meshes enabled" : "Coarse sky meshes hidden"), false
                                    );
                                 return 1;
                              }
                           )
                     )
               )
         );
   }

   public static void tick(Minecraft var0) {
      if (visible && var0.player != null) {
         LocalPlayer var1 = var0.player;
         SeamLayout var2 = SeamLayout.of(var1);
         if (var2 != null && var2.hasSpace()) {
            int var3 = var2.regionAt(var1.getBlockX(), var1.getBlockZ());
            if (var3 < 0) {
               lines = List.of(new GravityHud.Line("Cubism gravity", -722948), new GravityHud.Line("Outside the Cubism regions", -4273702));
            } else {
               Vec3 var4 = var1.getBoundingBox().getCenter();
               Vec3 var5 = var2.cubeOffset(var3, var4.x, var4.y, var4.z);
               CubeGravity var6 = var2.gravity;
               double var7 = Math.max(Math.abs(var5.x), Math.max(Math.abs(var5.y), Math.abs(var5.z)));
               double var9 = var6.radialBlend(var5);
               int var11 = 0;
               ArrayList var12 = new ArrayList();

               for (CubeGravity.Contribution var13 : var6.contributions(var5, var1.level().getGameTime())) {
                  CelestialBody var15 = var13.body();
                  double var16 = var13.distance();
                  boolean var18 = var15.id().equals(var6.solarSystem().home().id());
                  if (var13.pull().lengthSqr() > 0.0) {
                     var11++;
                  }

                  var12.add(
                     new GravityHud.Line(
                        String.format(
                           Locale.ROOT,
                           "%s   %5.3f g   %,.0f blocks   %s",
                           var15.id(),
                           var13.pull().length(),
                           var16,
                           var18 && var9 < 1.0 ? "local" : radialStage(var15, var16)
                        ),
                        var18 ? -9257729 : -3036417
                     )
                  );
                  var12.add(
                     new GravityHud.Line(String.format(Locale.ROOT, "  Radial fade   %,.0f to %,.0f blocks", var15.fadeStart(), var15.fadeEnd()), -4273702)
                  );
               }

               String var19;
               int var20;
               if (var9 <= 0.0) {
                  var19 = "Cube gravity";
                  var20 = -9257729;
               } else if (var9 < 1.0) {
                  var19 = "Cube to radial   " + Math.round(100.0 * var9) + "% blended";
                  var20 = -12685;
               } else if (var11 == 0) {
                  var19 = "Free space   beyond gravity range";
                  var20 = -4273702;
               } else {
                  var19 = var11 > 1 ? "Radial gravity   overlapping fields" : "Radial gravity   one field";
                  var20 = -3036417;
               }

               ArrayList var21 = new ArrayList(10);
               var21.add(new GravityHud.Line("Cubism gravity   /cubegravity", -722948));
               var21.add(new GravityHud.Line(var19, var20));
               var21.add(
                  new GravityHud.Line(
                     String.format(Locale.ROOT, "Cube level   %,.0f   blend %,.0f to %,.0f", var7, var6.radialTransitionStart(), var6.radialTransitionEnd()),
                     -4273702
                  )
               );
               var21.addAll(var12);
               Vec3 var22 = SeamCrossing.spacePull(var2, var1);
               if (var22 != null) {
                  var21.add(
                     new GravityHud.Line(
                        String.format(Locale.ROOT, "Net field in local axes   %5.3f g   (%+.3f, %+.3f, %+.3f)", var22.length(), var22.x, var22.y, var22.z),
                        -722948
                     )
                  );
               }

               boolean var17 = var1.getAbilities().flying;
               boolean var23 = GravityLock.locked(var1);
               if (var17 || var23) {
                  var21.add(new GravityHud.Line(var17 ? "Creative or spectator flight" : "Steadfast overrides the field", -12685));
               }

               var21.add(
                  new GravityHud.Line(
                     String.format(
                        Locale.ROOT,
                        "%d FPS   Voxy %s   meshes %s   air %s",
                        var0.getFps(),
                        SeamClient.VOXY ? "loaded" : "absent",
                        CubeSky.planetMeshesVisible() ? "on" : "off",
                        CubeSky.atmosphereVisible() ? "on" : "off"
                     ),
                     -4273702
                  )
               );
               lines = List.copyOf(var21);
            }
         } else {
            lines = List.of(new GravityHud.Line("Cubism gravity", -722948), new GravityHud.Line("Enter a Cubism overworld", -4273702));
         }
      } else {
         lines = List.of();
      }
   }

   private static String radialStage(CelestialBody var0, double var1) {
      if (var1 >= var0.fadeEnd()) {
         return "out of range";
      } else {
         return var1 >= var0.fadeStart() ? "fading" : "radial";
      }
   }

   private static void extract(GuiGraphics var0, DeltaTracker var1) {
      if (visible && !lines.isEmpty()) {
         Font var2 = Minecraft.getInstance().font;
         int var3 = 0;

         for (GravityHud.Line var4 : lines) {
            var3 = Math.max(var3, var2.width(var4.text()));
         }

         var0.fill(6, 6, var3 + 18, 18 + lines.size() * 11, -636479454);
         byte var7 = 12;

         for (GravityHud.Line var8 : lines) {
            var0.drawString(var2, var8.text(), 12, var7, var8.color());
            var7 += 11;
         }
      }
   }

   private record Line(String text, int color) {
   }
}
