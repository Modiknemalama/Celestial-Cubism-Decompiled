package dev.cubism.seam;

import com.mojang.datafixers.util.Pair;
import dev.cubism.cube.HollowTerrain;
import dev.cubism.cube.SeamLayout;
import dev.cubism.debug.LoadTrace;
import dev.cubism.end.EndPlanet;
import dev.cubism.end.OrbitalPillars;
import dev.cubism.gravity.GravityContact;
import dev.cubism.gravity.GravityEntityAccess;
import dev.cubism.gravity.GravityLock;
import dev.cubism.gravity.HollowGravity;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.WeakHashMap;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.SectionPos;
import net.minecraft.core.Vec3i;
import net.minecraft.core.Direction.Axis;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.boss.enderdragon.EnderDragon;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.entity.vehicle.AbstractMinecart;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BaseRailBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.RailShape;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.jspecify.annotations.Nullable;

public final class SeamCrossing {
   public static final double MARGIN = 1.0;
   public static final double FORCED_MARGIN = 3.0;
   private static final double SPECTATOR_MARGIN = 4.0;
   private static final double PLAYER_BACKUP_MARGIN = 4.0;
   private static final double PLAYER_SPACE_SLACK = 4.0;
   private static final double GROUND_DEPTH = 0.5;
   private static final double RAIL_EDGE_INSET = 0.45;
   private static final double LEVEL_TOP = 1.5;
   private static final Map<AbstractMinecart, SeamCrossing.Guide> GUIDED = new WeakHashMap<>();
   private static final double MIN_GUIDE_SPEED = 0.03;
   private static final double GUIDE_ACCELERATION = 0.002;
   private static final double EYE_MARGIN = 0.22;
   private static final double FREE_STEP = 0.05;
   private static final double FREE_SEARCH = 1.0;
   private static final Direction[] FREE_ORDER = new Direction[]{
      Direction.UP, Direction.DOWN, Direction.NORTH, Direction.SOUTH, Direction.WEST, Direction.EAST
   };

   private SeamCrossing() {
   }

