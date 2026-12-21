package dev.cubism.worldgen;

import dev.cubism.cube.SeamLayout;
import dev.cubism.mixin.tracking.ChunkMapAccessor;
import it.unimi.dsi.fastutil.longs.LongArrayList;
import java.util.ArrayDeque;
import java.util.Arrays;
import java.util.Comparator;
import java.util.Deque;
import net.minecraft.Util;
import net.minecraft.core.Direction;
import net.minecraft.core.Vec3i;
import net.minecraft.server.level.ChunkHolder;
import net.minecraft.server.level.ChunkLevel;
import net.minecraft.server.level.DistanceManager;
import net.minecraft.server.level.FullChunkStatus;
import net.minecraft.server.level.ServerChunkCache;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.TicketType;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.chunk.status.ChunkStatus;
import org.jspecify.annotations.Nullable;

public final class CubePregen {
   private static final TicketType<ChunkPos> TICKET = TicketType.create("cubism_pregen", Comparator.comparingLong(ChunkPos::toLong));
   private static final int TICKET_LEVEL = ChunkLevel.byStatus(FullChunkStatus.BLOCK_TICKING);
   private static final int IN_FLIGHT = 96;
   private static volatile CubePregen.@Nullable Progress progress;
   private final ServerLevel level;
   private final long[] order;
   private int next;
   private final Deque<ChunkPos> inFlight = new ArrayDeque<>();
   private boolean written;
   private int ready;
   public static volatile boolean unsyncedWrites;
   public static final int MAX_DIAMETER_CHUNKS = 128;
   public static final int SPAWN_FACE_MARGIN = 4;

   private CubePregen(ServerLevel var1, long[] var2) {
      this.level = var1;
      this.order = var2;
   }

   public static boolean supports(CubeSettings var0) {
      return var0.diameterChunks() <= 128;
   }

   public static CubePregen.Progress track(ServerLevel var0, SeamLayout var1, CubeSettings var2) {
      CubePregen.Progress var3 = new CubePregen.Progress(var0, var1, var2);
      progress = var3;
      return var3;
   }

   public static void stopTracking() {
      progress = null;
   }

   public static CubePregen.@Nullable Progress progress() {
      return progress;
   }

   public static @Nullable CubePregen start(ServerLevel var0, SeamLayout var1, CubeSettings var2, ChunkPos var3) {
      return var2.pregen() != CubeSettings.Pregen.OFF && supports(var2)
         ? new CubePregen(var0, columns(var1, var2.pregen(), var1.faceIndexAt(var3.getMiddleBlockX())))
         : null;
   }

   public static int count(CubeSettings var0) {
      if (var0.pregen() != CubeSettings.Pregen.OFF && supports(var0)) {
         SeamLayout var1 = SeamLayout.of(var0);
         int var2 = var0.spawnFaceIndex();
         return columns(var1, var0.pregen(), var2).length;
      } else {
         return 0;
      }
   }

   public static Vec3i[] viewAxes(Direction var0) {
      Vec3i var1 = var0.getNormal();
      Vec3i var2 = Arrays.stream(Direction.values())
         .<Vec3i>map(Direction::getNormal)
         .filter(var1x -> var1x.getX() * var1.getX() + var1x.getY() * var1.getY() + var1x.getZ() * var1.getZ() == 0)
         .findFirst()
         .orElseThrow();
      return new Vec3i[]{var2, var2.cross(var1)};
   }

