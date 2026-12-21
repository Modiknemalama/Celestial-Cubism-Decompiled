package dev.cubism.client.render;

import net.minecraft.client.multiplayer.ClientLevel;

public final class EndOrbitClock {
   private static long frame;

   private EndOrbitClock() {
   }

   public static void capture(ClientLevel var0) {
      frame = var0 == null ? 0L : var0.getGameTime();
   }

   public static long frame() {
      return frame;
   }
}
