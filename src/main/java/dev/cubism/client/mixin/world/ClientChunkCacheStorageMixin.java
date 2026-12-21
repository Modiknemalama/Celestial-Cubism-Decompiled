package dev.cubism.client.mixin.world;

import dev.cubism.client.SeamChunkStorageAccess;
import dev.cubism.client.SeamClient;
import java.util.concurrent.atomic.AtomicReferenceArray;
import net.minecraft.world.level.chunk.LevelChunk;
import org.jspecify.annotations.Nullable;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;

@Mixin(targets = "net.minecraft.client.multiplayer.ClientChunkCache$Storage")
public abstract class ClientChunkCacheStorageMixin implements SeamChunkStorageAccess {
   @Shadow
   @Final
   private AtomicReferenceArray<@Nullable LevelChunk> chunks;
   @Shadow
   private int chunkCount;

   @Shadow
   private int getIndex(int var1, int var2) {
      throw new AssertionError();
   }

   @Shadow
   private void replace(int var1, @Nullable LevelChunk var2) {
      throw new AssertionError();
   }

   @Override
   public @Nullable LevelChunk cubism$detachIfSeam(int var1, int var2, int var3, int var4) {
      LevelChunk var5 = this.chunks.get(var1);
      if (var5 == null || !SeamClient.isSeamChunk(var5.getPos().x, var5.getPos().z, var2, var3, var4)) {
         return null;
      } else if (this.chunks.compareAndSet(var1, var5, null)) {
         this.chunkCount--;
         return var5;
      } else {
         return null;
      }
   }

   @Override
   public void cubism$attach(LevelChunk var1) {
      this.replace(this.getIndex(var1.getPos().x, var1.getPos().z), var1);
   }

   @Override
   public int cubism$slotCount() {
      return this.chunks.length();
   }
}
