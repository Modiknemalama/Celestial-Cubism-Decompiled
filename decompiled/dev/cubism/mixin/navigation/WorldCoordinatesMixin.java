package dev.cubism.mixin.navigation;

import dev.cubism.cube.SeamLayout;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.arguments.coordinates.Coordinates;
import net.minecraft.commands.arguments.coordinates.WorldCoordinate;
import net.minecraft.commands.arguments.coordinates.WorldCoordinates;
import net.minecraft.core.BlockPos;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(WorldCoordinates.class)
public abstract class WorldCoordinatesMixin {
   @Shadow
   @Final
   private WorldCoordinate x;
   @Shadow
   @Final
   private WorldCoordinate y;
   @Shadow
   @Final
   private WorldCoordinate z;

   public BlockPos getBlockPos(CommandSourceStack var1) {
      if (!this.x.isRelative() || !this.y.isRelative() || !this.z.isRelative()) {
         SeamLayout var2 = SeamLayout.of(var1.getLevel());
         Vec3 var3 = var2 == null ? null : var2.storageToCube(var1.getPosition());
         if (var3 != null) {
            return BlockPos.containing(
               var2.cubeToStorage(
                  Mth.floor(this.x.get(Mth.floor(var3.x))) + 0.5,
                  Mth.floor(this.y.get(Mth.floor(var3.y))) + 0.5,
                  Mth.floor(this.z.get(Mth.floor(var3.z))) + 0.5
               )
            );
         }
      }

      return BlockPos.containing(((Coordinates)this).getPosition(var1));
   }

   @Inject(method = "getPosition", at = @At("HEAD"), cancellable = true)
   private void cubism$cubeCoordinates(CommandSourceStack var1, CallbackInfoReturnable<Vec3> var2) {
      if (!this.x.isRelative() || !this.y.isRelative() || !this.z.isRelative()) {
         SeamLayout var3 = SeamLayout.of(var1.getLevel());
         Vec3 var4 = var3 == null ? null : var3.storageToCube(var1.getPosition());
         if (var4 != null) {
            var2.setReturnValue(var3.cubeToStorage(this.x.get(var4.x), this.y.get(var4.y), this.z.get(var4.z)));
         }
      }
   }
}
