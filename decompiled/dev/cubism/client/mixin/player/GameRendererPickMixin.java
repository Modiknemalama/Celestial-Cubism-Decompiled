package dev.cubism.client.mixin.player;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import dev.cubism.client.CubeFlight;
import dev.cubism.client.SeamClient;
import dev.cubism.cube.SeamLayout;
import dev.cubism.end.EndCrystalTargeting;
import dev.cubism.end.EndPlanet;
import dev.cubism.seam.SeamInteraction;
import java.util.List;
import java.util.function.Predicate;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.ClipContext.Block;
import net.minecraft.world.level.ClipContext.Fluid;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(GameRenderer.class)
public abstract class GameRendererPickMixin {
   @ModifyExpressionValue(
      method = "pick(F)V",
      at = @At(
         value = "INVOKE",
         target = "Lnet/minecraft/client/renderer/GameRenderer;pick(Lnet/minecraft/world/entity/Entity;DDF)Lnet/minecraft/world/phys/HitResult;"
      )
   )
   private HitResult cubism$targetOwner(HitResult var1) {
      return SeamClient.layout == null ? var1 : SeamInteraction.toOwner(SeamClient.layout, var1);
   }

   @WrapOperation(
      method = "pick(Lnet/minecraft/world/entity/Entity;DDF)Lnet/minecraft/world/phys/HitResult;",
      at = @At(value = "INVOKE", target = "Lnet/minecraft/world/entity/Entity;getEyePosition(F)Lnet/minecraft/world/phys/Vec3;")
   )
   private Vec3 cubism$pickFromShownEye(Entity var1, float var2, Operation<Vec3> var3) {
      return CubeFlight.eyePosition(var1, var2, (Vec3)var3.call(new Object[]{var1, var2}));
   }

   @WrapOperation(
      method = "pick(Lnet/minecraft/world/entity/Entity;DDF)Lnet/minecraft/world/phys/HitResult;",
      at = @At(value = "INVOKE", target = "Lnet/minecraft/world/entity/Entity;pick(DFZ)Lnet/minecraft/world/phys/HitResult;")
   )
   private HitResult cubism$pickBlockFromShownEye(Entity var1, double var2, float var4, boolean var5, Operation<HitResult> var6) {
      SeamLayout var7 = SeamLayout.of(var1);
      if (var7 == null) {
         return (HitResult)var6.call(new Object[]{var1, var2, var4, var5});
      }

      Vec3 var8 = var1.getEyePosition(var4);
      Vec3 var9 = CubeFlight.eyePosition(var1, var4, var8);
      if (var9.equals(var8)) {
         return (HitResult)var6.call(new Object[]{var1, var2, var4, var5});
      }

      Vec3 var10 = var9.add(var1.getViewVector(var4).scale(var2));
      Fluid var11 = var5 ? Fluid.ANY : Fluid.NONE;
      return SeamInteraction.clip(var1.level(), var7, new ClipContext(var9, var10, Block.OUTLINE, var11, var1));
   }

   @WrapOperation(
      method = "pick(Lnet/minecraft/world/entity/Entity;DDF)Lnet/minecraft/world/phys/HitResult;",
      at = @At(
         value = "INVOKE",
         target = "Lnet/minecraft/world/entity/projectile/ProjectileUtil;getEntityHitResult(Lnet/minecraft/world/entity/Entity;Lnet/minecraft/world/phys/Vec3;Lnet/minecraft/world/phys/Vec3;Lnet/minecraft/world/phys/AABB;Ljava/util/function/Predicate;D)Lnet/minecraft/world/phys/EntityHitResult;"
      )
   )
   private @Nullable EntityHitResult cubism$pickAcrossSeams(
      Entity var1, Vec3 var2, Vec3 var3, AABB var4, Predicate<Entity> var5, double var6, Operation<EntityHitResult> var8
   ) {
      Predicate var9 = var5.and(var0 -> !EndCrystalTargeting.isOrbital(var0));
      EntityHitResult var10 = (EntityHitResult)var8.call(new Object[]{var1, var2, var3, var4, var9, var6});
      SeamLayout var11 = SeamLayout.of(var1);
      int var12 = var11 == null ? -1 : SeamInteraction.regionFace(var11, var2.x, var2.z);
      if (var12 < 0) {
         return var10;
      }

      double var13 = var10 == null ? var6 : var10.getLocation().distanceToSqr(var2);
      List var15 = EndCrystalTargeting.hits(var1.level(), var1, var2, var3, var5, 0.0, true, Block.OUTLINE);
      if (!var15.isEmpty()) {
         EntityHitResult var16 = (EntityHitResult)var15.getFirst();
         double var17 = var2.distanceToSqr(var16.getLocation());
         if (var17 < var13) {
            var10 = var16;
            var13 = var17;
         }
      }

      int var26 = var11.hasSpace() ? SeamLayout.SPACE + 1 : SeamLayout.FACES.length;

      for (int var27 = 0; var27 < var26; var27++) {
         int[] var18 = var11.motion(var12, var27);
         boolean var19 = var27 == 0 && var11.gridId().equals(EndPlanet.ID);
         if (var27 != var12 && (var18[4] != -1 || var12 == SeamLayout.SPACE || var27 == SeamLayout.SPACE || var19)) {
            Vec3 var20 = SeamInteraction.move(var18, var2);
            Vec3 var21 = SeamInteraction.move(var18, var3);
            EntityHitResult var22 = (EntityHitResult)var8.call(new Object[]{var1, var20, var21, new AABB(var20, var21).inflate(1.0), var9, var13});
            if (var22 != null) {
               Vec3 var23 = SeamInteraction.move(var11.motion(var27, var12), var22.getLocation());
               double var24 = var23.distanceToSqr(var2);
               if (var24 < var13) {
                  var10 = new EntityHitResult(var22.getEntity(), var23);
                  var13 = var24;
               }
            }
         }
      }

      return var10;
   }
}
