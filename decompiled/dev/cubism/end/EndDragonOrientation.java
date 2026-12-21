package dev.cubism.end;

import dev.cubism.cube.SeamLayout;
import net.minecraft.world.entity.boss.enderdragon.EnderDragon;
import net.minecraft.world.phys.Vec3;
import org.joml.Quaternionf;
import org.joml.Vector3f;
import org.jspecify.annotations.Nullable;

public final class EndDragonOrientation {
   private EndDragonOrientation() {
   }

   public static @Nullable SeamLayout planet(EnderDragon var0) {
      SeamLayout var1 = SeamLayout.of(var0);
      return var1 != null && var1.gridId().equals(EndPlanet.ID) ? var1 : null;
   }

   public static float roll(SeamLayout var0, Vec3 var1, Quaternionf var2) {
      Vec3 var3 = var0.cubeOffset(0, var1.x, var1.y, var1.z);
      if (var3.y > 0.0 && var3.horizontalDistanceSqr() < 256.0) {
         var3 = new Vec3(0.0, 1.0, 0.0).lerp(var3.normalize(), Math.clamp((var3.horizontalDistance() - 6.0) / 10.0, 0.0, 1.0));
      }

      Vector3f var4 = var2.transformInverse(new Vector3f((float)var3.x, (float)var3.y, (float)var3.z));
      return (float)Math.atan2(-var4.x, var4.y);
   }

   public static Quaternionf attitude(float var0, float var1) {
      return new Quaternionf().rotateY((float)Math.toRadians(-var0)).rotateX((float)Math.toRadians(var1));
   }
}
