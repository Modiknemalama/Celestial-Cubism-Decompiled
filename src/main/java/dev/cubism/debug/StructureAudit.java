package dev.cubism.debug;

import dev.cubism.cube.SeamLayout;
import dev.cubism.worldgen.structure.SeamFold;
import it.unimi.dsi.fastutil.longs.LongOpenHashSet;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.TreeMap;
import java.util.WeakHashMap;
import java.util.Map.Entry;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicInteger;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.level.levelgen.structure.PoolElementStructurePiece;
import net.minecraft.world.level.levelgen.structure.StructurePiece;
import net.minecraft.world.level.levelgen.structure.pools.SinglePoolElement;
import net.minecraft.world.level.levelgen.structure.pools.StructurePoolElement;
import net.neoforged.fml.loading.FMLEnvironment;
import net.neoforged.fml.loading.FMLPaths;
import org.jspecify.annotations.Nullable;

public final class StructureAudit {
   public static final boolean ENABLED = !FMLEnvironment.production;
   private static final Map<String, StructureAudit.Piece> PIECES = new ConcurrentHashMap<>();
   private static final Map<StructurePiece, StructureAudit.Copy> COPIES = Collections.synchronizedMap(new WeakHashMap<>());
   private static final Map<String, AtomicInteger> STARTS = new ConcurrentHashMap<>();
   private static final Map<String, AtomicInteger> DROPPED = new ConcurrentHashMap<>();
   private static final ThreadLocal<StructureAudit.@Nullable Drawing> CURRENT = new ThreadLocal<>();
   private static final Map<String, StructureAudit.Visits> VISITS = new ConcurrentHashMap<>();
   private static final ThreadLocal<@Nullable BoundingBox> CLIP = new ThreadLocal<>();

   private StructureAudit() {
   }

   public static void clip(@Nullable BoundingBox var0) {
      if (var0 == null) {
         CLIP.remove();
      } else {
         CLIP.set(var0);
      }
   }

   public static void visit(String var0, StructurePiece var1, ChunkPos var2) {
      BoundingBox var3 = CLIP.get();
      if (var3 != null) {
         BoundingBox var4 = var1.getBoundingBox();
         String var5 = var0 + "|" + name(var1) + "|" + var4.minX() + "," + var4.minZ() + "," + var4.maxX() + "," + var4.maxZ() + "|" + var3;
         StructureAudit.Visits var6 = VISITS.computeIfAbsent(
            var5, var3x -> new StructureAudit.Visits(var0, name(var1), var1.getBoundingBox(), var3, new LongOpenHashSet())
         );
         synchronized (var6) {
            var6.chunks().add(var2.toLong());
         }
      }
   }

   public static void copied(StructurePiece var0, StructurePiece var1, SeamFold.Fold var2) {
      COPIES.put(var0, new StructureAudit.Copy(var1, var2));
   }

   public static void begin(String var0, StructurePiece var1) {
      StructureAudit.Copy var2 = COPIES.get(var1);
      StructurePiece var3 = var2 == null ? var1 : var2.source();
      String var4 = var0 + "|" + name(var3) + "|" + var3.getBoundingBox();
      CURRENT.set(
         new StructureAudit.Drawing(
            PIECES.computeIfAbsent(var4, var2x -> new StructureAudit.Piece(var0, name(var3), var3.getBoundingBox())), var2 == null ? null : var2.fold()
         )
      );
   }

   public static void skipped(String var0, StructurePiece var1) {
      begin(var0, var1);
      StructureAudit.Drawing var2 = CURRENT.get();
      synchronized (var2.piece()) {
         var2.piece().skipped = true;
      }

      end();
   }

   public static void end() {
      CURRENT.remove();
   }

   public static void write(BlockPos var0, boolean var1) {
      StructureAudit.Drawing var2 = CURRENT.get();
      if (var2 != null) {
         long var3 = (var2.fold() == null ? var0 : var2.fold().inverse(var0)).asLong();
         StructureAudit.Piece var5 = var2.piece();
         synchronized (var5) {
            (var1 ? var5.accepted : var5.refused).add(var3);
         }
      }
   }