   private static long[] columns(SeamLayout var0, CubeSettings.Pregen var1, int var2) {
      int var3 = var0.spacing / 16;
      int[] var4 = new int[3];
      Vec3i var5 = SeamLayout.FACES[var2].getNormal();
      Vec3i[] var6 = viewAxes(SeamLayout.FACES[var2]);
      int var7 = var0.radius;
      int var8 = var7 - 64;
      LongArrayList var9 = new LongArrayList();
      LongArrayList var10 = new LongArrayList();

      for (int var11 = 0; var11 < SeamLayout.FACES.length; var11++) {
         int var12 = Math.floorDiv(var0.offsetX(var11) - var0.spacing / 2, 16);
         int var13 = Math.floorDiv(-var0.spacing / 2, 16);

         for (int var14 = 0; var14 < var3; var14++) {
            for (int var15 = 0; var15 < var3; var15++) {
               int var16 = var12 + var14;
               int var17 = var13 + var15;
               double[] var18 = surfacePoint(var0, var11, var16 * 16 + 8, var17 * 16 + 8, var4);
               double var19 = dot(var18, var5);
               if (var1 != CubeSettings.Pregen.SPAWN_FACE || !(var19 < var8)) {
                  long var21;
                  if (var19 >= var8) {
                     var0.toCube(var11, var16 * 16 + 8, var0.centerY + var7, var17 * 16 + 8, var4);
                     double[] var23 = new double[]{var4[0], var4[1] - var0.centerY, var4[2]};
                     double var24 = dot(var23, var5);
                     double var26 = dot(var23, var6[0]);
                     double var28 = dot(var23, var6[1]);
                     var26 += Math.abs(var26) >= var7 ? Math.signum(var26) * (var7 - var24) : 0.0;
                     var28 += Math.abs(var28) >= var7 ? Math.signum(var28) * (var7 - var24) : 0.0;
                     var21 = spiral(0, Math.floorDiv((int)Math.round(var26), 16), Math.floorDiv((int)Math.round(-var28), 16));
                  } else {
                     int var33 = var11 == var2 ? 0 : (SeamLayout.FACES[var11] == SeamLayout.FACES[var2].getOpposite() ? 2 : 1);
                     var21 = spiral(1 + var33 * SeamLayout.FACES.length + var11, var14 - var3 / 2, var15 - var3 / 2);
                  }

                  var9.add(ChunkPos.asLong(var16, var17));
                  var10.add(var21);
               }
            }
         }
      }

      Integer[] var30 = new Integer[var9.size()];
      Arrays.setAll(var30, var0x -> var0x);
      Arrays.sort(var30, Comparator.comparingLong(var10::getLong));
      long[] var31 = new long[var30.length];

      for (int var32 = 0; var32 < var30.length; var32++) {
         var31[var32] = var9.getLong(var30[var32]);
      }

      return var31;
   }

   private static double[] surfacePoint(SeamLayout var0, int var1, int var2, int var3, int[] var4) {
      int var5 = var0.radius;
      int var6 = Math.clamp(var2 - var0.offsetX(var1), -var5, var5);
      int var7 = Math.clamp(var3, -var5, var5);
      var0.toCube(var1, var0.offsetX(var1) + var6, var0.centerY + var5, var7, var4);
      return new double[]{var4[0], var4[1] - var0.centerY, var4[2]};
   }

   private static double dot(double[] var0, Vec3i var1) {
      return var0[0] * var1.getX() + var0[1] * var1.getY() + var0[2] * var1.getZ();
   }

   private static long spiral(int var0, int var1, int var2) {
      int var3 = 2 * var1 + 1;
      int var4 = 2 * var2 + 1;
      long var5 = Math.max(Math.abs(var3), Math.abs(var4));
      double var7 = Math.atan2(var3, -var4);
      long var9 = Math.round((var7 < 0.0 ? var7 + (Math.PI * 2) : var7) / (Math.PI * 2) * 1048575.0);
      return (long)var0 << 40 | var5 << 20 | var9;
   }

   public int total() {
      return this.order.length;
   }

   public int ready() {
      return this.ready;
   }

   public String describe() {
      return "pregen ready=" + this.ready + "/" + this.order.length + " ticketed=" + this.next + " inFlight=" + this.inFlight.size();
   }

