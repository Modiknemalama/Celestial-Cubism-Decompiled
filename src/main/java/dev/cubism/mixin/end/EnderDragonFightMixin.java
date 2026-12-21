package dev.cubism.mixin.end;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import dev.cubism.cube.SeamLayout;
import dev.cubism.end.EndPlanet;
import dev.cubism.end.OrbitalPillars;
import java.util.List;
import java.util.function.Predicate;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerBossEvent;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.boss.enderdragon.EndCrystal;
import net.minecraft.world.entity.boss.enderdragon.EnderDragon;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.dimension.end.DragonRespawnAnimation;
import net.minecraft.world.level.dimension.end.EndDragonFight;
import net.minecraft.world.level.dimension.end.EndDragonFight.Data;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyArg;
import org.spongepowered.asm.mixin.injection.ModifyArgs;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import org.spongepowered.asm.mixin.injection.invoke.arg.Args;

@Mixin(EndDragonFight.class)
public abstract class EnderDragonFightMixin {
   @Shadow
   @Final
   private ServerLevel level;
   @Shadow
   @Final
   private BlockPos origin;
   @Shadow
   @Final
   private ServerBossEvent dragonEvent;
   @Shadow
   private int crystalsAlive;
   @Shadow
   private int ticksSinceCrystalsScanned;

   @Shadow
   protected abstract void setRespawnStage(DragonRespawnAnimation var1);

   @Unique
   private boolean cubism$planetFight() {
      return this.level.dimension() == Level.OVERWORLD && !this.origin.equals(BlockPos.ZERO);
   }

   @Inject(
      method = "<init>(Lnet/minecraft/server/level/ServerLevel;JLnet/minecraft/world/level/dimension/end/EndDragonFight$Data;Lnet/minecraft/core/BlockPos;)V",
      at = @At("RETURN")
   )
   private void cubism$keepSpaceSky(ServerLevel var1, long var2, Data var4, BlockPos var5, CallbackInfo var6) {
      if (this.cubism$planetFight()) {
         this.dragonEvent.setCreateWorldFog(false);
      }
   }

   @ModifyArg(
      method = "tick",
      at = @At(
         value = "INVOKE",
         target = "Lnet/minecraft/server/level/ServerChunkCache;addRegionTicket(Lnet/minecraft/server/level/TicketType;Lnet/minecraft/world/level/ChunkPos;ILjava/lang/Object;)V"
      ),
      index = 1
   )
   private ChunkPos cubism$addArenaTicket(ChunkPos var1) {
      return this.cubism$planetFight() ? new ChunkPos(this.origin) : var1;
   }

   @ModifyArg(
      method = "tick",
      at = @At(
         value = "INVOKE",
         target = "Lnet/minecraft/server/level/ServerChunkCache;removeRegionTicket(Lnet/minecraft/server/level/TicketType;Lnet/minecraft/world/level/ChunkPos;ILjava/lang/Object;)V"
      ),
      index = 1
   )
   private ChunkPos cubism$removeArenaTicket(ChunkPos var1) {
      return this.cubism$planetFight() ? new ChunkPos(this.origin) : var1;
   }

   @ModifyArgs(
      method = "hasActiveExitPortal",
      at = @At(value = "INVOKE", target = "Lnet/minecraft/server/level/ServerLevel;getChunk(II)Lnet/minecraft/world/level/chunk/LevelChunk;")
   )
   private void cubism$scanArena(Args var1) {
      if (this.cubism$planetFight()) {
         ChunkPos var2 = new ChunkPos(this.origin);
         var1.set(0, (Integer)var1.get(0) + var2.x);
         var1.set(1, (Integer)var1.get(1) + var2.z);
      }
   }

   @WrapOperation(
      method = {"scanState", "findOrCreateDragon"},
      at = @At(value = "INVOKE", target = "Lnet/minecraft/server/level/ServerLevel;getDragons()Ljava/util/List;")
   )
   private List<? extends EnderDragon> cubism$arenaDragons(ServerLevel var1, Operation<List<? extends EnderDragon>> var2) {
      List<? extends EnderDragon> var3 = var2.call(new Object[]{var1});
      if (!this.cubism$planetFight()) {
         return var3;
      }

      SeamLayout var4 = EndPlanet.grid(var1);
      return var3.stream().filter(var1x -> var4 != null && EndPlanet.isArena(var4, var1x.blockPosition())).toList();
   }

