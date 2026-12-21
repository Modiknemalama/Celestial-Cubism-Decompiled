package dev.cubism.mixin.tracking;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import dev.cubism.cube.SeamLayout;
import dev.cubism.end.EndPlanet;
import dev.cubism.end.OrbitalPillars;
import dev.cubism.seam.SeamInteraction;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.boss.enderdragon.EnderDragon;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(targets = "net.minecraft.server.level.ChunkMap$TrackedEntity")
public abstract class ChunkMapTrackedEntityMixin {
   @Shadow
   @Final
   private Entity entity;

   @ModifyExpressionValue(method = "updatePlayer", at = @At(value = "INVOKE", target = "Ljava/lang/Math;min(II)I"))
   private int cubism$trackPillarsAcrossTheArena(int var1) {
      if (!(this.entity instanceof EnderDragon) && !OrbitalPillars.isOrbital(this.entity)) {
         return var1;
      }

      SeamLayout var2 = SeamLayout.of(this.entity);
      return var2 != null && EndPlanet.isFightEntity(var2, this.entity) ? Math.max(288, var1) : var1;
   }

   @ModifyExpressionValue(
      method = "updatePlayer",
      at = @At(value = "INVOKE", target = "Lnet/minecraft/server/level/ServerPlayer;position()Lnet/minecraft/world/phys/Vec3;")
   )
   private Vec3 cubism$playerInEntityFrame(Vec3 var1) {
      SeamLayout var2 = SeamLayout.of(this.entity);
      if (var2 == null) {
         return var1;
      }

      int var3 = SeamInteraction.regionFace(var2, var1.x, var1.z);
      int var4 = SeamInteraction.regionFace(var2, this.entity.getX(), this.entity.getZ());
      return var3 >= 0 && var4 >= 0 && var3 != var4 ? SeamInteraction.move(var2.motion(var3, var4), var1) : var1;
   }
}
