package dev.cubism.client.debug;

import dev.cubism.debug.LoadTrace;
import dev.cubism.worldgen.CubePregen;
import java.util.Locale;
import java.util.Map;
import java.util.TreeMap;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicInteger;
import net.minecraft.Util;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.LevelLoadingScreen;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.renderer.chunk.SectionRenderDispatcher;
import org.jspecify.annotations.Nullable;

public final class LoadTraceClient {
   private static final long AFTER_LOADING_MS = 120000L;
   private static final long LOADING_SAMPLE_MS = 500L;
   private static final long SAMPLE_MS = 1000L;
   private static final long SLOW_FRAME_NANOS = 50000000L;
   public static final AtomicInteger CHUNK_PACKETS = new AtomicInteger();
   public static final AtomicInteger COMPILED = new AtomicInteger();
   private static final Map<String, AtomicInteger> COUNTS = new ConcurrentHashMap<>();
   public static String view = "none";
   public static CubePregen.@Nullable Progress viewProgress;
   public static float bar;
   public static float serverProgress;
   private static boolean playerSectionLogged;
   private static long lastFrame;
   private static long lastSample;
   private static int frames;
   private static long frameNanos;
   private static long maxFrameNanos;
   private static int slowFrames;

   private LoadTraceClient() {
   }

   public static void count(String var0) {
      if (LoadTrace.active()) {
         COUNTS.computeIfAbsent(var0, var0x -> new AtomicInteger()).incrementAndGet();
      }
   }

   public static void begin(String var0) {
      LoadTrace.begin(var0);
      reset();
   }

   public static void beginIfIdle(String var0) {
      if (!LoadTrace.active()) {
         begin(var0);
      }
   }

   private static void reset() {
      view = "none";
      viewProgress = null;
      bar = 0.0F;
      serverProgress = 0.0F;
      playerSectionLogged = false;
      lastFrame = 0L;
      lastSample = Util.getMillis();
      frames = 0;
      frameNanos = 0L;
      maxFrameNanos = 0L;
      slowFrames = 0;
      CHUNK_PACKETS.set(0);
      COMPILED.set(0);
   }

   public static void loadingScreenClosed() {
      LoadTrace.event("client: loading screen closed");
      LoadTrace.endAfter(120000L);
   }

   public static void playerSectionReady() {
      if (!playerSectionLogged) {
         playerSectionLogged = true;
         LoadTrace.event("client: section of the player compiled");
      }
   }

   public static void frame(Minecraft var0) {
      if (LoadTrace.active()) {
         LoadTrace.checkEnd();
         LoadTrace.clientFrameStart();
         long var1 = Util.getNanos();
         if (lastFrame != 0L) {
            long var3 = var1 - lastFrame;
            frames++;
            frameNanos += var3;
            maxFrameNanos = Math.max(maxFrameNanos, var3);
            DebugTrace.frame(var3);
            if (var3 >= 50000000L) {
               slowFrames++;
            }
         }

         lastFrame = var1;
         Screen var9 = var0.screen;
         long var4 = Util.getMillis();
         if (var4 - lastSample >= (var9 instanceof LevelLoadingScreen ? 500L : 1000L) && frames != 0) {
            float var6 = (float)(var4 - lastSample) / 1000.0F;
            lastSample = var4;
            StringBuilder var7 = new StringBuilder(
               String.format(
                  Locale.ROOT,
                  "client fps=%.0f frame avg=%.1f max=%.1f ms slow=%d screen=%s",
                  frames / var6,
                  frameNanos / 1000000.0 / frames,
                  maxFrameNanos / 1000000.0,
                  slowFrames,
                  var9 == null ? "none" : var9.getClass().getSimpleName()
               )
            );
            frames = 0;
            frameNanos = 0L;
            maxFrameNanos = 0L;
            slowFrames = 0;
            if (var9 instanceof LevelLoadingScreen) {
               var7.append(String.format(Locale.ROOT, " | view=%s bar=%.3f serverProgress=%.3f", view, bar, serverProgress));
               if (viewProgress != null) {
                  var7.append(String.format(Locale.ROOT, " pregen=%d/%d", viewProgress.pregenDone, viewProgress.pregenTotal));
               }
            }

            if (var0.level != null) {
               SectionRenderDispatcher var8 = var0.levelRenderer.getSectionRenderDispatcher();
               var7.append(" | chunks=")
                  .append(var0.level.getChunkSource().getLoadedChunksCount())
                  .append(" chunkPackets=")
                  .append(CHUNK_PACKETS.getAndSet(0))
                  .append(" compiled=")
                  .append(COMPILED.getAndSet(0))
                  .append(" compileQueue=")
                  .append(var8 == null ? -1 : var8.getToBatchCount())
                  .append(" visibleSections=")
                  .append(var0.levelRenderer.countRenderedSections())
                  .append(" allRendered=")
                  .append(var0.levelRenderer.hasRenderedAllSections());
               if (var0.player != null) {
                  var7.append(" player=").append(var0.player.blockPosition().toShortString());
               }
            }

            if (!COUNTS.isEmpty()) {
               TreeMap<String, Integer> var10 = new TreeMap<>();
               COUNTS.forEach((var1x, var2) -> var10.put(var1x, var2.getAndSet(0)));
               var10.values().removeIf(var0x -> var0x == 0);
               var7.append(" counts=").append(var10);
            }

            var7.append(' ').append(LoadTrace.memory());
            LoadTrace.event(var7.toString());
         }
      }
   }
}
