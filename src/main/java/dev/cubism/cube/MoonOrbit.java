package dev.cubism.cube;

import com.mojang.brigadier.arguments.DoubleArgumentType;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import com.mojang.brigadier.builder.RequiredArgumentBuilder;
import dev.cubism.network.CubeNetworking;
import java.util.Locale;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.core.HolderLookup.Provider;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.datafix.DataFixTypes;
import net.minecraft.world.level.saveddata.SavedData;
import net.minecraft.world.level.saveddata.SavedData.Factory;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.RegisterCommandsEvent;
import net.neoforged.neoforge.event.server.ServerStartedEvent;
import org.jspecify.annotations.Nullable;

public final class MoonOrbit extends SavedData {
   public static final double MAX_SPEED = 16.0;
   private static final String DATA_NAME = "cubism_moon_orbit";
   private static final Factory<MoonOrbit> FACTORY = new Factory<>(
      () -> new MoonOrbit(MoonOrbit.Clock.DEFAULT),
      (var0, var1) -> new MoonOrbit(
         new MoonOrbit.Clock(
            var0.getLong("anchor_tick"), var0.getDouble("phase_ticks"), var0.contains("speed") ? Math.clamp(var0.getDouble("speed"), 0.0, 16.0) : 1.0
         )
      ),
      DataFixTypes.SAVED_DATA_COMMAND_STORAGE
   );
   private MoonOrbit.Clock clock;

   private MoonOrbit(MoonOrbit.Clock var1) {
      this.clock = var1;
   }

   public CompoundTag save(CompoundTag var1, Provider var2) {
      var1.putLong("anchor_tick", this.clock.anchorTick());
      var1.putDouble("phase_ticks", this.clock.phaseTicks());
      var1.putDouble("speed", this.clock.speed());
      return var1;
   }

   public static void register() {
      NeoForge.EVENT_BUS.addListener((ServerStartedEvent var0) -> {
         MinecraftServer var1 = var0.getServer();
         ServerLevel var2 = var1.overworld();
         SeamLayout var3 = SeamLayout.of(var2);
         if (var3 != null) {
            var3.setMoonClock(((MoonOrbit)var2.getDataStorage().computeIfAbsent(FACTORY, "cubism_moon_orbit")).clock);
         }
      });
      NeoForge.EVENT_BUS
         .addListener(
            (RegisterCommandsEvent var0) -> var0.getDispatcher()
               .register(
                  (LiteralArgumentBuilder)Commands.literal("moonorbit")
                     .then(
                        ((LiteralArgumentBuilder)Commands.literal("speed").executes(var0x -> speed((CommandSourceStack)var0x.getSource(), null)))
                           .then(
                              ((RequiredArgumentBuilder)Commands.argument("multiplier", DoubleArgumentType.doubleArg(0.0, 16.0))
                                    .requires(var0x -> var0x.hasPermission(2)))
                                 .executes(var0x -> speed((CommandSourceStack)var0x.getSource(), DoubleArgumentType.getDouble(var0x, "multiplier")))
                           )
                     )
               )
         );
   }

   private static int speed(CommandSourceStack var0, @Nullable Double var1) {
      ServerLevel var2 = var0.getServer().overworld();
      SeamLayout var3 = SeamLayout.of(var2);
      if (var3 != null && !var3.grids().isEmpty()) {
         MoonOrbit var4 = (MoonOrbit)var2.getDataStorage().computeIfAbsent(FACTORY, "cubism_moon_orbit");
         if (var1 != null) {
            var4.clock = var4.clock.withSpeed(var2.getGameTime(), var1);
            var4.setDirty();
            var3.setMoonClock(var4.clock);
            CubeNetworking.broadcastMoonClock(var0.getServer(), var4.clock);
         }

         String var5 = var4.clock.speed() == 0.0 ? "Moon orbit is paused" : String.format(Locale.ROOT, "Moon orbit speed is %sx", var4.clock.speed());
         var0.sendSuccess(() -> Component.literal(var5), var1 != null);
         return 1;
      } else {
         var0.sendFailure(Component.literal("Moon orbit is available in a Cubism overworld."));
         return 0;
      }
   }

   public record Clock(long anchorTick, double phaseTicks, double speed) {
      public static final MoonOrbit.Clock DEFAULT = new MoonOrbit.Clock(0L, 0.0, 1.0);

      public double phaseAt(double var1) {
         return this.phaseTicks + (var1 - this.anchorTick) * this.speed;
      }

      MoonOrbit.Clock withSpeed(long var1, double var3) {
         return new MoonOrbit.Clock(var1, this.phaseAt(var1), var3);
      }
   }
}