   public static void start(String var0, boolean var1) {
      (var1 ? DROPPED : STARTS).computeIfAbsent(var0, var0x -> new AtomicInteger()).incrementAndGet();
   }

   public static void reset() {
      PIECES.clear();
      COPIES.clear();
      VISITS.clear();
      STARTS.clear();
      DROPPED.clear();
   }

   private static String name(StructurePiece var0) {
      StructurePoolElement var3;
      if (var0 instanceof PoolElementStructurePiece var1 && (var3 = var1.getElement()) instanceof SinglePoolElement) {
         SinglePoolElement var2 = (SinglePoolElement)var3;
         return var2.template.left().map(Object::toString).orElseGet(var2::toString);
      } else {
         return String.valueOf(BuiltInRegistries.STRUCTURE_PIECE.getKey(var0.getType()));
      }
   }

   public static List<String> report(@Nullable SeamLayout var0) {
      ArrayList<String> var1 = new ArrayList<>();
      TreeMap<String, Integer> var2 = new TreeMap<>();
      TreeMap<String, int[]> var3 = new TreeMap<>();
      TreeMap<String, TreeMap<String, Integer>> var4 = new TreeMap<>();

      for (StructureAudit.Piece var5 : new ArrayList<>(PIECES.values())) {
         int[] var7 = var3.computeIfAbsent(var5.structure, var0x -> new int[5]);
         int var9 = 0;
         int var8;
         synchronized (var5) {
            var8 = var5.accepted.size();

            for (long var11 : var5.refused) {
               if (!var5.accepted.contains(var11)) {
                  var9++;
               }
            }
         }

         var7[0]++;
         if (var8 > 0 && var9 == 0) {
            var2.merge(var5.structure + " " + var5.name, 1, Integer::sum);
         }

         if (var8 == 0 && var9 == 0 && var5.skipped) {
            var7[4]++;
            var1.add("  " + var5.structure + " " + var5.name + ": room drawn by no face, box " + var5.box);
         }

         if (var9 > 0) {
            var7[var8 > 0 ? 1 : 2]++;
            var7[3] += var9;
            if (var0 != null && var1.size() < 400) {
               BoundingBox var10 = var5.box;
               int var31 = var0.faceIndexAt(var10.getCenter().getX());
               int var12 = var10.getCenter().getX() - var0.offsetX(var31);
               var1.add(
                  String.format(
                     Locale.ROOT,
                     "  %s %s: face %d, center x %d z %d, depth %d..%d, R %d, refused %d of %d",
                     var5.structure,
                     var5.name,
                     var31,
                     var12,
                     var10.getCenter().getZ(),
                     var0.surfaceY - var10.maxY(),
                     var0.surfaceY - var10.minY(),
                     var0.radius,
                     var9,
                     var9 + var8
                  )
               );
            }

            var4.computeIfAbsent(var5.structure, var0x -> new TreeMap<>()).merge(var5.name, 1, Integer::sum);
         }
      }

      STARTS.keySet().forEach(var1x -> var3.computeIfAbsent(var1x, var0xx -> new int[5]));
      DROPPED.keySet().forEach(var1x -> var3.computeIfAbsent(var1x, var0xx -> new int[5]));
      ArrayList<String> var20 = new ArrayList<>();

      for (Entry<String, int[]> var21 : var3.entrySet()) {
         String var25 = (String)var21.getKey();
         int[] var27 = (int[])var21.getValue();
         var20.add(
            String.format(
               Locale.ROOT,
               "%s: starts %d, dropped %d, pieces %d, cut %d, lost %d, rooms drawn by no face %d, refused blocks %d",
               var25,
               count(STARTS, var25),
               count(DROPPED, var25),
               var27[0],
               var27[1],
               var27[2],
               var27[4],
               var27[3]
            )
         );
         TreeMap<String, Integer> var29 = var4.get(var25);
         if (var29 != null) {
            var29.entrySet()
               .stream()
               .sorted(Entry.comparingByValue(Comparator.reverseOrder()))
               .limit(5L)
               .forEach(var1x -> var20.add("    " + var1x.getValue() + "x " + (String)var1x.getKey()));
         }
      }

      TreeMap<String, Integer> var22 = new TreeMap<>();
      ArrayList<String> var24 = new ArrayList<>();

      for (StructureAudit.Visits var26 : new ArrayList<>(VISITS.values())) {
         if (var0 == null) {
            break;
         }

         int var30 = Math.max(var26.box().minX(), var26.clip().minX());
         int var32 = Math.min(var26.box().maxX(), var26.clip().maxX());
         int var33 = Math.max(var26.box().minZ(), var26.clip().minZ());
         int var34 = Math.min(var26.box().maxZ(), var26.clip().maxZ());
         ArrayList<String> var14 = new ArrayList<>();
         synchronized (var26) {
            for (int var16 = var30 >> 4; var16 <= var32 >> 4; var16++) {
               for (int var17 = var33 >> 4; var17 <= var34 >> 4; var17++) {
                  if (!var26.chunks().contains(ChunkPos.asLong(var16, var17)) && var0.inRegion(var16 * 16 + 8, var17 * 16 + 8)) {
                     var14.add(var16 + "," + var17);
                  }
               }
            }
         }

         if (!var14.isEmpty()) {
            var22.merge(var26.structure(), 1, Integer::sum);
            if (var24.size() < 200) {
               var24.add(
                  "  "
                     + var26.structure()
                     + " "
                     + var26.name()
                     + " box "
                     + var26.box()
                     + " clip "
                     + var26.clip()
                     + " drawn in "
                     + var26.chunks().size()
                     + " chunks, not in "
                     + var14
               );
            }
         }
      }

      var20.add("");
      var20.add("Pieces that a chunk inside the clip did not draw: " + var22);
      var20.addAll(var24);
      var20.add("");
      var20.add("Pieces drawn whole:");
      var2.forEach((var1x, var2x) -> var20.add("  " + var2x + "x " + var1x));
      var20.add("");
      var20.add("Cut pieces, first 400:");
      var20.addAll(var1);
      return var20;
   }

