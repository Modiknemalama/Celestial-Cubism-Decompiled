package dev.cubism.mixin.entity;

import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

@Mixin(Entity.class)
public interface EntityAccessor {
   @Accessor("position")
   void cubism$setPositionField(Vec3 var1);

   @Accessor("bb")
   void cubism$setBoundingBoxField(AABB var1);

   @Accessor("deltaMovement")
   void cubism$setDeltaMovementField(Vec3 var1);
}
