package dev.cubism.client.mixin.world;

import dev.cubism.client.SeamChunkStorageAccess;
import dev.cubism.client.SeamClient;
import dev.cubism.client.debug.LoadTraceClient;
import dev.cubism.client.render.SeamTerrainRenderer;
import dev.cubism.cube.SeamLayout;
import it.unimi.dsi.fastutil.HashCommon;
import java.lang.invoke.MethodHandles;
import java.util.Iterator;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.Consumer;
import net.minecraft.client.multiplayer.ClientChunkCache;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.protocol.game.ClientboundLevelChunkPacketData.BlockEntityTagOutput;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.level.chunk.status.ChunkStatus;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.level.ChunkEvent.Load;
import net.neoforged.neoforge.event.level.ChunkEvent.Unload;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(ClientChunkCache.class)
public abstract class ClientChunkCacheMixin {
   @Shadow
   @Final
   ClientLevel level;
   @Unique
   private final Map<Long, LevelChunk> seamChunks = new ConcurrentHashMap<>();
   @Unique
   private volatile int centerX;
   @Unique
   private volatile int centerZ;
   @Unique
   private volatile int storageRadius;

   @Unique
   private static Long cubism$key(long var0) {
      return HashCommon.mix(var0);
   }

   @Inject(method = "<init>", at = @At("TAIL"))
   private void cubism$initRange(ClientLevel var1, int var2, CallbackInfo var3) {
      this.storageRadius = Math.max(2, var2) + 3;
      SeamClient.serverViewRadius = var2;
   }

   @Inject(method = "updateViewRadius", at = @At("HEAD"))
   private void cubism$detachOnResize(int var1, CallbackInfo var2) {
      int var3 = Math.max(2, var1) + 3;
      if (var3 < this.storageRadius && SeamClient.layout != null) {
         this.cubism$detach(this.cubism$storage(), this.centerX, this.centerZ, var3);
      }
   }

   @Inject(method = "updateViewRadius", at = @At("TAIL"))
   private void cubism$updateRadius(int var1, CallbackInfo var2) {
      this.storageRadius = Math.max(2, var1) + 3;
      SeamClient.serverViewRadius = var1;
      if (SeamClient.layout != null && !this.seamChunks.isEmpty()) {
         this.cubism$attach(this.cubism$storage());
      }
   }

   @Inject(method = "updateViewCenter", at = @At("HEAD"))
   private void cubism$moveChunksOnRecenter(int var1, int var2, CallbackInfo var3) {
      this.centerX = var1;
      this.centerZ = var2;
      SeamClient.viewCenterX = var1;
      SeamClient.viewCenterZ = var2;
      SeamLayout var4 = SeamLayout.at(this.level, (var1 << 4) + 8, (var2 << 4) + 8);
      if (var4 != SeamClient.layout) {
         SeamTerrainRenderer.clear();
         SeamClient.layout = var4;
         this.seamChunks.values().forEach(var0 -> SeamTerrainRenderer.loaded(var0.getPos()));
      }

      if (var4 != null) {
         SeamChunkStorageAccess var5 = this.cubism$storage();
         this.cubism$detach(var5, var1, var2, this.storageRadius);
         this.cubism$attach(var5);
      }
   }

   @Unique
   private void cubism$detach(SeamChunkStorageAccess var1, int var2, int var3, int var4) {
      for (int var5 = 0; var5 < var1.cubism$slotCount(); var5++) {
         LevelChunk var6 = var1.cubism$detachIfSeam(var5, var2, var3, var4);
         if (var6 != null) {
            LoadTraceClient.count("chunk.toSeam");
            this.seamChunks.put(cubism$key(var6.getPos().toLong()), var6);
            SeamTerrainRenderer.loaded(var6.getPos());
         }
      }
   }

   @Unique
   private void cubism$attach(SeamChunkStorageAccess var1) {
      Iterator var2 = this.seamChunks.values().iterator();

      while (var2.hasNext()) {
         LevelChunk var3 = (LevelChunk)var2.next();
         ChunkPos var4 = var3.getPos();
         if (!this.cubism$isSeamChunk(var4.x, var4.z)) {
            var2.remove();
            LoadTraceClient.count("chunk.toVanilla");
            SeamTerrainRenderer.unloaded(var4);
            var1.cubism$attach(var3);
            this.level.onChunkLoaded(var4);
         }
      }
   }

