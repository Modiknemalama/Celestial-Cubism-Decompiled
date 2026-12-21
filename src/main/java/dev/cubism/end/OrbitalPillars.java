package dev.cubism.end;

import dev.cubism.cube.SeamLayout;
import java.util.List;
import java.util.stream.IntStream;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup.Provider;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.boss.enderdragon.EndCrystal;
import net.minecraft.world.level.saveddata.SavedData;
import net.minecraft.world.level.saveddata.SavedData.Factory;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

public final class OrbitalPillars {
   private static final String TAG = "cubism.end_orbit";
   private static final String[] SLOTS = IntStream.range(0, 10).mapToObj(var0 -> "cubism.end_orbit." + var0).toArray(String[]::new);
   private static final String STATE_FILE = "cubism_equatorial_end_pillars";
   private static final Factory<OrbitalPillars.State> STATE = new Factory<>(
      () -> new OrbitalPillars.State(false), (var0, var1) -> new OrbitalPillars.State(var0.getBoolean("initialized")), null
   );

   private OrbitalPillars() {
   }

   public static void initialize(ServerLevel var0, BlockPos var1) {
      if (!((OrbitalPillars.State)var0.getDataStorage().computeIfAbsent(STATE, "cubism_equatorial_end_pillars")).initialized) {
         rebuild(var0, var1);
      }
   }

   public static void rebuild(ServerLevel var0, BlockPos var1) {
      SeamLayout var2 = EndPlanet.grid(var0);
      if (var2 != null) {
         boolean[] var3 = new boolean[10];
         crystals(var0, var1).forEach(var1x -> var3[slot(var1x)] = true);

         for (int var4 = 0; var4 < var3.length; var4++) {
            if (!var3[var4]) {
               Vec3 var5 = position(var2, var4, var0.getGameTime());
               var0.getChunkAt(BlockPos.containing(var5));
               EndCrystal var6 = new EndCrystal(var0, var5.x, var5.y, var5.z);
               var6.setNoGravity(true);
               var6.setShowBottom(false);
               var6.addTag("cubism.end_orbit");
               var6.addTag(SLOTS[var4]);
               ((OrbitalCrystal)var6).cubism$orbitalSlot(var4);
               var0.addFreshEntity(var6);
            }
         }

         OrbitalPillars.State var7 = (OrbitalPillars.State)var0.getDataStorage().computeIfAbsent(STATE, "cubism_equatorial_end_pillars");
         var7.initialized = true;
         var7.setDirty();
      }
   }

   public static void move(ServerLevel var0, SeamLayout var1, BlockPos var2) {
      for (EndCrystal var3 : crystals(var0, var2)) {
         int var5 = slot(var3);
         ((OrbitalCrystal)var3).cubism$orbitalSlot(var5);
         Vec3 var6 = position(var1, var5, var0.getGameTime());
         var3.setPos(var6);
         var3.hasImpulse = true;
      }
   }

   public static Vec3 position(SeamLayout var0, int var1, double var2) {
      Vec3 var4 = EndPillarGrids.rotate(EndPillarGrids.pillar(var1).crystalFeet(), EndPillarGrids.angle(var2));
      return EndPillarGrids.storage(var0, 0, var4);
   }

   public static boolean isOrbital(Entity var0) {
      return var0.getTags().contains("cubism.end_orbit");
   }

   public static List<EndCrystal> crystals(ServerLevel var0, BlockPos var1) {
      byte var2 = 96;
      return var0.getEntitiesOfClass(
         EndCrystal.class, new AABB(var1).inflate(var2, 128.0, var2), var0x -> var0x.isAlive() && isOrbital(var0x) && slot(var0x) >= 0
      );
   }

   private static int slot(EndCrystal var0) {
      for (int var1 = 0; var1 < SLOTS.length; var1++) {
         if (var0.getTags().contains(SLOTS[var1])) {
            return var1;
         }
      }

      return -1;
   }

   private static final class State extends SavedData {
      private boolean initialized;

      private State(boolean var1) {
         this.initialized = var1;
      }

      public CompoundTag save(CompoundTag var1, Provider var2) {
         var1.putBoolean("initialized", this.initialized);
         return var1;
      }
   }
}
