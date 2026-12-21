package dev.cubism.seam;

import dev.cubism.CubismMod;
import dev.cubism.cube.SeamLayout;
import dev.cubism.mixin.tracking.ChunkMapAccessor;
import it.unimi.dsi.fastutil.longs.Long2ObjectLinkedOpenHashMap;
import it.unimi.dsi.fastutil.longs.LongOpenHashSet;
import it.unimi.dsi.fastutil.longs.LongSet;
import java.util.function.Consumer;
import net.minecraft.server.level.ChunkHolder;
import net.minecraft.server.level.ChunkLevel;
import net.minecraft.server.level.ChunkTrackingView;
import net.minecraft.server.level.DistanceManager;
import net.minecraft.server.level.FullChunkStatus;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.level.ChunkTrackingView.Positioned;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.chunk.status.ChunkStatus;

public record SeamTrackingView(
   Positioned base, int regionMinX, int regionMaxX, int regionMinZ, int regionMaxZ, LongSet seamChunks, LongSet nearSeamChunks, LongSet simulatedSeamChunks
) implements ChunkTrackingView {
   public static final int REFRESH_TICKS = 20;

   public void addTickets(ServerLevel var1, ServerPlayer var2) {
      if (!this.nearSeamChunks.isEmpty() || !this.seamChunks.isEmpty() || !this.simulatedSeamChunks.isEmpty()) {
         DistanceManager var3 = var1.getChunkSource().chunkMap.getDistanceManager();
         int var4 = ChunkLevel.byStatus(FullChunkStatus.BLOCK_TICKING);

         for (long var5 : this.nearSeamChunks) {
            ChunkPos var8 = new ChunkPos(var5);
            var3.addTicket(CubismMod.SEAM_TICKET, var8, var4, var8);
         }

         LongSet var12 = this.seamChunks;
         int var6 = this.loadedRings(var1);
         SeamLayout var13 = SeamLayout.of(var2);
         if (var6 < this.base.viewDistance() && var13 != null) {
            var12 = new LongOpenHashSet();
            var13.collectNeighborChunks(var2.getBlockX(), var2.getBlockY(), var2.getBlockZ(), var6 + 1, (LongSet)var12);
         }

         for (long var14 : this.seamChunks) {
            if (!this.nearSeamChunks.contains(var14) && var12.contains(var14)) {
               ChunkPos var11 = new ChunkPos(var14);
               var3.addTicket(CubismMod.SEAM_TICKET, var11, var4, var11);
            }
         }

         for (long var15 : this.simulatedSeamChunks) {
            if (var12.contains(var15)) {
               ChunkPos var17 = new ChunkPos(var15);
               var1.getChunkSource().addRegionTicket(CubismMod.SEAM_SIMULATION_TICKET, var17, 2, var17);
            }
         }
      }
   }

   private int loadedRings(ServerLevel var1) {
      Long2ObjectLinkedOpenHashMap var2 = ((ChunkMapAccessor)var1.getChunkSource().chunkMap).cubism$visibleChunkMap();
      int var3 = this.base.viewDistance();
      ChunkPos var4 = this.base.center();
      int[] var5 = new int[var3 + 1];
      int[] var6 = new int[var3 + 1];
      this.base.forEach(var6x -> {
         int var7x = Math.max(Math.abs(var6x.x - var4.x), Math.abs(var6x.z - var4.z));
         if (var7x <= var3 && this.inBase(var6x.x, var6x.z, true)) {
            var5[var7x]++;
            ChunkHolder var8 = (ChunkHolder)var2.get(var6x.toLong());
            if (var8 != null && var8.getLatestStatus() == ChunkStatus.FULL) {
               var6[var7x]++;
            }
         }
      });

      for (int var7 = 0; var7 <= var3; var7++) {
         if (var6[var7] * 10 < var5[var7] * 9) {
            return var7 - 1;
         }
      }

      return var3;
   }

   public static void refreshTickets(ServerLevel var0) {
      for (ServerPlayer var1 : var0.players()) {
         ChunkTrackingView var4;
         if ((var4 = var1.getChunkTrackingView()) instanceof SeamTrackingView) {
            SeamTrackingView var3 = (SeamTrackingView)var4;
            var3.addTickets(var0, var1);
         }
      }
   }

   public boolean contains(int var1, int var2, boolean var3) {
      return this.inBase(var1, var2, var3) || this.seamChunks.contains(ChunkPos.asLong(var1, var2));
   }

   private boolean inBase(int var1, int var2, boolean var3) {
      return var1 >= this.regionMinX && var1 < this.regionMaxX && var2 >= this.regionMinZ && var2 < this.regionMaxZ && this.base.contains(var1, var2, var3);
   }

   public void forEach(Consumer<ChunkPos> var1) {
      this.base.forEach(var2x -> {
         if (this.inBase(var2x.x, var2x.z, true)) {
            var1.accept(var2x);
         }
      });

      for (long var2 : this.seamChunks) {
         ChunkPos var5 = new ChunkPos(var2);
         if (!this.inBase(var5.x, var5.z, true)) {
            var1.accept(var5);
         }
      }
   }

   public static void difference(ChunkTrackingView var0, ChunkTrackingView var1, Consumer<ChunkPos> var2, Consumer<ChunkPos> var3) {
      var0.forEach(var2x -> {
         if (!var1.contains(var2x)) {
            var3.accept(var2x);
         }
      });
      var1.forEach(var2x -> {
         if (!var0.contains(var2x)) {
            var2.accept(var2x);
         }
      });
   }
}
