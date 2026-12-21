package dev.cubism.client;

import dev.cubism.cube.SeamLayout;
import dev.cubism.seam.SeamInteraction;
import net.minecraft.client.Minecraft;
import net.minecraft.core.Direction;
import net.minecraft.core.SectionPos;
import net.minecraft.world.phys.Vec3;
import net.neoforged.fml.ModList;
import org.joml.Quaternionf;
import org.joml.Vector3f;
import org.jspecify.annotations.Nullable;

public final class SeamClient {
   public static final boolean SODIUM = ModList.get().isLoaded("sodium");
   public static final boolean IRIS = ModList.get().isLoaded("iris");
   public static final boolean VOXY = ModList.get().isLoaded("voxy");
   public static final boolean ENTITY_CULLING = ModList.get().isLoaded("entityculling");
   public static volatile @Nullable SeamLayout layout;
   public static final Quaternionf lightFrame = new Quaternionf();
   public static volatile int viewCenterX;
   public static volatile int viewCenterZ;
   public static volatile int serverViewRadius;

   private SeamClient() {
   }

   public static int @Nullable [] motionToCamera(double var0, double var2) {
      SeamLayout var4 = layout;
      if (var4 == null) {
         return null;
      }

      Vec3 var5 = Minecraft.getInstance().gameRenderer.getMainCamera().getPosition();
      int[] var6 = SeamInteraction.regionMotion(var4, var0, var2, var5.x, var5.z);
      return var6 != null && (var6[4] != -1 || seesOpposite(var4, var5, Minecraft.getInstance().options.getEffectiveRenderDistance() * 16.0)) ? var6 : null;
   }

   public static boolean seesOpposite(SeamLayout var0, Vec3 var1, double var2) {
      int var4 = SeamInteraction.regionFace(var0, var1.x, var1.z);
      if (var4 == SeamLayout.SPACE || var0.crossingFace(var1.x, var1.y, var1.z, 0.0) >= 0) {
         return true;
      }

      if (var4 < 0) {
         return false;
      }

      Vec3 var5 = var0.cubeOffset(var4, var1.x, var1.y, var1.z);
      Vec3 var6 = var0.faceDown(var4);
      double var7 = -(var6.x * var5.x + var6.y * var5.y + var6.z * var5.z);
      double var9 = (var6.x == 0.0 ? Math.abs(var5.x) : 0.0) + (var6.y == 0.0 ? Math.abs(var5.y) : 0.0) + (var6.z == 0.0 ? Math.abs(var5.z) : 0.0);
      double var11 = (var9 - var7) / Math.sqrt(3.0);
      double var13 = var5.lengthSqr() - (var11 > 0.0 ? var11 * var11 : 0.0);
      return var13 <= var2 * var2;
   }

   public static boolean faceFarView(SeamLayout var0, Vec3 var1) {
      return SeamInteraction.regionFace(var0, var1.x, var1.z) == SeamLayout.SPACE;
   }

   public static boolean faceHidden(SeamLayout var0, Vec3 var1, int var2) {
      return var2 != SeamLayout.SPACE && SeamInteraction.regionFace(var0, var1.x, var1.z) == SeamLayout.SPACE
         ? !var0.faceCanBeSeen(var2, var0.cubeOffset(SeamLayout.SPACE, var1.x, var1.y, var1.z))
         : false;
   }

   public static boolean isSeamChunk(int var0, int var1, int var2, int var3, int var4) {
      SeamLayout var5 = layout;
      return var5 != null && (Math.abs(var0 - var2) > var4 || Math.abs(var1 - var3) > var4 || region(var5, var0, var1) != region(var5, var2, var3));
   }

   private static int region(SeamLayout var0, int var1, int var2) {
      int var3 = SectionPos.sectionToBlockCoord(var1, 8);
      int var4 = var0.regionAt(var3, SectionPos.sectionToBlockCoord(var2, 8));
      return var4 < 0 ? var0.faceIndexAt(var3) : var4;
   }

   public static Quaternionf lightTwist(@Nullable SeamLayout var0, int var1, Vector3f var2) {
      if (var0 != null && var1 >= 0 && var1 != SeamLayout.SPACE) {
         float var3 = (float)Math.atan2(var2.x, var2.y);
         float var4 = (float)Math.atan2(var2.z, var2.y);
         float var5 = edgeTwist(var0, var1, new Vector3f(Math.signum(var3), 0.0F, 0.0F)) * Math.abs(var3)
            + edgeTwist(var0, var1, new Vector3f(0.0F, 0.0F, Math.signum(var4))) * Math.abs(var4);
         return new Quaternionf().rotationY(-var5 / (float) (Math.PI / 2));
      } else {
         return new Quaternionf();
      }
   }

   private static float edgeTwist(SeamLayout var0, int var1, Vector3f var2) {
      if (var2.lengthSquared() == 0.0F) {
         return 0.0F;
      } else {
         int[] var3 = var0.rotation(var1);
         Direction var4 = Direction.getNearest(
            var3[0] * var2.x + var3[1] * var2.y + var3[2] * var2.z,
            var3[3] * var2.x + var3[4] * var2.y + var3[5] * var2.z,
            var3[6] * var2.x + var3[7] * var2.y + var3[8] * var2.z
         );
         int var5 = SeamLayout.indexOf(var4);
         if (var5 < var1) {
            Vector3f var6 = SeamInteraction.motionRotation(var0.motion(var1, var5)).transform(new Vector3f(0.0F, 1.0F, 0.0F));
            return -edgeTwist(var0, var5, var1, var6);
         } else {
            return edgeTwist(var0, var1, var5, var2);
         }
      }
   }

   private static float edgeTwist(SeamLayout var0, int var1, int var2, Vector3f var3) {
      Quaternionf var4 = SeamInteraction.motionRotation(var0.motion(var1, var2));
      Vector3f var5 = new Vector3f(var3).add(0.0F, 1.0F, 0.0F).normalize();
      Quaternionf var6 = new Quaternionf().rotationTo(new Vector3f(0.0F, 1.0F, 0.0F), var5);
      Quaternionf var7 = new Quaternionf().rotationTo(new Vector3f(0.0F, 1.0F, 0.0F), var4.transform(new Vector3f(var5)));
      Vector3f var8 = var7.conjugate().mul(var4).mul(var6).transform(new Vector3f(1.0F, 0.0F, 0.0F));
      return (float)Math.atan2(-var8.z, var8.x);
   }
}
