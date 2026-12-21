package dev.cubism.worldgen.structure;

import dev.cubism.cube.SeamLayout;
import it.unimi.dsi.fastutil.longs.Long2ObjectLinkedOpenHashMap;
import it.unimi.dsi.fastutil.longs.LongArrayList;
import it.unimi.dsi.fastutil.longs.Long2ObjectMap.Entry;
import it.unimi.dsi.fastutil.objects.ObjectBidirectionalIterator;
import java.util.function.BooleanSupplier;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.BlockPos.MutableBlockPos;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.state.BlockState;
import org.jspecify.annotations.Nullable;

public final class FeatureTransaction {
   private static final int REACH = 64;
   private static final ThreadLocal<FeatureTransaction.JournalSlot> JOURNAL = ThreadLocal.withInitial(() -> new FeatureTransaction.JournalSlot());
   private static final Direction[] SIDES = Direction.values();
   private final Long2ObjectLinkedOpenHashMap<BlockState> previous = new Long2ObjectLinkedOpenHashMap();
   private final LongArrayList refused = new LongArrayList();

   private FeatureTransaction() {
   }

   public static boolean place(SeamLayout var0, BlockPos var1, BooleanSupplier var2, WorldGenLevel var3) {
      FeatureTransaction.JournalSlot var4 = JOURNAL.get();
      if (var4.open == null && nearSide(var0, var1)) {
         FeatureTransaction var5 = var4.spare == null ? new FeatureTransaction() : var4.spare;
         var4.spare = null;

         try {
            var4.open = var5;

            boolean var6;
            try {
               var6 = var2.getAsBoolean();
            } finally {
               var4.open = null;
            }

            if (!var5.isCut()) {
               return var6;
            }

            ObjectBidirectionalIterator var7 = var5.previous.long2ObjectEntrySet().fastIterator();
            MutableBlockPos var8 = new MutableBlockPos();

            while (var7.hasNext()) {
               Entry var9 = (Entry)var7.next();
               var3.setBlock(var8.set(var9.getLongKey()), (BlockState)var9.getValue(), 18);
            }
         } finally {
            boolean var12 = var5.previous.size() > 4096 || var5.refused.size() > 4096;
            var5.previous.clear();
            var5.refused.clear();
            if (!var12) {
               var4.spare = var5;
            }
         }

         return false;
      } else {
         return var2.getAsBoolean();
      }
   }

   public static @Nullable FeatureTransaction open() {
      return JOURNAL.get().open;
   }

   public void accepted(BlockPos var1, BlockState var2) {
      this.previous.putIfAbsent(var1.asLong(), var2);
   }

   public void refused(BlockPos var1) {
      this.refused.add(var1.asLong());
   }

   private boolean isCut() {
      for (int var1 = 0; var1 < this.refused.size(); var1++) {
         long var2 = this.refused.getLong(var1);
         Direction[] var7 = SIDES;
         int var6 = SIDES.length;

         for (int var5 = 0; var5 < var6; var5++) {
            Direction var4 = var7[var5];
            if (this.previous.containsKey(BlockPos.offset(var2, var4))) {
               return true;
            }
         }
      }

      return false;
   }

   private static boolean nearSide(SeamLayout var0, BlockPos var1) {
      if (!var0.inRegion(var1.getX(), var1.getZ())) {
         return false;
      }

      int var2 = var1.getX() - var0.offsetX(var0.faceIndexAt(var1.getX()));
      return var1.getY() - var0.centerY - Math.max(Math.abs(var2), Math.abs(var1.getZ())) < 64;
   }

   private static final class JournalSlot {
      private @Nullable FeatureTransaction open;
      private @Nullable FeatureTransaction spare;
   }
}
