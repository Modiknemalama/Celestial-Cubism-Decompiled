package dev.cubism.seam;

import java.util.Map;
import java.util.WeakHashMap;
import java.util.function.Supplier;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

public final class ItemAim {
   private static final double MAX_OFFSET = 2.0;
   private static final Map<Player, ItemAim.Sent> SENT = new WeakHashMap<>();
   private static final ThreadLocal<@Nullable Vec3> ACTIVE = new ThreadLocal<>();

   private ItemAim() {
   }

   public static Vec3 eye(Player var0, Vec3 var1) {
      Vec3 var2 = ACTIVE.get();
      if (var2 != null) {
         return var2;
      } else {
         return var0 instanceof ItemAim.Source var3 ? var3.cubism$itemEye() : SeamCrossing.shownEye(var0, var1);
      }
   }

   public static void receive(Player var0, int var1, Vec3 var2) {
      SENT.put(var0, new ItemAim.Sent(var1, var2));
   }

   public static <T> T use(Player var0, int var1, Supplier<T> var2) {
      ItemAim.Sent var3 = SENT.remove(var0);
      Vec3 var4 = var0.getEyePosition();
      if (var3 != null
         && var3.sequence() == var1
         && Double.isFinite(var3.offset().lengthSqr())
         && !(var3.offset().distanceTo(var4.subtract(var0.position())) > 2.0 * var0.getScale())) {
         ACTIVE.set(SeamCrossing.clearEye(var0, var4, var0.position().add(var3.offset())));

         try {
            return (T)var2.get();
         } finally {
            ACTIVE.remove();
         }
      } else {
         return (T)var2.get();
      }
   }

   private record Sent(int sequence, Vec3 offset) {
   }

   public interface Source {
      Vec3 cubism$itemEye();
   }
}