   public static void tick(ServerLevel var0) {
      SeamLayout var1 = SeamLayout.of(var0);
      if (var1 != null) {
         ArrayList<Entity> var2 = new ArrayList<>();
         ArrayList<SeamCrossing.Turned> var3 = new ArrayList<>();
         ArrayList<Entity> var4 = new ArrayList<>();
         var0.getAllEntities().forEach(var4::add);

         for (Entity var6 : var4) {
            if (!var6.isPassenger() && !(var6 instanceof Player var8 && flies(var8)) && !(var6 instanceof AbstractMinecart var9 && GUIDED.containsKey(var9))) {
               SeamLayout var10 = var1.gridAt(var6.getBlockX(), var6.getBlockZ());
               if (!var10.gridId().equals(EndPlanet.ID)
                  || !OrbitalPillars.isOrbital(var6) && !(var6 instanceof EnderDragon var11 && var11.getFightOrigin().equals(EndPlanet.origin(var10)))) {
                  Vec3 var12 = var6.getBoundingBox().getCenter();
                  int var13 = SeamInteraction.regionFace(var10, var12.x, var12.z);
                  int var14 = spaceTarget(var10, var6, var13, !(var6 instanceof ServerPlayer) && ridden(var6) == null ? 0.0 : 4.0);
                  if (var14 >= 0) {
                     var2.add(var6);
                     var3.add(turned(var10, var6, var14));
                  } else if (var13 != SeamLayout.SPACE) {
                     int var15 = gravityFace(var10, var6);
                     if (var15 >= 0 && !(var6 instanceof Player) && var15 != SeamInteraction.regionFace(var10, var6.getX(), var6.getZ())) {
                        var2.add(var6);
                        var3.add(turned(var10, var6, var15));
                     } else if (!GravityLock.locked(var6) && !keepsHollowFrame(var10, var6)) {
                        SeamCrossing.Turned var16 = railHandoff(var0, var10, var6, var13);
                        if (var16 != null) {
                           AbstractMinecart var33 = (AbstractMinecart)var6;
                           double var34 = var33.position().distanceTo(new Vec3(var33.xo, var33.yo, var33.zo));
                           double var36 = var33.getDeltaMovement().horizontalDistance();
                           GUIDED.put(var33, new SeamCrossing.Guide(var16, var34, var34 > 1.0E-4 ? var36 / var34 : 1.0));
                           if (LoadTrace.active()) {
                              LoadTrace.event("cart " + var33.getId() + " guided to " + var16.position() + " from step " + var34 + " velocity " + var36);
                           }

                           var2.add(var6);
                           SeamCrossing.Turned var22 = turned(var10, var6, SeamInteraction.regionFace(var10, var16.position().x, var16.position().z));
                           var3.add(
                              new SeamCrossing.Turned(
                                 var22.position(), var16.velocity().scale(var33.getDeltaMovement().horizontalDistance()), var22.yRot(), var22.xRot()
                              )
                           );
                        } else {
                           Vec3 var17 = var6.getBoundingBox().getCenter();
                           if (LoadTrace.active() && !(var6 instanceof Player) && SeamInteraction.regionFace(var10, var17.x, var17.z) < 0) {
                              LoadTrace.event("entity outside every face: " + var6);
                           }

                           boolean var18 = var6.isSpectator();
                           int var19 = var10.crossingFace(
                              var17.x, var17.y, var17.z, var18 ? 4.0 : (!(var6 instanceof ServerPlayer) && ridden(var6) == null ? 1.0 : 4.0)
                           );
                           if (var19 >= 0) {
                              var19 = var10.crossingTarget(var13, var19, var17.x, var17.y, var17.z);
                              SeamCrossing.Turned var20 = turned(var10, var6, var19);
                              if (var18
                                 || var19 == SeamLayout.SPACE
                                 || var10.crossingFace(var17.x, var17.y, var17.z, 3.0) >= 0
                                 || landsOn(var0, var6, var20.position())) {
                                 var2.add(var6);
                                 var3.add(var20);
                              }
                           }
                        }
                     }
                  }
               }
            }
         }

         for (int var23 = 0; var23 < var2.size(); var23++) {
            Entity var24 = (Entity)var2.get(var23);
            SeamLayout var25 = var1.gridAt(var24.getBlockX(), var24.getBlockZ());
            Vec3 var26 = ((SeamCrossing.Turned)var3.get(var23)).position();
            int var27 = SeamInteraction.regionFace(var25, var26.x, var26.z);
            if (var27 == SeamLayout.SPACE) {
               ((GravityEntityAccess)var24).cubism$setSpaceFace(SeamInteraction.regionFace(var25, var24.getX(), var24.getZ()));
            }

            ArrayList<Entity> var28 = new ArrayList<>();
            var24.getIndirectPassengers().forEach(var28::add);
            ArrayList<SeamCrossing.Turned> var29 = new ArrayList<>();

            for (Entity var30 : var28) {
               var29.add(turned(var25, var30, var27));
               if (LoadTrace.active()) {
                  LoadTrace.event(
                     String.format(
                        Locale.ROOT,
                        "server: vehicle %d crosses %s -> %s, passenger %d %s -> %s",
                        var24.getId(),
                        var24.position(),
                        var26,
                        var30.getId(),
                        var30.position(),
                        ((SeamCrossing.Turned)var29.getLast()).position()
                     )
                  );
               }
            }

            applyCrossing(var24, (SeamCrossing.Turned)var3.get(var23));

            for (int var31 = 0; var31 < var28.size(); var31++) {
               applyCrossing((Entity)var28.get(var31), (SeamCrossing.Turned)var29.get(var31));
            }
         }
      }
   }

   public static Vec3 turnedFeet(int[] var0, Entity var1, Vec3 var2) {
      double var3 = var1.getBbHeight() / 2.0;
      return SeamInteraction.move(var0, var2.add(0.0, var3, 0.0)).subtract(0.0, var3, 0.0);
   }