   public boolean tick() {
      if (this.written) {
         return true;
      }

      ServerChunkCache var1 = this.level.getChunkSource();
      ChunkMapAccessor var2 = (ChunkMapAccessor)var1.chunkMap;
      DistanceManager var3 = var1.chunkMap.getDistanceManager();
      this.inFlight.removeIf(var3x -> {
         ChunkHolder var4x = var2.cubism$updatingChunk(var3x.toLong());
         if (var4x != null && var4x.getTickingChunk() != null) {
            var3.removeTicket(TICKET, var3x, TICKET_LEVEL, var3x);
            CubePregen.Progress var5 = progress;
            if (var5 != null) {
               var5.markFull(var3x);
            }

            this.ready++;
            return true;
         } else {
            return false;
         }
      });

      while (this.inFlight.size() < 96 && this.next < this.order.length) {
         ChunkPos var4 = new ChunkPos(this.order[this.next++]);
         var3.addTicket(TICKET, var4, TICKET_LEVEL, var4);
         this.inFlight.add(var4);
      }

      var1.tick(() -> true, false);
      if (this.inFlight.isEmpty()
         && this.next >= this.order.length
         && var2.cubism$pendingUnloads().isEmpty()
         && var2.cubism$unloadQueue().isEmpty()
         && var2.cubism$toDrop().isEmpty()) {
         var1.save(true);
         this.written = true;
         return true;
      } else {
         return false;
      }
   }

   public static final class Progress {
      private final ServerLevel level;
      public final SeamLayout layout;
      public final CubeSettings settings;
      public final int side;
      private final byte[][] status;
      public volatile int pregenDone;
      public volatile int pregenTotal;
      public volatile boolean pregenFinished;
      private long lastPoll;
      private static final long POLL_INTERVAL_MS = 100L;

      private Progress(ServerLevel var1, SeamLayout var2, CubeSettings var3) {
         this.level = var1;
         this.layout = var2;
         this.settings = var3;
         this.side = var2.spacing / 16;
         this.status = new byte[SeamLayout.FACES.length][this.side * this.side];
      }

      public void poll() {
         long var1 = Util.getMillis();
         if (var1 - this.lastPoll >= 100L) {
            this.lastPoll = var1;
            ServerChunkCache var3 = this.level.getChunkSource();
            int var4 = Math.floorDiv(-this.layout.spacing / 2, 16);

            for (int var5 = 0; var5 < this.status.length; var5++) {
               int var6 = Math.floorDiv(this.layout.offsetX(var5) - this.layout.spacing / 2, 16);
               byte[] var7 = this.status[var5];

               for (int var8 = 0; var8 < this.side; var8++) {
                  for (int var9 = 0; var9 < this.side; var9++) {
                     ChunkHolder var10 = var3.chunkMap.getVisibleChunkIfPresent(ChunkPos.asLong(var6 + var8, var4 + var9));
                     ChunkStatus var11 = var10 == null ? null : var10.getLatestStatus();
                     if (var11 != null) {
                        int var12 = var8 * this.side + var9;
                        var7[var12] = (byte)Math.max(var7[var12], var11.getIndex() + 1);
                     }
                  }
               }
            }
         }
      }

      void markFull(ChunkPos var1) {
         int var2 = this.layout.faceIndexAt(var1.getMiddleBlockX());
         int var3 = var1.x - Math.floorDiv(this.layout.offsetX(var2) - this.layout.spacing / 2, 16);
         int var4 = var1.z - Math.floorDiv(-this.layout.spacing / 2, 16);
         if (var3 >= 0 && var4 >= 0 && var3 < this.side && var4 < this.side) {
            this.status[var2][var3 * this.side + var4] = (byte)(ChunkStatus.FULL.getIndex() + 1);
         }
      }

      public @Nullable ChunkStatus get(int var1, int var2, int var3) {
         if (var2 >= 0 && var3 >= 0 && var2 < this.side && var3 < this.side) {
            byte var4 = this.status[var1][var2 * this.side + var3];
            return var4 == 0 ? null : (ChunkStatus)ChunkStatus.getStatusList().get(var4 - 1);
         } else {
            return null;
         }
      }
   }
}
