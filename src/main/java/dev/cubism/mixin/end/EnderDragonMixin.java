package dev.cubism.mixin.end;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import dev.cubism.cube.SeamLayout;
import dev.cubism.end.EndDragonOrientation;
import dev.cubism.end.EndPillarGrids;
import dev.cubism.end.EndPlanet;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.MoverType;
import net.minecraft.world.entity.boss.EnderDragonPart;
import net.minecraft.world.entity.boss.enderdragon.EnderDragon;
import net.minecraft.world.entity.boss.enderdragon.phases.DragonPhaseInstance;
import net.minecraft.world.entity.boss.enderdragon.phases.EnderDragonPhase;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import org.joml.Quaternionf;
import org.joml.Vector3f;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyArg;
import org.spongepowered.asm.mixin.injection.ModifyArgs;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.invoke.arg.Args;

@Mixin(EnderDragon.class)
public abstract class EnderDragonMixin {
   @Shadow
   private BlockPos fightOrigin;
   @Unique
   private Vec3 cubism$orbitTarget;
   @Unique
   private int cubism$orbitTicks;
   @Unique
   private boolean cubism$visitedSouth;

   @Inject(method = "aiStep", at = @At("HEAD"))
   private void cubism$restoreFightOrigin(CallbackInfo var1) {
      this.cubism$orbitTarget = null;
      EnderDragon var2 = (EnderDragon)(Object)this;
      Level var4;
      if (this.fightOrigin.equals(BlockPos.ZERO) && (var4 = var2.level()) instanceof ServerLevel) {
         ServerLevel var3 = (ServerLevel)var4;
         if (var3.getDragonFight() != null && var2.getUUID().equals(var3.getDragonFight().getDragonUUID())) {
            BlockPos var5 = EndPlanet.fightOrigin(var3);
            if (var5 != null) {
               var2.setFightOrigin(var5);
            }
         }
      }

      Level var6;
      if (!var2.getFightOrigin().equals(BlockPos.ZERO) && (var6 = var2.level()) instanceof ServerLevel) {
         ServerLevel var10 = (ServerLevel)var6;
         SeamLayout var7 = EndPlanet.grid(var10);
         if (var7 != null && var2.getFightOrigin().equals(EndPlanet.origin(var7))) {
            if (var2.getPhaseManager().getCurrentPhase().getPhase() != EnderDragonPhase.HOLDING_PATTERN) {
               this.cubism$orbitTicks = 0;
               this.cubism$visitedSouth = false;
            } else {
               this.cubism$orbitTicks++;
               double var8 = var2.getY() - var7.offsetY(0) - 0.5;
               this.cubism$visitedSouth |= var8 < -45.0;
               if (this.cubism$visitedSouth && this.cubism$orbitTicks >= 240 && var8 > 50.0) {
                  var2.getPhaseManager().setPhase(EnderDragonPhase.LANDING_APPROACH);
               }
            }
         }
      }
   }

   @WrapOperation(
      method = "aiStep",
      at = @At(
         value = "INVOKE",
         target = "Lnet/minecraft/world/entity/boss/enderdragon/phases/DragonPhaseInstance;getFlyTargetLocation()Lnet/minecraft/world/phys/Vec3;"
      )
   )
   private Vec3 cubism$orbitBothHemispheres(DragonPhaseInstance var1, Operation<Vec3> var2) {
      EnderDragon var3 = (EnderDragon)(Object)this;
      Level var5;
      if (var1.getPhase() == EnderDragonPhase.HOLDING_PATTERN && (var5 = var3.level()) instanceof ServerLevel) {
         ServerLevel var4 = (ServerLevel)var5;
         SeamLayout var6 = EndPlanet.grid(var4);
         if (var6 != null && var3.getFightOrigin().equals(EndPlanet.origin(var6))) {
            Vec3 var7 = var6.cubeOffset(0, var3.getX(), var3.getY(), var3.getZ());
            double var8 = (var7.y * 69.0 + var7.z * 45.0) / 6786.0;
            double var10 = Math.atan2(var8, var7.x / 74.0) + 0.24;
            double var12 = Math.sin(var10);
            this.cubism$orbitTarget = EndPillarGrids.storage(var6, 0, new Vec3(74.0 * Math.cos(var10), 69.0 * var12, 45.0 * var12));
            return this.cubism$orbitTarget;
         }
      }

      return (Vec3)var2.call(new Object[]{var1});
   }