   public static SeamCrossing.@Nullable Turned railHandoff(ServerLevel var0, SeamLayout var1, Entity var2, int var3) {
      if (!(var2 instanceof AbstractMinecart var4)) {
         return null;
      } else {
         Vec3 var5 = var4.getDeltaMovement();
         if (var5.horizontalDistanceSqr() < 1.0E-6) {
            return null;
         }

         BlockPos var6 = var4.blockPosition();
         if (!BaseRailBlock.isRail(var0.getBlockState(var6))) {
            var6 = var6.below();
            if (!BaseRailBlock.isRail(var0.getBlockState(var6))) {
               Vec3 var7 = new Vec3(var5.x, 0.0, var5.z).normalize();
               BlockPos var8 = BlockPos.containing(var4.position().subtract(var7.scale(0.5)));
               var6 = BaseRailBlock.isRail(var0.getBlockState(var8)) ? var8 : var8.below();
            }
         }

         BlockState var19 = var0.getBlockState(var6);
         if (!BaseRailBlock.isRail(var19)) {
            return null;
         }

         Pair var20 = AbstractMinecart.exits(railShape(var19));

         for (Vec3i var9 : List.of((Vec3i)var20.getFirst(), (Vec3i)var20.getSecond())) {
            double var11 = var5.x * var9.getX() + var5.z * var9.getZ();
            double var13 = (var4.getX() - var6.getX() - 0.5) * var9.getX() + (var4.getZ() - var6.getZ() - 0.5) * var9.getZ();
            if (!(var11 <= 0.0) && !(var13 < 0.0)) {
               BlockPos var15 = var6.offset(var9.getX(), 0, var9.getZ());
               SeamCrossing.Turned var16 = null;

               for (BlockPos var17 : List.of(var15.above(), var15, var15.below())) {
                  if (var1.insideWedge(var17.getX(), var17.getY(), var17.getZ())) {
                     if (BaseRailBlock.isRail(var0.getBlockState(var17))) {
                        return null;
                     }
                  } else if (var16 == null) {
                     var16 = railAcross(var0, var1, var4, var3, var17, var9);
                  }
               }

               if (var16 != null) {
                  return var16;
               }
            }
         }

         return null;
      }
   }

   private static SeamCrossing.@Nullable Turned railAcross(ServerLevel var0, SeamLayout var1, AbstractMinecart var2, int var3, BlockPos var4, Vec3i var5) {
      BlockPos var6 = SeamInteraction.loadedOwner(var0, var1, var4);
      if (var6 != null && var6 != var4) {
         int var7 = var1.faceIndexAt(var6.getX());
         Vec3 var8 = awayFromEdge(var1, var3, var7);
         Vec3 var9 = turned(var1, var2, var7).position();
         BlockPos var10 = null;
         double var11 = Double.MAX_VALUE;

         for (BlockPos var13 : BlockPos.betweenClosed(var6.offset(-1, -1, -1), var6.offset(1, 1, 1))) {
            BlockState var15 = var0.getBlockState(var13);
            if (BaseRailBlock.isRail(var15) && var1.insideWedge(var13.getX(), var13.getY(), var13.getZ())) {
               Pair var16 = AbstractMinecart.exits(railShape(var15));
               boolean var17 = false;

               for (Vec3i var18 : List.of((Vec3i)var16.getFirst(), (Vec3i)var16.getSecond())) {
                  var17 |= var18.getX() * var8.x + var18.getZ() * var8.z < -0.5;
               }

               double var27 = var9.distanceToSqr(var13.getX() + 0.5, var13.getY(), var13.getZ() + 0.5);
               if (var17 && var27 < var11) {
                  var10 = var13.immutable();
                  var11 = var27;
               }
            }
         }

         if (var10 == null) {
            return null;
         }

         float var22 = (float)Math.toDegrees(Math.atan2(var8.z, var8.x) - Math.atan2(var5.getZ(), var5.getX()));
         float var23 = var2.getYRot() + var22;
         RailShape var24 = railShape(var0.getBlockState(var10));
         double var25 = (var9.x - var10.getX() - 0.5) * var8.x + (var9.z - var10.getZ() - 0.5) * var8.z;
         var25 = Math.clamp(var25, -0.45, 0.5);
         double var28 = var10.getX() + 0.5 + var8.x * var25;
         double var20 = var10.getZ() + 0.5 + var8.z * var25;
         return new SeamCrossing.Turned(
            new Vec3(var28, var10.getY() + 0.0625 + railHeight(var24, var28 - var10.getX(), var20 - var10.getZ()), var20),
            new Vec3(var8.x, 0.0, var8.z),
            var23,
            var2.getXRot()
         );
      } else {
         return null;
      }
   }

