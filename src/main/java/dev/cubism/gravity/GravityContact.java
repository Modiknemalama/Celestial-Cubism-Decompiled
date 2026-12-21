package dev.cubism.gravity;

import dev.cubism.cube.SeamLayout;
import dev.cubism.seam.SeamInteraction;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.SectionPos;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

public record GravityContact(int face, BlockPos block) {
   private static final double REACH = 0.065;
   private static final Direction[] PROBE = new Direction[]{Direction.DOWN, Direction.NORTH, Direction.SOUTH, Direction.WEST, Direction.EAST};

   public static @Nullable GravityContact touching(SeamLayout var0, Player var1) {
      if (var0 != null && !var1.isSpectator() && !var1.isPassenger() && !var1.isFallFlying()) {
         Vec3 var2 = var1.position();
         int var3 = SeamInteraction.regionFace(var0, var2.x, var2.z);
         if (var3 < 0) {
            return null;
         }

         double var4 = var1.getBbWidth() * 0.5 - 0.015;
         AABB var6 = new AABB(var2.x - var4, var2.y, var2.z - var4, var2.x + var4, var2.y + 0.19, var2.z + var4);
         Direction[] var10 = PROBE;
         int var9 = PROBE.length;

         for (int var8 = 0; var8 < var9; var8++) {
            Direction var7 = var10[var8];
            AABB var11 = var6.expandTowards(var7.getStepX() * 0.065, var7.getStepY() * 0.065, var7.getStepZ() * 0.065);

            for (BlockPos var12 : BlockPos.betweenClosed(
               BlockPos.containing(var11.minX, var11.minY, var11.minZ), BlockPos.containing(var11.maxX, var11.maxY, var11.maxZ)
            )) {
               AABB var14 = new AABB(var12);
               if (var11.intersects(var14) && !var6.intersects(var14)) {
                  BlockPos var15 = SeamInteraction.owner(var0, var12);
                  LevelChunk var16 = var1.level()
                     .getChunkSource()
                     .getChunkNow(SectionPos.blockToSectionCoord(var15.getX()), SectionPos.blockToSectionCoord(var15.getZ()));
                  if (var16 != null && GravityStone.isInducer(var16.getBlockState(var15))) {
                     int[] var17 = var0.rotation(var3);
                     Vec3 var18 = SeamInteraction.rotate(var17, new Vec3(-var7.getStepX(), -var7.getStepY(), -var7.getStepZ()));
                     int var19 = SeamLayout.indexOf(Direction.getNearest(var18));
                     GravityContact var20 = new GravityContact(var19, var12.immutable());
                     if (var19 == var3 || var1.level().noBlockCollision(var1, var1.getBoundingBox().move(var20.feet(var0, var3, var1).subtract(var2)))) {
                        return var20;
                     }
                  }
               }
            }
         }

         return null;
      } else {
         return null;
      }
   }

   public Vec3 feet(SeamLayout var1, int var2, Player var3) {
      int[] var4 = var1.motion(var2, this.face);
      Vec3 var5 = SeamInteraction.move(var4, Vec3.atCenterOf(this.block));
      Vec3 var6 = SeamInteraction.move(var4, var3.position());
      return new Vec3(Math.clamp(var6.x, var5.x - 0.35, var5.x + 0.35), var5.y + 0.50001, Math.clamp(var6.z, var5.z - 0.35, var5.z + 0.35));
   }
}
