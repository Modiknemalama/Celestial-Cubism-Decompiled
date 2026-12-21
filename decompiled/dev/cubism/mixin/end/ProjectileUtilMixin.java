package dev.cubism.mixin.end;

import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import com.llamalad7.mixinextras.sugar.Local;
import dev.cubism.end.EndCrystalTargeting;
import java.util.List;
import java.util.function.Predicate;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.projectile.ProjectileUtil;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.ClipContext.Block;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(ProjectileUtil.class)
public abstract class ProjectileUtilMixin {
   @ModifyReturnValue(
      method = "getEntityHitResult(Lnet/minecraft/world/level/Level;Lnet/minecraft/world/entity/Entity;Lnet/minecraft/world/phys/Vec3;Lnet/minecraft/world/phys/Vec3;Lnet/minecraft/world/phys/AABB;Ljava/util/function/Predicate;F)Lnet/minecraft/world/phys/EntityHitResult;",
      at = @At("RETURN")
   )
   private static @Nullable EntityHitResult cubism$hitOrbitalCrystal(
      @Nullable EntityHitResult var0,
      @Local(argsOnly = true) Level var1,
      @Local(argsOnly = true) Entity var2,
      @Local(argsOnly = true, ordinal = 0) Vec3 var3,
      @Local(argsOnly = true, ordinal = 1) Vec3 var4,
      @Local(argsOnly = true) Predicate<Entity> var5,
      @Local(argsOnly = true) float var6
   ) {
      List var7 = EndCrystalTargeting.hits(var1, var2, var3, var4, var5, var6, false, Block.COLLIDER);
      if (var7.isEmpty()) {
         return var0;
      } else {
         EntityHitResult var8 = (EntityHitResult)var7.getFirst();
         if (var0 != null && (!EndCrystalTargeting.isOrbital(var0.getEntity()) || var8.getEntity() != var0.getEntity())) {
            double var9 = var0.getEntity().getBoundingBox().inflate(var6).clip(var3, var4).<Double>map(var3::distanceToSqr).orElse(Double.POSITIVE_INFINITY);
            return var8.getLocation().distanceToSqr(var3) < var9 ? var8 : var0;
         } else {
            return var8;
         }
      }
   }

   @ModifyReturnValue(
      method = "getEntityHitResult(Lnet/minecraft/world/entity/Entity;Lnet/minecraft/world/phys/Vec3;Lnet/minecraft/world/phys/Vec3;Lnet/minecraft/world/phys/AABB;Ljava/util/function/Predicate;D)Lnet/minecraft/world/phys/EntityHitResult;",
      at = @At("RETURN")
   )
   private static @Nullable EntityHitResult cubism$pickOrbitalCrystal(
      @Nullable EntityHitResult var0,
      @Local(argsOnly = true) Entity var1,
      @Local(argsOnly = true, ordinal = 0) Vec3 var2,
      @Local(argsOnly = true, ordinal = 1) Vec3 var3,
      @Local(argsOnly = true) Predicate<Entity> var4,
      @Local(argsOnly = true) double var5
   ) {
      List var7 = EndCrystalTargeting.hits(var1.level(), var1, var2, var3, var4, 0.0, true, Block.OUTLINE);
      if (var7.isEmpty()) {
         return var0;
      }

      EntityHitResult var8 = (EntityHitResult)var7.getFirst();
      double var9 = var8.getLocation().distanceToSqr(var2);
      return !(var9 < var5) || var0 != null && !(var9 < var0.getLocation().distanceToSqr(var2)) && var8.getEntity() != var0.getEntity() ? var0 : var8;
   }
}