   public static Vec3 awayFromEdge(SeamLayout var0, int var1, int var2) {
      return SeamInteraction.rotate(var0.motion(var1, var2), new Vec3(0.0, -1.0, 0.0));
   }

   public static @Nullable BlockPos railMeeting(ServerLevel var0, SeamLayout var1, BlockPos var2, Direction var3) {
      BlockPos var4 = var2.relative(var3);

      for (BlockPos var5 : List.of(var4, var4.above(), var4.below())) {
         BlockPos var7 = SeamInteraction.loadedOwner(var0, var1, var5);
         if (var7 != null && BaseRailBlock.isRail(var0.getBlockState(var7))) {
            return var7 == var5 ? null : var7;
         }
      }

      return null;
   }

   public static Direction towardEdge(SeamLayout var0, BlockPos var1, BlockPos var2) {
      Vec3 var3 = awayFromEdge(var0, var0.faceIndexAt(var1.getX()), var0.faceIndexAt(var2.getX()));
      return Direction.getNearest(-var3.x, 0.0, -var3.z);
   }

   public static boolean railCanMeet(ServerLevel var0, SeamLayout var1, BlockPos var2, Direction var3) {
      return railShapeMeeting(var0, var1, var2, var3) != null;
   }

   public static boolean railShapeEnds(BlockState var0, Direction var1) {
      return railEnds(railShape(var0)).contains(var1);
   }

   private static List<Direction> railEnds(RailShape var0) {
      Pair var1 = AbstractMinecart.exits(var0);
      return List.of(
         Direction.getNearest(((Vec3i)var1.getFirst()).getX(), 0.0, ((Vec3i)var1.getFirst()).getZ()),
         Direction.getNearest(((Vec3i)var1.getSecond()).getX(), 0.0, ((Vec3i)var1.getSecond()).getZ())
      );
   }

   public static void meetRail(ServerLevel var0, SeamLayout var1, BlockPos var2, Direction var3) {
      BlockState var4 = var0.getBlockState(var2);
      RailShape var5 = railShapeMeeting(var0, var1, var2, var3);
      if (var5 != null && var5 != railShape(var4)) {
         var0.setBlockAndUpdate(var2, (BlockState)var4.setValue(((BaseRailBlock)var4.getBlock()).getShapeProperty(), var5));
      }
   }

