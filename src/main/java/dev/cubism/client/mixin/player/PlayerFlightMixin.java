package dev.cubism.client.mixin.player;

import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import dev.cubism.client.CubeFlight;
import dev.cubism.cube.CelestialPose;
import dev.cubism.cube.CelestialTravel;
import dev.cubism.cube.SeamLayout;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.Constant;
import org.spongepowered.asm.mixin.injection.ModifyConstant;

@Mixin(Player.class)
public abstract class PlayerFlightMixin {
   @ModifyConstant(method = "travel", constant = @Constant(doubleValue = 0.6))
   private double cubism$keepVerticalMomentum(double var1) {
      return var1 + (1.0 - var1) * CelestialTravel.coastingWeight((Player)(Object)this);
   }

   @WrapMethod(method = "travel")
   private void cubism$travelInAirFrame(Vec3 var1, Operation<Void> var2) {
      PlayerFlightMixin var4 = this;
      if ((Object)this instanceof LocalPlayer) {
         LocalPlayer var3 = (LocalPlayer)(Object)var4;
         SeamLayout var5 = CelestialTravel.coasts(var3) ? SeamLayout.of(var3) : null;
         if (var5 == null) {
            cubism$vanillaTravel(var3, var1, var2);
         } else {
            long var6 = var3.level().getGameTime();
            CelestialPose var8 = var5.pose(var6);
            CelestialPose var9 = var5.pose(var6 + 1L);
            Vec3 var10 = var5.cubeOffset(SeamLayout.SPACE, var3.getX(), var3.getY(), var3.getZ());
            Vec3 var11 = var3.getDeltaMovement();
            Vec3 var12 = var8.toSpace(var10).add(var8.toSpaceVelocity(var10, var11));
            Vec3 var13 = var9.toLocal(var12).subtract(var10).subtract(var11);
            var3.setDeltaMovement(var11.add(var13));
            cubism$vanillaTravel(var3, var1, var2);
            if (!var3.horizontalCollision && !var3.verticalCollision) {
               Vec3 var14 = var5.cubeOffset(SeamLayout.SPACE, var3.getX(), var3.getY(), var3.getZ());
               Vec3 var15 = var3.getDeltaMovement().subtract(var13);
               var3.setDeltaMovement(var9.toLocalVelocity(var14, var8.toSpaceVelocity(var10, var15)));
            }
         }
      } else {
         var2.call(new Object[]{var1});
      }
   }

   @Unique
   private static void cubism$vanillaTravel(LocalPlayer var0, Vec3 var1, Operation<Void> var2) {
      if (!CubeFlight.enterFrame(var0)) {
         var2.call(new Object[]{var1});
      } else {
         try {
            var2.call(new Object[]{var1});
         } finally {
            CubeFlight.leaveFrame(var0);
         }
      }
   }
}
