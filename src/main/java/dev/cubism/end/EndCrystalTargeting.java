package dev.cubism.end;

import dev.cubism.cube.SeamLayout;
import dev.cubism.seam.SeamInteraction;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.function.Predicate;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.boss.enderdragon.EndCrystal;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.ClipContext.Block;
import net.minecraft.world.level.ClipContext.Fluid;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.HitResult.Type;

public final class EndCrystalTargeting {
   private EndCrystalTargeting() {
   }

   public static boolean isOrbital(Entity var0) {
      return var0 instanceof EndCrystal && ((OrbitalCrystal)var0).cubism$orbitalSlot() >= 0;
   }

   public static List<EntityHitResult> hits(Level var0, Entity var1, Vec3 var2, Vec3 var3, Predicate<Entity> var4, double var5, boolean var7, Block var8) {
      SeamLayout var9 = SeamLayout.of(var1);
      int var10 = var9 != null && var9.gridId().equals(EndPlanet.ID) ? SeamInteraction.regionFace(var9, var2.x, var2.z) : -1;
      if (var10 < 0) {
         return List.of();
      }

      int[] var11 = var9.motion(var10, 0);
      Vec3 var12 = SeamInteraction.move(var11, var2);
      Vec3 var13 = SeamInteraction.move(var11, var3);
      AABB var14 = new AABB(var12, var13).inflate(2.0 + var5);
      if (!var14.intersects(new AABB(EndPlanet.origin(var9)).inflate(96.0, 128.0, 96.0))) {
         return List.of();
      }

      List<EndCrystal> var15 = var0.getEntitiesOfClass(EndCrystal.class, var14, var2x -> var2x != var1 && isOrbital(var2x) && var4.test(var2x));
      if (var15.isEmpty()) {
         return List.of();
      }

      int[] var16 = var9.motion(0, var10);
      ArrayList<EntityHitResult> var17 = new ArrayList<>();

      for (EndCrystal var18 : var15) {
         int var20 = ((OrbitalCrystal)var18).cubism$orbitalSlot();
         Vec3 var21 = OrbitalPillars.position(var9, var20, var0.getGameTime());
         AABB var22 = var18.getBoundingBox().move(var21.subtract(var18.position())).inflate(var5);
         Vec3 var23 = var7 && var22.contains(var12) ? var12 : (Vec3)var22.clip(var12, var13).orElse(null);
         if (var23 != null) {
            Vec3 var24 = SeamInteraction.move(var16, var23);
            if (SeamInteraction.clip(var0, var9, new ClipContext(var2, var24, var8, Fluid.NONE, var1)).getType() == Type.MISS) {
               var17.add(new EntityHitResult(var18, var24));
            }
         }
      }

      var17.sort(Comparator.comparingDouble(var1x -> var1x.getLocation().distanceToSqr(var2)));
      return var17;
   }
}