   private static @Nullable RailShape railShapeMeeting(ServerLevel var0, SeamLayout var1, BlockPos var2, Direction var3) {
      BlockState var4 = var0.getBlockState(var2);
      Block var6;
      if (!((var6 = var4.getBlock()) instanceof BaseRailBlock)) {
         return null;
      }

      BaseRailBlock var5 = (BaseRailBlock)var6;
      RailShape var7 = railShape(var4);
      List<Direction> var8 = railEnds(var7);
      if (var8.contains(var3)) {
         return var7;
      }

      ArrayList<Direction> var9 = new ArrayList<>();

      for (Direction var10 : var8) {
         BlockPos var12 = var2.relative(var10);

         for (BlockPos var13 : List.of(var12.above(), var12, var12.below())) {
            if (var1.insideWedge(var13.getX(), var13.getY(), var13.getZ()) && BaseRailBlock.isRail(var0.getBlockState(var13))) {
               var9.add(var10);
               break;
            }
         }
      }

      if (var9.size() >= 2) {
         return null;
      }

      Direction var15 = var9.isEmpty() ? var3.getOpposite() : (Direction)var9.get(0);
      if (var15 == var3.getOpposite()) {
         return var3.getAxis() == Axis.Z ? RailShape.NORTH_SOUTH : RailShape.EAST_WEST;
      }

      if (var5.isStraight()) {
         return null;
      }

      boolean var16 = var3 == Direction.NORTH || var15 == Direction.NORTH;
      boolean var17 = var3 == Direction.EAST || var15 == Direction.EAST;
      return var16 ? (var17 ? RailShape.NORTH_EAST : RailShape.NORTH_WEST) : (var17 ? RailShape.SOUTH_EAST : RailShape.SOUTH_WEST);
   }

   public static RailShape railShape(BlockState var0) {
      return (RailShape)var0.getValue(((BaseRailBlock)var0.getBlock()).getShapeProperty());
   }

   public static Vec3 railWay(RailShape var0) {
      Pair var1 = AbstractMinecart.exits(var0);
      Vec3i var2 = ((Vec3i)var1.getFirst()).subtract((Vec3i)var1.getSecond());
      return new Vec3(var2.getX(), 0.0, var2.getZ()).normalize().add(0.0, Math.signum(var2.getY()), 0.0);
   }

   private static double railHeight(RailShape var0, double var1, double var3) {
      return switch (var0) {
         case ASCENDING_EAST -> var1;
         case ASCENDING_WEST -> 1.0 - var1;
         case ASCENDING_NORTH -> 1.0 - var3;
         case ASCENDING_SOUTH -> var3;
         default -> 0.0;
      };
   }

   public static @Nullable Vec3 slopePull(AbstractMinecart var0, RailShape var1, double var2) {
      SeamLayout var4 = SeamLayout.of(var0);
      if (var4 == null) {
         return null;
      } else {
         Vec3 var5 = var0.getBoundingBox().getCenter();
         Vec3 var6 = var4.gravity.airGravity(var5.x, var5.y, var5.z);
         if (var6 == null) {
            return null;
         } else {
            Vec3 var7 = railWay(var1);
            Vec3 var8 = new Vec3(var7.x, 0.0, var7.z).normalize();
            Vec3 var9 = var7.normalize();
            double var10 = var6.dot(var9) * 2.0 * var2;
            double var12 = var8.x * var6.x + var8.z * var6.z;
            double var14 = Math.toDegrees(Math.atan2(Math.abs(var12), -var6.y));
            if (var14 >= 45.0 - 84.0 / var4.gravity.turnRadius()) {
               return Vec3.ZERO;
            } else if (var10 * var12 < 0.0) {
               var10 = var12 * 2.0 * var2;
               return new Vec3(var8.x * var10, 0.0, var8.z * var10);
            } else {
               return new Vec3(var9.x * var10, 0.0, var9.z * var10);
            }
         }
      }
   }

   public static double guideAcross(AbstractMinecart var0) {
      SeamCrossing.Guide var1 = GUIDED.get(var0);
      if (var1 == null) {
         return -1.0;
      } else {
         SeamCrossing.Turned var2 = var1.arrival();
         double var3 = var1.speed() < 0.03 ? Math.min(var1.speed() + 0.002, 0.03) : var1.speed();
         Vec3 var5 = var2.position().subtract(var0.position());
         double var6 = var5.length();
         if (var6 <= var3) {
            GUIDED.remove(var0);
            var0.setPos(var2.position());
            var0.setDeltaMovement(var2.velocity().scale(var3 * var1.velocity()));
            var0.setYRot(var2.yRot());
            return 1.0 - var6 / var3;
         } else {
            GUIDED.put(var0, new SeamCrossing.Guide(var2, var3, var1.velocity()));
            Vec3 var8 = var5.scale(var3 / var6);
            var0.setPos(var0.position().add(var8));
            var0.setDeltaMovement(var8);
            return 0.0;
         }
      }
   }

