package dev.cubism.worldgen.structure;

import net.minecraft.world.level.levelgen.structure.BoundingBox;
import org.jspecify.annotations.Nullable;

public interface StartClip {
   @Nullable BoundingBox cubism$clip();

   void cubism$setClip(@Nullable BoundingBox var1);
}
