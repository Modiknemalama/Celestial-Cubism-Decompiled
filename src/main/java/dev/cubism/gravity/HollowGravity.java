package dev.cubism.gravity;

import dev.cubism.cube.CelestialPose;
import dev.cubism.cube.HollowTerrain;
import dev.cubism.cube.SeamLayout;
import java.io.ByteArrayOutputStream;
import java.nio.ByteBuffer;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup.Provider;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.Mth;
import net.minecraft.util.datafix.DataFixTypes;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.saveddata.SavedData;
import net.minecraft.world.level.saveddata.SavedData.Factory;
import net.minecraft.world.phys.Vec3;

public final class HollowGravity extends SavedData {
   private static final Factory<HollowGravity> FACTORY = new Factory<>(
      HollowGravity::new, (var0, var1) -> decode(ByteBuffer.wrap(var0.getByteArray("masses"))), DataFixTypes.SAVED_DATA_COMMAND_STORAGE
   );
   private static final double RANGE = 1600.0;
   private static final Map<HollowGravity.Body, Map<Long, HollowGravity.Mass>> NATURAL = new ConcurrentHashMap<>();
   private static final Map<ResourceLocation, HollowGravity> CLIENT = new HashMap<>();
   private static final ByteArrayOutputStream CLIENT_BUFFER = new ByteArrayOutputStream();
   private final Map<Long, HollowGravity.Mass> changes = new HashMap<>();
   private HollowGravity.Field field;
   private HollowGravity.Body body;
   private boolean dirty;

   private HollowGravity() {
   }

   public static HollowGravity get(ServerLevel var0, ResourceLocation var1) {
      return (HollowGravity)var0.getDataStorage().computeIfAbsent(FACTORY, HollowTerrain.DRIFT.equals(var1) ? "cubism_drift_gravity" : "cubism_hollow_gravity");
   }

   public static void loadClient(ResourceLocation var0, byte[] var1, boolean var2, boolean var3) {
      if (var2) {
         CLIENT_BUFFER.reset();
      }

      CLIENT_BUFFER.writeBytes(var1);
      if (var3) {
         CLIENT.put(var0, decode(ByteBuffer.wrap(CLIENT_BUFFER.toByteArray())));
         CLIENT_BUFFER.reset();
      }
   }

   public static void clearClient() {
      CLIENT.clear();
      CLIENT_BUFFER.reset();
   }

   private static HollowGravity decode(ByteBuffer var0) {
      HollowGravity var1 = new HollowGravity();
      ByteBuffer var2 = var0.duplicate();

      while (var2.remaining() >= 24) {
         long var3 = var2.getLong();
         var1.changes.put(var3, new HollowGravity.Mass(var2.getInt(), var2.getInt(), var2.getInt(), var2.getInt()));
      }

      return var1;
   }

   public CompoundTag save(CompoundTag var1, Provider var2) {
      var1.putByteArray("masses", this.snapshot());
      return var1;
   }

   public byte[] snapshot() {
      ByteBuffer var1 = ByteBuffer.allocate(this.changes.size() * 24);
      this.changes.forEach((var1x, var2) -> var1.putLong(var1x).putInt(var2.count).putInt(var2.x).putInt(var2.y).putInt(var2.z));
      return var1.array();
   }

   public boolean takeDirty() {
      boolean var1 = this.dirty;
      this.dirty = false;
      return var1;
   }

   public static void blockChanged(ServerLevel var0, BlockPos var1, BlockState var2, BlockState var3) {
      boolean var4 = GravityStone.isSource(var2);
      boolean var5 = GravityStone.isSource(var3);
      if (var4 != var5) {
         SeamLayout var6 = SeamLayout.at(var0, var1);
         if (HollowTerrain.hasMass(var6)) {
            int var7 = var6.regionAt(var1.getX(), var1.getZ());
            if (var7 >= 0) {
               Vec3 var8 = var6.cubeOffset(var7, var1.getX() + 0.5, var1.getY() + 0.5, var1.getZ() + 0.5);
               get(var0, var6.gridId()).change(Mth.floor(var8.x), Mth.floor(var8.y), Mth.floor(var8.z), var5 ? 1 : -1);
            }
         }
      }
   }

   private void change(int var1, int var2, int var3, int var4) {
      long var5 = cell(var1, var2, var3);
      HollowGravity.Mass var7 = this.changes.merge(var5, new HollowGravity.Mass(var4, var1 * var4, var2 * var4, var3 * var4), HollowGravity.Mass::plus);
      if (var7.count == 0 && var7.x == 0 && var7.y == 0 && var7.z == 0) {
         this.changes.remove(var5);
      }

      this.field = null;
      this.dirty = true;
      this.setDirty();
   }

   private static long cell(int var0, int var1, int var2) {
      byte var3 = 8;
      return BlockPos.asLong(Math.floorDiv(var0, var3), Math.floorDiv(var1, var3), Math.floorDiv(var2, var3));
   }

   private static Map<Long, HollowGravity.Mass> natural(HollowGravity.Body var0) {
      int var1 = var0.radius;
      HashMap<Long, HollowGravity.Mass> var2 = new HashMap<>();
      int var3 = var1 + 12;
      int var4 = Math.max(0, var1 - (var0.drift ? 36 : 23));

      for (int var5 = -var3; var5 <= var3; var5++) {
         for (int var6 = -var3; var6 <= var3; var6++) {
            for (int var7 = -var3; var7 <= var3; var7++) {
               int var8 = var5 * var5 + var6 * var6 + var7 * var7;
               if (var8 >= var4 * var4 && var8 <= var3 * var3 && HollowTerrain.naturalStone(var0.drift, var1, var5, var6, var7)) {
                  var2.merge(cell(var5, var6, var7), new HollowGravity.Mass(1, var5, var6, var7), HollowGravity.Mass::plus);
               }
            }
         }
      }

      return Map.copyOf(var2);
   }