   public static int spaceTarget(SeamLayout var0, Entity var1, int var2, double var3) {
      Vec3 var5 = var1.getBoundingBox().getCenter();
      return var0.spaceHandoff(var2, var5.x, var5.y, var5.z, GravityLock.lockFace(var0, var1), var3);
   }

   public static @Nullable Vec3 spacePull(SeamLayout var0, Entity var1) {
      int var2 = var0.regionAt(Mth.floor(var1.getX()), Mth.floor(var1.getZ()));
      int var3 = GravityLock.lockFace(var0, var1);
      if (var3 >= 0) {
         return var2 == SeamLayout.SPACE ? var0.faceDown(var3) : null;
      }

      Vec3 var4 = var1.getBoundingBox().getCenter();
      long var5 = var1.level().getGameTime();
      Vec3 var7 = var0.gravity.sharedPullAt(var2, var4.x, var4.y, var4.z, var5);
      if (var7 == null) {
         return null;
      }

      Vec3 var8 = HollowGravity.inStorage(var1.level(), var0, var2, var4, var5);
      return var7.add(var8);
   }

   public static boolean keepsHollowFrame(SeamLayout var0, Entity var1) {
      if (HollowTerrain.isHollow(var0)
         && var1 instanceof LivingEntity var2
         && !var2.isFallFlying()
         && !var1.isSpectator()
         && !(var1 instanceof Player var3 && var3.getAbilities().flying)) {
         Vec3 var4 = var1.getBoundingBox().getCenter();
         int var5 = SeamInteraction.regionFace(var0, var4.x, var4.z);
         return var5 >= 0 && var0.cubeOffset(var5, var4.x, var4.y, var4.z).lengthSqr() < (var0.radius + 14.0) * (var0.radius + 14.0);
      } else {
         return false;
      }
   }

   public static int gravityFace(SeamLayout var0, Entity var1) {
      int var2 = GravityLock.forcedFace(var1);
      if (var2 < 0 && keepsHollowFrame(var0, var1)) {
         Vec3 var3 = var1.getBoundingBox().getCenter();
         int var4 = SeamInteraction.regionFace(var0, var3.x, var3.z);
         Vec3 var5 = HollowGravity.inStorage(var1.level(), var0, var4, var3, var1.level().getGameTime());
         if (var5.lengthSqr() < 0.0012250000000000002) {
            return var4;
         } else {
            Direction var6 = Direction.getNearest(var5);
            Vec3 var7 = new Vec3(var6.getStepX(), var6.getStepY(), var6.getStepZ());
            if (var6 != Direction.DOWN && !(var7.dot(var5) < -var5.y + 0.11 * var5.length())) {
               Vec3 var8 = SeamInteraction.rotate(var0.rotation(var4), var7.reverse());
               return SeamLayout.indexOf(Direction.getNearest(var8));
            } else {
               return var4;
            }
         }
      } else {
         return var2;
      }
   }

   private static boolean loaded(Level var0, AABB var1) {
      if (var0 instanceof ServerLevel var2) {
         for (int var3 = SectionPos.blockToSectionCoord(var1.minX); var3 <= SectionPos.blockToSectionCoord(var1.maxX); var3++) {
            for (int var4 = SectionPos.blockToSectionCoord(var1.minZ); var4 <= SectionPos.blockToSectionCoord(var1.maxZ); var4++) {
               if (!var2.getChunkSource().hasChunk(var3, var4)) {
                  return false;
               }
            }
         }
      }

      return true;
   }

   private static void stopPath(@Nullable Entity var0) {
      if (var0 instanceof Mob var1) {
         var1.getNavigation().stop();
      }
   }

   public static boolean landsOn(Level var0, Entity var1, Vec3 var2) {
      AABB var3 = var1.getBoundingBox().move(var2.subtract(var1.position()));
      return !loaded(var0, var3)
         ? false
         : var0.noBlockCollision(var1, var3) && (!var0.noBlockCollision(var1, var3.move(0.0, -0.5, 0.0)) || var0.containsAnyLiquid(var3));
   }