   public static int print(CommandSourceStack var0) {
      List<String> var1 = report(SeamLayout.of(var0.getServer().overworld()));
      Path var2 = FMLPaths.GAMEDIR.get().resolve("debug").resolve("structure-audit.txt");

      try {
         Files.createDirectories(var2.getParent());
         Files.write(var2, var1, StandardCharsets.UTF_8);
      } catch (IOException var4) {
         var0.sendFailure(Component.literal("Could not write " + var2 + ": " + var4.getMessage()));
      }

      var1.stream()
         .filter(var0x -> var0x.contains(": starts ") || var0x.startsWith("Pieces that"))
         .forEach(var1x -> var0.sendSystemMessage(Component.literal(var1x)));
      return var1.size();
   }

   private static int count(Map<String, AtomicInteger> var0, String var1) {
      AtomicInteger var2 = (AtomicInteger)var0.get(var1);
      return var2 == null ? 0 : var2.get();
   }

   private record Copy(StructurePiece source, SeamFold.Fold fold) {
   }

   private record Drawing(StructureAudit.Piece piece, SeamFold.@Nullable Fold fold) {
   }

   private static final class Piece {
      final String structure;
      final String name;
      final BoundingBox box;
      boolean skipped;
      final LongOpenHashSet accepted = new LongOpenHashSet();
      final LongOpenHashSet refused = new LongOpenHashSet();

      Piece(String var1, String var2, BoundingBox var3) {
         this.structure = var1;
         this.name = var2;
         this.box = var3;
      }
   }

   private record Visits(String structure, String name, BoundingBox box, BoundingBox clip, LongOpenHashSet chunks) {
   }
}
