package dev.cubism.client.render;

import dev.cubism.cube.SeamLayout;
import dev.cubism.end.EndPlanet;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.core.BlockPos;
import net.minecraft.world.phys.Vec3;

public final class EndCloak {
   public static final double TERRAIN_LIMIT = 200.0;
   public static final double FADE_START = 225.0;
   public static final double FADE_END = 330.0;

   private EndCloak() {
   }

   public static float visibility(double var0) {
      double var2 = Math.clamp((var0 - 225.0) / 105.0, 0.0, 1.0);
      return (float)(1.0 - var2 * var2 * (3.0 - 2.0 * var2));
   }

   public static boolean useSkyMesh(Vec3 var0) {
      ClientLevel var1 = Minecraft.getInstance().level;
      if (var1 != null && var0 != null) {
         BlockPos var2 = BlockPos.containing(var0);
         SeamLayout var3 = SeamLayout.at(var1, var2);
         if (var3 != null && var3.gridId().equals(EndPlanet.ID)) {
            int var4 = var3.regionAt(var2.getX(), var2.getZ());
            return var4 >= 0 && var3.cubeOffset(var4, var0.x, var0.y, var0.z).lengthSqr() >= 40000.0;
         } else {
            return false;
         }
      } else {
         return false;
      }
   }
}
