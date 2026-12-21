package dev.cubism.debug;

import dev.cubism.mixin.tracking.ChunkMapAccessor;
import dev.cubism.seam.SeamTrackingView;
import it.unimi.dsi.fastutil.longs.Long2ObjectLinkedOpenHashMap;
import java.io.IOException;
import java.io.PrintWriter;
import java.lang.management.GarbageCollectorMXBean;
import java.lang.management.ManagementFactory;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Locale;
import java.util.concurrent.atomic.AtomicInteger;
import net.minecraft.Util;
import net.minecraft.server.level.ChunkHolder;
import net.minecraft.server.level.ChunkTrackingView;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.chunk.status.ChunkStatus;
import net.neoforged.fml.loading.FMLPaths;
import org.jspecify.annotations.Nullable;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public final class LoadTrace {
   private static final Logger LOGGER = LoggerFactory.getLogger("cubism");
   private static final long SERVER_SAMPLE_MS = 1000L;
   private static final long SLOW_TICK_MS = 100L;
   public static final AtomicInteger LOADS = new AtomicInteger();
   public static final AtomicInteger TERRAIN = new AtomicInteger();
   public static final AtomicInteger FEATURES = new AtomicInteger();
   public static final AtomicInteger LIGHT = new AtomicInteger();
   public static final AtomicInteger FULL = new AtomicInteger();
   public static final AtomicInteger SAVES = new AtomicInteger();
   private static volatile @Nullable PrintWriter out;
   private static long startNanos;
   private static volatile long endAt;
   private static final long STACK_AFTER_MS = 1000L;
   private static final long STACK_INTERVAL_MS = 2000L;
   private static final int STACK_DEPTH = 40;
   private static final long FRAME_STACK_MS = 80L;
   private static final int MAX_FRAME_STACKS = 300;
   private static long lastServerSample;
   private static volatile long tickStart;
   private static volatile boolean betweenTicks;
   private static volatile @Nullable Thread serverThread;
   private static @Nullable Thread watchdog;
   private static volatile @Nullable Thread renderThread;
   private static volatile long frameStart;
   private static int frameStacks;
   private static int ticks;
   private static long tickNanos;
   private static long maxTickNanos;
   public static boolean enabled = Boolean.getBoolean("cubism.loadTrace");

   private LoadTrace() {
   }

   public static boolean active() {
      return out != null;
   }

   public static synchronized void begin(String var0) {
      if (enabled) {
         end("a new trace started");
         String var1 = LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyy-MM-dd_HH-mm-ss"));
         Path var2 = FMLPaths.GAMEDIR.get().resolve("logs").resolve("cubism-load-" + var1 + ".log");

         try {
            Files.createDirectories(var2.getParent());
            out = new PrintWriter(Files.newBufferedWriter(var2, StandardCharsets.UTF_8), true);
         } catch (IOException var5) {
            LOGGER.warn("Could not open the load trace {}", var2, var5);
            return;
         }

         startNanos = Util.getNanos();
         endAt = 0L;
         lastServerSample = 0L;
         ticks = 0;
         tickNanos = 0L;
         maxTickNanos = 0L;

         for (AtomicInteger var3 : List.of(LOADS, TERRAIN, FEATURES, LIGHT, FULL, SAVES)) {
            var3.set(0);
         }

         LOGGER.info("Writing the load trace to {}", var2);
         event("trace start: " + var0);
      }
   }

   public static synchronized void beginIfIdle(String var0) {
      if (out == null) {
         begin(var0);
      }
   }

   public static synchronized void end(String var0) {
      if (out != null) {
         event("trace end: " + var0);
         out.close();
         out = null;
      }
   }

   public static void endAfter(long var0) {
      endAt = Util.getMillis() + var0;
   }

   public static void checkEnd() {
      if (endAt != 0L && Util.getMillis() >= endAt) {
         end("time is over");
      }
   }

   public static synchronized void event(String var0) {
      if (out != null) {
         long var1 = (Util.getNanos() - startNanos) / 1000L;
         out.printf(Locale.ROOT, "%4d.%03d [%s] %s%n", var1 / 1000000L, var1 / 1000L % 1000L, Thread.currentThread().getName(), var0);
      }
   }

   public static synchronized void serverTickStart() {
      if (out != null) {
         serverThread = Thread.currentThread();
         betweenTicks = false;
         tickStart = Util.getNanos();
         if (watchdog == null) {
            watchdog = new Thread(LoadTrace::watch, "Cubism load trace watchdog");
            watchdog.setDaemon(true);
            watchdog.start();
         }
      }
   }

   public static void clientFrameStart() {
      renderThread = Thread.currentThread();
      frameStart = Util.getNanos();
   }

   private static void watch() {
      long var0 = 0L;
      long var2 = 1000L;

      while (out != null) {
         try {
            Thread.sleep(100L);
         } catch (InterruptedException var14) {
            break;
         }

         sampleRenderThread();
         long var4 = tickStart;
         boolean var6 = betweenTicks;
         Thread var7 = serverThread;
         if (var4 != 0L && var7 != null) {
            if (var4 != var0) {
               var0 = var4;
               var2 = 1000L;
            }

            long var8 = (Util.getNanos() - var4) / 1000000L;
            if (var8 >= var2) {
               var2 += 2000L;
               StringBuilder var10 = new StringBuilder((var6 ? "server thread between ticks for " : "server tick runs for ") + var8 + " ms, at:");
               StackTraceElement[] var11 = var7.getStackTrace();

               for (int var12 = 0; var12 < Math.min(var11.length, 40); var12++) {
                  var10.append("\n        at ").append(var11[var12]);
               }

               event(var10.toString());
            }
         }
      }

      synchronized (LoadTrace.class) {
         watchdog = null;
      }
   }

   private static void sampleRenderThread() {
      long var0 = frameStart;
      Thread var2 = renderThread;
      if (var0 != 0L && var2 != null && frameStacks < 300) {
         long var3 = (Util.getNanos() - var0) / 1000000L;
         if (var3 >= 80L) {
            frameStacks++;
            StringBuilder var5 = new StringBuilder("client frame runs for " + var3 + " ms, at:");
            StackTraceElement[] var6 = var2.getStackTrace();

            for (int var7 = 0; var7 < Math.min(var6.length, 40); var7++) {
               var5.append("\n        at ").append(var6[var7]);
            }

            event(var5.toString());
         }
      }
   }

   public static void serverTick(ServerLevel var0, long var1) {
      betweenTicks = true;
      tickStart = Util.getNanos();
      if (out != null) {
         ticks++;
         tickNanos += var1;
         maxTickNanos = Math.max(maxTickNanos, var1);
         if (var1 >= 100000000L) {
            event(String.format(Locale.ROOT, "slow server tick %.1f ms", var1 / 1000000.0));
         }

         serverSample(var0, "running", null);
      }
   }

   public static void serverSample(ServerLevel var0, String var1, @Nullable String var2) {
      if (out != null) {
         checkEnd();
         long var3 = Util.getMillis();
         if (var3 - lastServerSample >= 1000L) {
            lastServerSample = var3;
            ChunkMapAccessor var5 = (ChunkMapAccessor)var0.getChunkSource().chunkMap;
            List var6 = ChunkStatus.getStatusList();
            int[] var7 = new int[var6.size() + 1];
            int var8 = 0;

            for (ChunkHolder var9 : var5.cubism$visibleChunkMap().values()) {
               ChunkStatus var11 = var9.getLatestStatus();
               var7[var11 == null ? 0 : var11.getIndex() + 1]++;
               var8++;
            }

            StringBuilder var17 = new StringBuilder("server ").append(var1);
            if (var2 != null) {
               var17.append(" | ").append(var2);
            }

            var17.append(" | holders=").append(var8).append(' ').append(histogram(var7));
            var17.append(" pendingUnloads=").append(var5.cubism$pendingUnloads().size()).append(" toDrop=").append(var5.cubism$toDrop().size());
            var17.append(" | per s: loadsScheduled=")
               .append(LOADS.getAndSet(0))
               .append(" terrain=")
               .append(TERRAIN.getAndSet(0))
               .append(" features=")
               .append(FEATURES.getAndSet(0))
               .append(" light=")
               .append(LIGHT.getAndSet(0))
               .append(" full=")
               .append(FULL.getAndSet(0))
               .append(" saved=")
               .append(SAVES.getAndSet(0));
            if (ticks > 0) {
               var17.append(String.format(Locale.ROOT, " | ticks=%d mspt avg=%.1f max=%.1f", ticks, tickNanos / 1000000.0 / ticks, maxTickNanos / 1000000.0));
            }

            for (ServerPlayer var18 : var0.players()) {
               ChunkTrackingView var13;
               if ((var13 = var18.getChunkTrackingView()) instanceof SeamTrackingView) {
                  SeamTrackingView var12 = (SeamTrackingView)var13;
                  int[] var14 = new int[2];
                  int[] var15 = new int[2];
                  Long2ObjectLinkedOpenHashMap var16 = var5.cubism$visibleChunkMap();
                  var12.forEach(var4 -> {
                     int[] var5x = var12.seamChunks().contains(var4.toLong()) ? var15 : var14;
                     var5x[0]++;
                     ChunkHolder var6x = (ChunkHolder)var16.get(var4.toLong());
                     if (var6x != null && var6x.getLatestStatus() == ChunkStatus.FULL) {
                        var5x[1]++;
                     }
                  });
                  var17.append(" | tracked full/total base=")
                     .append(var14[1])
                     .append('/')
                     .append(var14[0])
                     .append(" seam=")
                     .append(var15[1])
                     .append('/')
                     .append(var15[0])
                     .append(" viewDistance=")
                     .append(var12.base().viewDistance());
               }
            }

            var17.append(" players=").append(var0.getServer().getPlayerCount()).append(' ').append(memory());
            ticks = 0;
            tickNanos = 0L;
            maxTickNanos = 0L;
            event(var17.toString());
         }
      }
   }

   public static String histogram(int[] var0) {
      List var1 = ChunkStatus.getStatusList();
      StringBuilder var2 = new StringBuilder("[");

      for (int var3 = 0; var3 < var0.length; var3++) {
         if (var0[var3] > 0) {
            if (var2.length() > 1) {
               var2.append(' ');
            }

            var2.append(var3 == 0 ? "none" : ((ChunkStatus)var1.get(var3 - 1)).getName().replace("minecraft:", "")).append('=').append(var0[var3]);
         }
      }

      return var2.append(']').toString();
   }

   public static String memory() {
      Runtime var0 = Runtime.getRuntime();
      long var1 = 0L;
      long var3 = 0L;

      for (GarbageCollectorMXBean var5 : ManagementFactory.getGarbageCollectorMXBeans()) {
         var1 += Math.max(var5.getCollectionCount(), 0L);
         var3 += Math.max(var5.getCollectionTime(), 0L);
      }

      return "mem=" + (var0.totalMemory() - var0.freeMemory()) / 1048576L + "/" + var0.maxMemory() / 1048576L + "MB gc=" + var1 + "/" + var3 + "ms";
   }
}