   public static @Nullable Player ridden(Entity var0) {
      LivingEntity var2;
      Player var10000;
      if ((var2 = var0.getControllingPassenger()) instanceof Player) {
         Player var1 = (Player)var2;
         var10000 = var1;
      } else {
         var10000 = null;
      }

      return var10000;
   }

   public static boolean flies(Player var0) {
      return !var0.isPassenger() && (var0.isFallFlying() || var0.getAbilities().flying);
   }

   public static Vec3 shownEye(Player var0, Vec3 var1) {
      SeamLayout var2 = SeamLayout.of(var0);
      if (var2 != null && !GravityLock.locked(var0)) {
         Vec3 var3 = var0.position().add(0.0, var0.getBbHeight() / 2.0, 0.0);
         Vec3 var4 = var2.gravity.airGravity(var3.x, var3.y, var3.z);
         return var4 == null ? var1 : clearEye(var0, var1, var3.subtract(var4.scale(var0.getEyeHeight() - var0.getBbHeight() / 2.0)));
      } else {
         return var1;
      }
   }

   public static Vec3 clearEye(Entity var0, Vec3 var1, Vec3 var2) {
      if (var1.distanceToSqr(var2) < 1.0E-8) {
         return var2;
      }

      Level var3 = var0.level();
      List var4 = boxes(var3, var0, var1);
      byte var5 = 8;

      for (int var6 = 1; var6 <= var5; var6++) {
         if (!eyeClear(var3, var0, var1, var1.lerp(var2, (double)var6 / var5), var4)) {
            double var7 = (var6 - 1.0) / var5;
            double var9 = (double)var6 / var5;

            for (int var11 = 0; var11 < 4; var11++) {
               double var12 = (var7 + var9) * 0.5;
               if (eyeClear(var3, var0, var1, var1.lerp(var2, var12), var4)) {
                  var7 = var12;
               } else {
                  var9 = var12;
               }
            }

            return var1.lerp(var2, var7);
         }
      }

      return var2;
   }

   private static boolean eyeClear(Level var0, Entity var1, Vec3 var2, Vec3 var3, List<AABB> var4) {
      for (AABB var5 : boxes(var0, var1, var3)) {
         double var7 = var4.contains(var5) ? gap(var2, var5) : 0.22;
         if (gap(var3, var5) < var7 - 1.0E-6) {
            return false;
         }
      }

      return true;
   }

   private static double gap(Vec3 var0, AABB var1) {
      double var2 = Math.max(Math.max(var1.minX - var0.x, var0.x - var1.maxX), 0.0);
      double var4 = Math.max(Math.max(var1.minY - var0.y, var0.y - var1.maxY), 0.0);
      double var6 = Math.max(Math.max(var1.minZ - var0.z, var0.z - var1.maxZ), 0.0);
      return Math.max(var2, Math.max(var4, var6));
   }

   private static List<AABB> boxes(Level var0, Entity var1, Vec3 var2) {
      AABB var3 = AABB.ofSize(var2, 0.44, 0.44, 0.44);
      ArrayList var4 = new ArrayList();

      for (VoxelShape var5 : var0.getBlockCollisions(var1, var3)) {
         for (AABB var7 : var5.toAabbs()) {
            if (var7.intersects(var3)) {
               var4.add(var7);
            }
         }
      }

      return var4;
   }

   private static void applyCrossing(Entity var0, SeamCrossing.Turned var1) {
      Vec3 var2 = var1.position();
      if (var0 instanceof ServerPlayer var3) {
         if (var3.isPassenger()) {
            var3.absMoveTo(var2.x, var2.y, var2.z, var1.yRot(), var1.xRot());
         } else {
            var3.connection.teleport(var2.x, var2.y, var2.z, var1.yRot(), var1.xRot());
            var3.connection.resetPosition();
         }
      } else {
         var0.absMoveTo(var2.x, var2.y, var2.z, var1.yRot(), var1.xRot());
         var0.hasImpulse = true;
      }

      var0.setDeltaMovement(var1.velocity());
      stopPath(var0);
   }

