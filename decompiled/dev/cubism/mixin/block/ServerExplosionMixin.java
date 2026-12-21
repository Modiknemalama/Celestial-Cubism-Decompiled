package dev.cubism.mixin.block;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;
import dev.cubism.cube.SeamLayout;
import dev.cubism.seam.SeamInteraction;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Explosion;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.ClipContext.Block;
import net.minecraft.world.level.ClipContext.Fluid;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(Explosion.class)
public abstract class ServerExplosionMixin {
   @Shadow
   @Final
   private Level level;

   @Shadow
   public abstract Vec3 center();

   @WrapOperation(
      method = "explode",
      at = @At(
         value = "INVOKE",
         target = "Lnet/minecraft/world/level/Level;getEntities(Lnet/minecraft/world/entity/Entity;Lnet/minecraft/world/phys/AABB;)Ljava/util/List;"
      )
   )
   private List<Entity> cubism$entitiesAcrossSeams(Level var1, @Nullable Entity var2, AABB var3, Operation<List<Entity>> var4) {
      Vec3 var5 = this.center();
      SeamLayout var6 = SeamLayout.at(var1, BlockPos.containing(var5));
      return var6 == null
         ? (List)var4.call(new Object[]{var1, var2, var3})
         : SeamInteraction.acrossSeams(var6, var5.x, var5.z, var3, var3x -> (List<Entity>)var4.call(new Object[]{var1, var2, var3x}));
   }

   @WrapOperation(
      method = "explode",
      at = @At(value = "INVOKE", target = "Lnet/minecraft/world/entity/Entity;distanceToSqr(Lnet/minecraft/world/phys/Vec3;)D")
   )
   private double cubism$distanceAcrossSeam(Entity var1, Vec3 var2, Operation<Double> var3) {
      SeamLayout var4 = SeamLayout.at(this.level, BlockPos.containing(var2));
      return (Double)var3.call(new Object[]{var1, var4 == null ? var2 : SeamInteraction.intoRegionOf(var4, var2, var1.getX(), var1.getZ())});
   }

   @WrapOperation(method = "explode", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/entity/Entity;getX()D"))
   private double cubism$shownX(Entity var1, Operation<Double> var2) {
      return this.cubism$shownPosition(var1).x;
   }

   @WrapOperation(method = "explode", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/entity/Entity;getZ()D"))
   private double cubism$shownZ(Entity var1, Operation<Double> var2) {
      return this.cubism$shownPosition(var1).z;
   }

   @WrapOperation(method = "explode", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/entity/Entity;getY()D"))
   private double cubism$shownY(Entity var1, Operation<Double> var2) {
      return this.cubism$shownPosition(var1).y;
   }

   @WrapOperation(method = "explode", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/entity/Entity;getEyeY()D"))
   private double cubism$shownEyeY(Entity var1, Operation<Double> var2) {
      return this.cubism$shownPosition(var1).y + (Double)var2.call(new Object[]{var1}) - var1.getY();
   }

   @Unique
   private Vec3 cubism$shownPosition(Entity var1) {
      Vec3 var2 = this.center();
      SeamLayout var3 = SeamLayout.at(this.level, BlockPos.containing(var2));
      return var3 == null ? var1.position() : SeamInteraction.intoRegionOf(var3, var1.position(), var2.x, var2.z);
   }

   @WrapOperation(
      method = "getSeenPercent",
      at = @At(
         value = "INVOKE",
         target = "Lnet/minecraft/world/level/Level;clip(Lnet/minecraft/world/level/ClipContext;)Lnet/minecraft/world/phys/BlockHitResult;"
      )
   )
   private static BlockHitResult cubism$exposureRayAcrossSeam(Level var0, ClipContext var1, Operation<BlockHitResult> var2, @Local(argsOnly = true) Entity var3) {
      Vec3 var4 = var1.getTo();
      SeamLayout var5 = SeamLayout.at(var0, BlockPos.containing(var4));
      if (var5 == null) {
         return (BlockHitResult)var2.call(new Object[]{var0, var1});
      }

      Vec3 var6 = var1.getFrom();
      Vec3 var7 = SeamInteraction.intoRegionOf(var5, var4, var3.getX(), var3.getZ());
      return SeamInteraction.clip(var0, var5, new ClipContext(var6, var7, Block.COLLIDER, Fluid.NONE, var3));
   }

   @WrapOperation(
      method = "explode",
      at = @At(
         value = "INVOKE",
         target = "Lnet/neoforged/neoforge/event/EventHooks;getExplosionKnockback(Lnet/minecraft/world/level/Level;Lnet/minecraft/world/level/Explosion;Lnet/minecraft/world/entity/Entity;Lnet/minecraft/world/phys/Vec3;)Lnet/minecraft/world/phys/Vec3;"
      )
   )
   private Vec3 cubism$pushInEntityRegion(Level var1, Explosion var2, Entity var3, Vec3 var4, Operation<Vec3> var5) {
      Vec3 var6 = var2.center();
      SeamLayout var7 = SeamLayout.at(var1, BlockPos.containing(var6));
      Vec3 var8 = var7 == null ? var4 : SeamInteraction.turnIntoRegionOf(var7, var4, var6.x, var6.z, var3.getX(), var3.getZ());
      return (Vec3)var5.call(new Object[]{var1, var2, var3, var8});
   }
}
