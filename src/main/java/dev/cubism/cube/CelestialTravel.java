package dev.cubism.cube;

import dev.cubism.network.CubeNetworking;
import dev.cubism.seam.SeamInteraction;
import java.util.ArrayList;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.portal.DimensionTransition;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.network.PacketDistributor;
import org.jspecify.annotations.Nullable;

public final class CelestialTravel {
   private static final double ARRIVAL_ALTITUDE = 240.0;
   private static final double DEPARTURE_ALTITUDE = 288.0;

   private CelestialTravel() {
   }

   public static void tick(ServerLevel var0) {
      SeamLayout var1 = SeamLayout.of(var0);
      if (var1 != null && var1.hasSpace()) {
         SeamLayout var2 = var1.systemRoot();
         double var3 = var0.getServer().overworld().getGameTime();
         ArrayList<CelestialTravel.Transfer> var5 = new ArrayList<>();

         for (Entity var6 : var0.getAllEntities()) {
            if (!var6.isPassenger() && var6.isAlive() && (!(var6 instanceof Player var8) || !var8.isSleeping())) {
               SeamLayout var9 = var1.gridAt(var6.getBlockX(), var6.getBlockZ());
               if (var9.regionAt(var6.getBlockX(), var6.getBlockZ()) == SeamLayout.SPACE) {
                  Vec3 var10 = var6.position();
                  Vec3 var11 = var9.cubeOffset(SeamLayout.SPACE, var10.x, var10.y, var10.z);
                  if (var9 == var2) {
                     Vec3 var12 = var2.pose(var3).toSpace(var11);
                     SeamLayout var13 = null;
                     double var14 = Double.POSITIVE_INFINITY;

                     for (SeamLayout var16 : var2.grids()) {
                        Vec3 var18 = var16.pose(var3).toLocal(var12);
                        double var19 = var18.lengthSqr();
                        if (var19 < var14 && boxLevel(var18) <= var16.radius + 240.0) {
                           var13 = var16;
                           var14 = var19;
                        }
                     }

                     if (var13 != null) {
                        var5.add(new CelestialTravel.Transfer(var6, var0, var9, var13, var11));
                     }
                  } else if (boxLevel(var11) >= var9.radius + 288.0) {
                     ServerLevel var23 = var0.getServer().overworld();
                     if (var6.canChangeDimensions(var0, var23)) {
                        var5.add(new CelestialTravel.Transfer(var6, var23, var9, var2, var11));
                     }
                  }
               }
            }
         }

         for (CelestialTravel.Transfer var21 : var5) {
            var21.apply(var3);
         }
      }
   }

   private static double boxLevel(Vec3 var0) {
      return Math.max(Math.abs(var0.x), Math.max(Math.abs(var0.y), Math.abs(var0.z)));
   }

   public static boolean coasts(Entity var0) {
      SeamLayout var1 = airborneLayout(var0);
      return var1 != null && SeamInteraction.regionFace(var1, var0.getX(), var0.getZ()) == SeamLayout.SPACE;
   }

   public static double coastingWeight(Entity var0) {
      SeamLayout var1 = airborneLayout(var0);
      if (var1 == null) {
         return 0.0;
      }

      int var2 = SeamInteraction.regionFace(var1, var0.getX(), var0.getZ());
      if (var2 < 0) {
         return 0.0;
      }

      Vec3 var3 = var0.getBoundingBox().getCenter();
      Vec3 var4 = var1.cubeOffset(var2, var3.x, var3.y, var3.z);
      double var5 = boxLevel(var4);
      if (HollowTerrain.isHollow(var1)) {
         double var7 = var1.radius - var4.length();
         double var9 = CelestialBody.smoothstep((var7 - 18.0) / 20.0);
         if (var9 > 0.0) {
            return var9;
         }
      }

      double var11 = var1.hasAtmosphere() ? var1.stratosphereTop() + 8.0 : var1.radius + 48.0;
      return CelestialBody.smoothstep((var5 - var11 + 32.0) / 32.0);
   }

   private static @Nullable SeamLayout airborneLayout(Entity var0) {
      if (var0 instanceof Player var1 && !var1.onGround() && !var1.isPassenger() && !var1.isFallFlying() && !var1.isInWater() && !var1.isInLava()) {
         SeamLayout var2 = SeamLayout.of(var0);
         return var2 != null && var2.hasSpace() ? var2 : null;
      } else {
         return null;
      }
   }

   private record Transfer(Entity entity, ServerLevel level, SeamLayout source, SeamLayout target, Vec3 local) {
      void apply(double var1) {
         CelestialPose var3 = this.source.pose(var1);
         CelestialPose var4 = this.target.pose(var1);
         Vec3 var5 = var4.toLocal(var3.toSpace(this.local));
         Entity var8 = this.entity;
         Vec3 var10000;
         if (this.entity instanceof ServerPlayer) {
            ServerPlayer var7 = (ServerPlayer)var8;
            var10000 = var7.getKnownMovement();
         } else {
            var10000 = this.entity.getDeltaMovement();
         }

         Vec3 var6 = var10000;
         Vec3 var9 = var4.toLocalVelocity(var5, var3.toSpaceVelocity(this.local, var6));
         Vec3 var10 = var4.toLocalDirection(var3.toSpaceDirection(this.entity.getLookAngle()));
         float var11 = (float)Math.toDegrees(Math.atan2(-var10.x, var10.z));
         float var12 = (float)Math.toDegrees(Math.asin(Mth.clamp(-var10.y, -1.0, 1.0)));
         Vec3 var13 = this.target.spaceStorage(var5);
         Entity var15 = this.entity;
         if (this.entity instanceof ServerPlayer) {
            ServerPlayer var14 = (ServerPlayer)var15;
            if (CubeNetworking.canSend(var14, CubeNetworking.BodyTransferPayload.TYPE)) {
               PacketDistributor.sendToPlayer(var14, new CubeNetworking.BodyTransferPayload((long)var1, var13), new CustomPacketPayload[0]);
            }
         }

         this.entity.changeDimension(new DimensionTransition(this.level, var13, var9, var11, var12, var2 -> {
            var2.setDeltaMovement(var9);
            var2.setXRot(var12);
            if (var2 instanceof ServerPlayer var3x) {
               var3x.setKnownMovement(var9);
            }

            DimensionTransition.PLACE_PORTAL_TICKET.onTransition(var2);
         }));
      }
   }
}
