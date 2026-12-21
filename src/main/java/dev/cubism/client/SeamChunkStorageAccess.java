package dev.cubism.client;

import net.minecraft.world.level.chunk.LevelChunk;
import org.jspecify.annotations.Nullable;

public interface SeamChunkStorageAccess {
   @Nullable LevelChunk cubism$detachIfSeam(int var1, int var2, int var3, int var4);

   void cubism$attach(LevelChunk var1);

   int cubism$slotCount();
}
