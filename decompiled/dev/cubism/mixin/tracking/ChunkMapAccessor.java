package dev.cubism.mixin.tracking;

import it.unimi.dsi.fastutil.longs.Long2ObjectLinkedOpenHashMap;
import it.unimi.dsi.fastutil.longs.LongSet;
import java.util.Queue;
import net.minecraft.server.level.ChunkHolder;
import net.minecraft.server.level.ChunkMap;
import org.jspecify.annotations.Nullable;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;
import org.spongepowered.asm.mixin.gen.Invoker;

@Mixin(ChunkMap.class)
public interface ChunkMapAccessor {
   @Invoker("getUpdatingChunkIfPresent")
   @Nullable ChunkHolder cubism$updatingChunk(long var1);

   @Accessor("visibleChunkMap")
   Long2ObjectLinkedOpenHashMap<ChunkHolder> cubism$visibleChunkMap();

   @Accessor("pendingUnloads")
   Long2ObjectLinkedOpenHashMap<ChunkHolder> cubism$pendingUnloads();

   @Accessor("unloadQueue")
   Queue<Runnable> cubism$unloadQueue();

   @Accessor("toDrop")
   LongSet cubism$toDrop();
}
