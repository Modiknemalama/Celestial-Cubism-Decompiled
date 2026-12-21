package dev.cubism.client.compat;

import java.lang.invoke.MethodHandle;
import java.lang.invoke.MethodHandles;
import java.lang.invoke.MethodType;
import java.lang.invoke.MethodHandles.Lookup;
import net.minecraft.world.entity.Entity;
import net.neoforged.fml.ModList;

public final class BarrelRoll {
   private static final MethodHandle IS_ROLLING;
   private static final MethodHandle GET_ROLL;

   static {
      MethodHandle var0 = null;
      MethodHandle var1 = null;
      if (ModList.get().isLoaded("do_a_barrel_roll")) {
         try {
            Class var2 = Class.forName("nl.enjarai.doabarrelroll.api.RollEntity");
            Lookup var3 = MethodHandles.publicLookup();
            var0 = var3.findVirtual(var2, "doABarrelRoll$isRolling", MethodType.methodType(boolean.class));
            var1 = var3.findVirtual(var2, "doABarrelRoll$getRoll", MethodType.methodType(float.class));
         } catch (ReflectiveOperationException var4) {
            var0 = null;
         }
      }

      IS_ROLLING = var0;
      GET_ROLL = var1;
   }

   private BarrelRoll() {
   }

   public static boolean rolling(Entity var0) {
      try {
         return IS_ROLLING != null && (boolean)IS_ROLLING.invoke((Entity)var0);
      } catch (Throwable var1) {
         return false;
      }
   }

   public static float roll(Entity var0) {
      try {
         return (float)GET_ROLL.invoke((Entity)var0);
      } catch (Throwable var1) {
         return 0.0F;
      }
   }
}