   @WrapOperation(method = "aiStep", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/entity/boss/enderdragon/EnderDragon;setYRot(F)V", ordinal = 2))
   private void cubism$avoidDoubleSteering(EnderDragon var1, float var2, Operation<Void> var3) {
      if (this.cubism$orbitTarget == null) {
         var3.call(new Object[]{var1, var2});
      }
   }

   @WrapOperation(
      method = "aiStep",
      at = @At(
         value = "INVOKE",
         target = "Lnet/minecraft/world/entity/boss/enderdragon/EnderDragon;move(Lnet/minecraft/world/entity/MoverType;Lnet/minecraft/world/phys/Vec3;)V"
      )
   )
   private void cubism$steerAroundEnd(EnderDragon var1, MoverType var2, Vec3 var3, Operation<Void> var4) {
      if (this.cubism$orbitTarget != null) {
         Vec3 var5 = this.cubism$orbitTarget.subtract(var1.position()).normalize();
         var3 = var1.getDeltaMovement().lerp(var5.scale(1.05), 0.45);
         var1.setDeltaMovement(var3);
         float var6 = 180.0F - (float)Math.toDegrees(Math.atan2(var3.x, var3.z));
         var1.setYRot(var1.getYRot() + Mth.clamp(Mth.wrapDegrees(var6 - var1.getYRot()), -6.0F, 6.0F));
      }

      var4.call(new Object[]{var1, var2, var3});
   }

   @WrapOperation(method = "tickPart", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/entity/boss/EnderDragonPart;setPos(DDD)V"))
   private void cubism$keepHitboxesWithDragon(EnderDragonPart var1, double var2, double var4, double var6, Operation<Void> var8) {
      EnderDragon var9 = (EnderDragon)(Object)this;
      SeamLayout var10 = EndDragonOrientation.planet(var9);
      if (var10 != null) {
         Quaternionf var11 = EndDragonOrientation.attitude(
            (float)var9.getLatencyPos(7, 1.0F)[0], (float)(var9.getLatencyPos(5, 1.0F)[1] - var9.getLatencyPos(10, 1.0F)[1]) * 10.0F
         );
         float var12 = EndDragonOrientation.roll(var10, var9.position(), var11);
         Vector3f var13 = new Vector3f((float)(var2 - var9.getX()), (float)(var4 - var9.getY()), (float)(var6 - var9.getZ()));
         var11.transformInverse(var13);
         var13.rotateZ(var12);
         var11.transform(var13);
         var2 = var9.getX() + var13.x;
         var4 = var9.getY() + var13.y;
         var6 = var9.getZ() + var13.z;
      }

      var8.call(new Object[]{var1, var2, var4, var6});
   }

   @ModifyArg(
      method = "findClosestNode()I",
      at = @At(
         value = "INVOKE",
         target = "Lnet/minecraft/world/level/Level;getHeightmapPos(Lnet/minecraft/world/level/levelgen/Heightmap$Types;Lnet/minecraft/core/BlockPos;)Lnet/minecraft/core/BlockPos;"
      ),
      index = 1
   )
   private BlockPos cubism$pathHeight(BlockPos var1) {
      return var1.offset(this.fightOrigin);
   }

   @ModifyArgs(method = "findClosestNode()I", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/level/pathfinder/Node;<init>(III)V"))
   private void cubism$pathNode(Args var1) {
      var1.set(0, (Integer)var1.get(0) + this.fightOrigin.getX());
      var1.set(2, (Integer)var1.get(2) + this.fightOrigin.getZ());
   }
}