   @WrapOperation(
      method = "updatePlayers",
      at = @At(value = "INVOKE", target = "Lnet/minecraft/server/level/ServerLevel;getPlayers(Ljava/util/function/Predicate;)Ljava/util/List;")
   )
   private List<ServerPlayer> cubism$playersInEveryHemisphere(ServerLevel var1, Predicate<Entity> var2, Operation<List<ServerPlayer>> var3) {
      SeamLayout var4 = this.cubism$planetFight() ? EndPlanet.grid(var1) : null;
      return var4 == null ? (List)var3.call(new Object[]{var1, var2}) : (List)var3.call(new Object[]{var1, (Predicate<Entity>)var1x -> {
         int var2x = var4.regionAt(var1x.getBlockX(), var1x.getBlockZ());
         return var1x.isAlive() && var2x >= 0 && var4.cubeOffset(var2x, var1x.getX(), var1x.getY(), var1x.getZ()).lengthSqr() <= 36864.0;
      }});
   }

   @Inject(method = "createNewDragon", at = @At("HEAD"))
   private void cubism$firstPillars(CallbackInfoReturnable<EnderDragon> var1) {
      if (this.cubism$planetFight()) {
         OrbitalPillars.initialize(this.level, this.origin);
      }
   }

   @Inject(method = "updateCrystalCount", at = @At("HEAD"), cancellable = true)
   private void cubism$countOrbitingCrystals(CallbackInfo var1) {
      if (this.cubism$planetFight()) {
         this.ticksSinceCrystalsScanned = 0;
         this.crystalsAlive = OrbitalPillars.crystals(this.level, this.origin).size();
         var1.cancel();
      }
   }

   @Inject(method = "onCrystalDestroyed", at = @At("HEAD"), cancellable = true)
   private void cubism$ignoreUnrelatedCrystals(EndCrystal var1, DamageSource var2, CallbackInfo var3) {
      if (this.cubism$planetFight()) {
         SeamLayout var4 = EndPlanet.grid(this.level);
         if (var4 == null || !EndPlanet.isArena(var4, var1.blockPosition())) {
            var3.cancel();
         }
      }
   }

   @Inject(method = "resetSpikeCrystals", at = @At("HEAD"), cancellable = true)
   private void cubism$resetOrbitingCrystals(CallbackInfo var1) {
      if (this.cubism$planetFight()) {
         for (EndCrystal var2 : OrbitalPillars.crystals(this.level, this.origin)) {
            var2.setBeamTarget(null);
            var2.setInvulnerable(false);
         }

         var1.cancel();
      }
   }

   @WrapOperation(
      method = "tick",
      at = @At(
         value = "INVOKE",
         target = "Lnet/minecraft/world/level/dimension/end/DragonRespawnAnimation;tick(Lnet/minecraft/server/level/ServerLevel;Lnet/minecraft/world/level/dimension/end/EndDragonFight;Ljava/util/List;ILnet/minecraft/core/BlockPos;)V"
      )
   )
   private void cubism$orbitalRespawn(
      DragonRespawnAnimation var1, ServerLevel var2, EndDragonFight var3, List<EndCrystal> var4, int var5, BlockPos var6, Operation<Void> var7
   ) {
      if (!this.cubism$planetFight()) {
         var7.call(new Object[]{var1, var2, var3, var4, var5, var6});
      } else {
         BlockPos var8 = this.origin.above(128);
         if (var1 == DragonRespawnAnimation.START) {
            var4.forEach(var1x -> var1x.setBeamTarget(var8));
            this.setRespawnStage(DragonRespawnAnimation.PREPARING_TO_SUMMON_PILLARS);
         } else if (var1 == DragonRespawnAnimation.PREPARING_TO_SUMMON_PILLARS) {
            if (var5 >= 100) {
               this.setRespawnStage(DragonRespawnAnimation.SUMMONING_PILLARS);
            } else if (var5 % 20 == 0) {
               var2.levelEvent(3001, var8, 0);
            }
         } else if (var1 == DragonRespawnAnimation.SUMMONING_PILLARS) {
            OrbitalPillars.rebuild(var2, this.origin);
            this.setRespawnStage(DragonRespawnAnimation.SUMMONING_DRAGON);
         } else if (var1 != DragonRespawnAnimation.SUMMONING_DRAGON || var5 >= 100) {
            var7.call(new Object[]{var1, var2, var3, var4, var5, var6});
         } else if (var5 % 20 == 0) {
            var2.levelEvent(3001, var8, 0);
         }
      }
   }

   @ModifyArg(
      method = "spawnNewGateway()V",
      at = @At(value = "INVOKE", target = "Lnet/minecraft/world/level/dimension/end/EndDragonFight;spawnNewGateway(Lnet/minecraft/core/BlockPos;)V")
   )
   private BlockPos cubism$gatewayOnPlanet(BlockPos var1) {
      SeamLayout var2 = this.cubism$planetFight() ? EndPlanet.grid(this.level) : null;
      if (var2 == null) {
         return var1;
      }

      double var3 = Math.max(16, var2.radius - 12) / 96.0;
      return this.origin.offset((int)Math.round(var1.getX() * var3), var1.getY(), (int)Math.round(var1.getZ() * var3));
   }
}
