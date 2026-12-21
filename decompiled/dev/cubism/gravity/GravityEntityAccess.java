package dev.cubism.gravity;

import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

public interface GravityEntityAccess {
   @Nullable Vec3 cubism$edgePull();

   int cubism$spaceFace();

   void cubism$setSpaceFace(int var1);
}