   private HollowGravity.Field field(HollowGravity.Body var1) {
      if (this.field != null && var1.equals(this.body)) {
         return this.field;
      }

      Map<Long, HollowGravity.Mass> var2 = NATURAL.computeIfAbsent(var1, HollowGravity::natural);
      HashMap<Long, HollowGravity.Mass> var3 = new HashMap<>(var2);
      this.changes.forEach((var1x, var2x) -> var3.merge(var1x, var2x, HollowGravity.Mass::plus));
      HollowGravity.Mass var4 = new HollowGravity.Mass(0, 0, 0, 0);
      ArrayList<HollowGravity.Source> var5 = new ArrayList<>();

      for (HollowGravity.Mass var6 : var3.values()) {
         if (var6.count > 0) {
            var4 = var4.plus(var6);
            var5.add(new HollowGravity.Source(var6.center(), var6.count));
         }
      }

      this.body = var1;
      return this.field = new HollowGravity.Field(
         var5.toArray(HollowGravity.Source[]::new), var4, var2.values().stream().mapToInt(HollowGravity.Mass::count).sum()
      );
   }

   private Vec3 pull(HollowGravity.Body var1, Vec3 var2) {
      int var3 = var1.radius;
      double var4 = var2.length();
      if (var4 >= 1600.0) {
         return Vec3.ZERO;
      }

      HollowGravity.Field var6 = this.field(var1);
      if (var6.total.count != 0 && var6.naturalCount != 0) {
         double var7 = 0.5 * var3 * var3 / var6.naturalCount;
         Vec3 var9 = var6.total.center().subtract(var2);
         double var10 = 1.0 - ease((var4 - 640.0) / 960.0);
         Vec3 var12 = var9.normalize().scale(var7 * var6.total.count * var10 / Math.max(var3 * var3 * 0.8, var9.lengthSqr()));
         if (var4 >= var3 + 20) {
            return var12;
         }

         double var13 = var1.drift ? 0.0 : 1.0 - ease((var4 - var3 + 22.0) / 16.0);
         double var15 = 0.0;
         double var17 = 0.0;
         double var19 = 0.0;
         HollowGravity.Source[] var24 = var6.sources;
         int var23 = var6.sources.length;

         for (int var22 = 0; var22 < var23; var22++) {
            HollowGravity.Source var21 = var24[var22];
            double var25 = var21.center.x - var2.x;
            double var27 = var21.center.y - var2.y;
            double var29 = var21.center.z - var2.z;
            double var31 = var25 * var25 + var27 * var27 + var29 * var29 + 36.0;
            double var33 = var21.count / (var31 * Math.sqrt(var31) * (1.0 + var13 * var31 / 1900.0));
            var15 += var25 * var33;
            var17 += var27 * var33;
            var19 += var29 * var33;
         }

         Vec3 var35 = new Vec3(var15, var17, var19).scale(var7);
         double var36 = var35.length();
         if (var36 > 0.95) {
            var35 = var35.scale(0.95 / var36);
         }

         return var35.lerp(var12, ease((var4 - var3 - 2.0) / 18.0));
      } else {
         return Vec3.ZERO;
      }
   }

   private static double ease(double var0) {
      double var2 = Math.clamp(var0, 0.0, 1.0);
      return var2 * var2 * (3.0 - 2.0 * var2);
   }

   public static Vec3 inStorage(Level var0, SeamLayout var1, int var2, Vec3 var3, double var4) {
      if (var2 < 0) {
         return Vec3.ZERO;
      }

      Vec3 var6 = var1.cubeOffset(var2, var3.x, var3.y, var3.z);
      CelestialPose var7 = var1.pose(var4);
      Vec3 var8 = var7.toSpace(var6);
      Vec3 var9 = Vec3.ZERO;

      for (SeamLayout var10 : var1.systemRoot().grids()) {
         if (HollowTerrain.hasMass(var10)) {
            CelestialPose var12 = var10 == var1 ? var7 : var10.pose(var4);
            Vec3 var13 = var10 == var1 ? var6 : var12.toLocal(var8);
            if (!(var13.lengthSqr() >= 2560000.0)) {
               ResourceLocation var14 = var10.gridId();
               HollowGravity var15 = var0 instanceof ServerLevel var16 ? get(var16, var14) : CLIENT.computeIfAbsent(var14, var0x -> new HollowGravity());
               Vec3 var17 = var15.pull(new HollowGravity.Body(HollowTerrain.DRIFT.equals(var14), var10.radius), var13);
               var9 = var9.add(var10 == var1 ? var17 : var7.toLocalDirection(var12.toSpaceDirection(var17)));
            }
         }
      }

      int[] var18 = var1.rotation(var2);
      return new Vec3(
         var18[0] * var9.x + var18[3] * var9.y + var18[6] * var9.z,
         var18[1] * var9.x + var18[4] * var9.y + var18[7] * var9.z,
         var18[2] * var9.x + var18[5] * var9.y + var18[8] * var9.z
      );
   }

   private record Body(boolean drift, int radius) {
   }

   private record Field(HollowGravity.Source[] sources, HollowGravity.Mass total, int naturalCount) {
   }

   private record Mass(int count, int x, int y, int z) {
      HollowGravity.Mass plus(HollowGravity.Mass var1) {
         return new HollowGravity.Mass(this.count + var1.count, this.x + var1.x, this.y + var1.y, this.z + var1.z);
      }

      Vec3 center() {
         return new Vec3((double)this.x / this.count, (double)this.y / this.count, (double)this.z / this.count);
      }
   }

   private record Source(Vec3 center, int count) {
   }
}
