package dev.cubism.mixin.entity;

import dev.cubism.cube.SeamLayout;
import dev.cubism.seam.SeamInteraction;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.ExperienceOrb;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

@Mixin(ExperienceOrb.class)
public abstract class ExperienceOrbMixin extends Entity {
   protected ExperienceOrbMixin(EntityType<?> var1, Level var2) {
      super(var1, var2);
   }

   @ModifyVariable(method = "tick", at = @At("STORE"), ordinal = 0)
   private Vec3 cubism$pullAcrossSeam(Vec3 var1) {
      SeamLayout var2 = SeamLayout.of(this);
      if (var2 == null) {
         return var1;
      }

      Vec3 var3 = SeamInteraction.intoRegionOf(var2, this.position().add(var1), this.getX(), this.getZ());
      return var3.subtract(this.position());
   }
}