   @Unique
   private SeamChunkStorageAccess cubism$storage() {
      try {
         Class var1 = Class.forName("net.minecraft.client.multiplayer.ClientChunkCache$Storage");
         return (SeamChunkStorageAccess)MethodHandles.lookup()
            .findGetter(ClientChunkCache.class, "storage", var1)
            .invoke((ClientChunkCache)((ClientChunkCache)(Object)this));
      } catch (Throwable var2) {
         throw new IllegalStateException("Could not read the client chunk storage", var2);
      }
   }

   @Unique
   private boolean cubism$isSeamChunk(int var1, int var2) {
      return SeamClient.isSeamChunk(var1, var2, this.centerX, this.centerZ, this.storageRadius);
   }

   @Inject(method = "replaceWithPacketData", at = @At("HEAD"), cancellable = true)
   private void cubism$storeSeamChunk(
      int var1, int var2, FriendlyByteBuf var3, CompoundTag var4, Consumer<BlockEntityTagOutput> var5, CallbackInfoReturnable<LevelChunk> var6
   ) {
      if (this.cubism$isSeamChunk(var1, var2)) {
         ChunkPos var7 = new ChunkPos(var1, var2);
         LoadTraceClient.count("packet.seamStore");
         LevelChunk var8 = this.seamChunks.get(cubism$key(var7.toLong()));
         if (var8 == null) {
            var8 = new LevelChunk(this.level, var7);
         }

         var8.replaceWithPacketData(var3, var4, var5);
         this.seamChunks.put(cubism$key(var7.toLong()), var8);
         this.level.onChunkLoaded(var7);
         NeoForge.EVENT_BUS.post(new Load(var8, false));
         SeamTerrainRenderer.loaded(var7);
         SeamTerrainRenderer.markAcrossSeamsDirty(this.level, var7);
         var6.setReturnValue(var8);
      }
   }

   @Inject(method = "replaceWithPacketData", at = @At("RETURN"))
   private void cubism$remeshAcrossSeams(
      int var1, int var2, FriendlyByteBuf var3, CompoundTag var4, Consumer<BlockEntityTagOutput> var5, CallbackInfoReturnable<LevelChunk> var6
   ) {
      SeamTerrainRenderer.markAcrossSeamsDirty(this.level, new ChunkPos(var1, var2));
   }

   @Inject(method = "replaceBiomes", at = @At("HEAD"), cancellable = true)
   private void cubism$replaceSeamBiomes(int var1, int var2, FriendlyByteBuf var3, CallbackInfo var4) {
      if (this.cubism$isSeamChunk(var1, var2)) {
         LevelChunk var5 = this.seamChunks.get(cubism$key(ChunkPos.asLong(var1, var2)));
         if (var5 != null) {
            var5.replaceBiomes(var3);
         }

         var4.cancel();
      }
   }

   @Inject(
      method = "getChunk(IILnet/minecraft/world/level/chunk/status/ChunkStatus;Z)Lnet/minecraft/world/level/chunk/LevelChunk;",
      at = @At("HEAD"),
      cancellable = true
   )
   private void cubism$getSeamChunk(int var1, int var2, ChunkStatus var3, boolean var4, CallbackInfoReturnable<LevelChunk> var5) {
      if (this.cubism$isSeamChunk(var1, var2)) {
         LevelChunk var6 = this.seamChunks.get(cubism$key(ChunkPos.asLong(var1, var2)));
         if (var6 != null) {
            var5.setReturnValue(var6);
         }
      }
   }

   @Inject(method = "drop", at = @At("HEAD"))
   private void cubism$dropSeamChunk(ChunkPos var1, CallbackInfo var2) {
      LevelChunk var3 = this.seamChunks.remove(cubism$key(var1.toLong()));
      LoadTraceClient.count(var3 != null ? "drop.seamStore" : "drop.vanillaStore");
      if (var3 != null) {
         NeoForge.EVENT_BUS.post(new Unload(var3));
         this.level.unload(var3);
         SeamTerrainRenderer.unloaded(var1);
      }
   }
}