   public static SeamCrossing.Turned turned(SeamLayout var0, Entity var1, int var2) {
      int[] var3 = var0.motion(SeamInteraction.regionFace(var0, var1.getX(), var1.getZ()), var2);
      double var4 = var1.getBbHeight() / 2.0;
      Vec3 var6 = SeamInteraction.rotate(var3, var1.position().add(0.0, var4, 0.0)).add(var3[9], var3[10], var3[11]);
      Vec3 var7 = SeamInteraction.rotate(var3, Vec3.directionFromRotation(var1.getXRot(), var1.getYRot()));
      Vec3 var8 = SeamInteraction.rotate(var3, new Vec3(0.0, -1.0, 0.0));
      float var9;
      float var10;
      if (var1 instanceof Player && var3[0] == 1 && var3[4] == 1 && var3[8] == 1) {
         var9 = var1.getYRot();
         var10 = var1.getXRot();
      } else if (var1 instanceof Player) {
         Vec3 var11 = var7.x * var7.x + var7.z * var7.z < 1.0E-6 ? var8 : var7;
         var9 = (float)Math.toDegrees(Math.atan2(-var11.x, var11.z));
         var10 = (float)Math.toDegrees(Math.asin(Mth.clamp(-var7.y, -1.0, 1.0)));
      } else if (var1 instanceof Projectile && var1.getDeltaMovement().lengthSqr() > 1.0E-7) {
         Vec3 var15 = SeamInteraction.rotate(var3, var1.getDeltaMovement());
         var9 = (float)Math.toDegrees(Math.atan2(var15.x, var15.z));
         var10 = (float)Math.toDegrees(Math.atan2(var15.y, var15.horizontalDistance()));
      } else {
         Vec3 var14 = SeamInteraction.rotate(var3, Vec3.directionFromRotation(0.0F, var1.getYRot()));
         Vec3 var12 = new Vec3(var14.x + var14.y * var8.x, 0.0, var14.z + var14.y * var8.z);
         var9 = (float)Math.toDegrees(Math.atan2(-var12.x, var12.z));
         var10 = var1.getXRot();
      }

      Vec3 var16 = var6.subtract(0.0, var4, 0.0);
      if (var1 instanceof Player var17) {
         GravityContact var13 = GravityContact.touching(var0, var17);
         if (var13 != null && var13.face() == var2) {
            var16 = var13.feet(var0, SeamInteraction.regionFace(var0, var17.getX(), var17.getZ()), var17);
         }
      }

      return new SeamCrossing.Turned(free(var1, var16), SeamInteraction.rotate(var3, var1.getDeltaMovement()), var9, var10);
   }

   private static Vec3 free(Entity var0, Vec3 var1) {
      Level var2 = var0.level();
      AABB var3 = var0.getBoundingBox().move(var1.subtract(var0.position()));
      if (loaded(var2, var3.inflate(1.0)) && !var2.noBlockCollision(var0, var3)) {
         for (double var4 = 0.05; var4 <= 1.000000001; var4 += 0.05) {
            Direction[] var9 = FREE_ORDER;
            int var8 = FREE_ORDER.length;

            for (int var7 = 0; var7 < var8; var7++) {
               Direction var6 = var9[var7];
               Vec3 var10 = new Vec3(var6.getStepX() * var4, var6.getStepY() * var4, var6.getStepZ() * var4);
               if (var2.noBlockCollision(var0, var3.move(var10))) {
                  return var1.add(var10);
               }
            }
         }

         return var1;
      } else {
         return var1;
      }
   }

   private record Guide(SeamCrossing.Turned arrival, double speed, double velocity) {
   }

   public record Turned(Vec3 position, Vec3 velocity, float yRot, float xRot) {
   }
}
