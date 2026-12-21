package dev.cubism.client;

import dev.cubism.client.compat.BarrelRoll;
import dev.cubism.cube.CelestialPose;
import dev.cubism.cube.HollowTerrain;
import dev.cubism.cube.SeamLayout;
import dev.cubism.debug.LoadTrace;
import dev.cubism.gravity.GravityEntityAccess;
import dev.cubism.gravity.GravityLock;
import dev.cubism.gravity.HollowGravity;
import dev.cubism.seam.SeamCrossing;
import dev.cubism.seam.SeamInteraction;
import java.io.IOException;
import java.io.PrintWriter;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayDeque;
import java.util.Locale;
import java.util.function.Consumer;
import java.util.function.Supplier;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.SectionPos;
import net.minecraft.util.Mth;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;
import net.neoforged.fml.loading.FMLPaths;
import org.joml.Quaternionf;
import org.joml.Vector3f;
import org.jspecify.annotations.Nullable;

public final class CubeFlight {
   private static final float EASE_TICKS = 8.0F;
   private static final double TILT_OFF_RADIUS = 2.0;
   private static final float MAX_PITCH = 89.9F;
   private static float weight;
   private static float weightO;
   private static float wideWeight;
   private static float wideWeightO;
   private static float lockWeight;
   private static float lockWeightO;
   private static final Quaternionf lastLocked = new Quaternionf();
   private static boolean hasLastLocked;
   private static boolean inFrame;
   private static final Quaternionf physicsFrame = new Quaternionf();
   private static float worldYRot;
   private static float worldXRot;
   private static final Quaternionf orientation = new Quaternionf();
   private static final Quaternionf orientationO = new Quaternionf();
   private static float spaceGravityAuthority;
   private static boolean spaceView;
   private static boolean gravityView;
   private static @Nullable LocalPlayer lastGravityPlayer;
   private static int lastRegion = -1;
   private static @Nullable SeamLayout lastGrid;
   private static final Quaternionf lastView = new Quaternionf();
   private static final ArrayDeque<String> RECENT_TICKS = new ArrayDeque<>();
   private static int traceTicksLeft;
   private static Vec3 viewOffset = Vec3.ZERO;
   private static Vec3 viewOffsetO = Vec3.ZERO;
   private static double groundY;
   private static int viewFace = -1;
   private static final double VIEW_EASE = 0.35;
   private static final double VIEW_MAX_LAG = 1.0;
   private static final Vector3f lastUp = new Vector3f(0.0F, 1.0F, 0.0F);
   private static int lastUpFace = -1;
   private static final float SEAM_CARRY_MIN_COS = 0.866F;
   private static float glideRoll;
   private static float glideRollO;
   private static final float GLIDE_ROLL_KEEP = 0.9F;
   private static Vec3 lastPosition = Vec3.ZERO;
   private static final double TELEPORT_DISTANCE = 8.0;
   private static final Vector3f screenUp = new Vector3f(0.0F, 1.0F, 0.0F);
   private static final Vector3f screenUpO = new Vector3f(0.0F, 1.0F, 0.0F);
   private static final Vector3f syncedLook = new Vector3f(0.0F, 0.0F, 1.0F);
   private static CubeFlight.ScreenUp screenUpState = CubeFlight.ScreenUp.NONE;
   private static final float WOBBLE_TICKS = 100.0F;
   private static final float WOBBLE_DEGREES = 5.0F;
   private static PrintWriter lookLog;
   private static int lookTicksLeft;

   private CubeFlight() {
   }

   private static void tickViewY(LocalPlayer var0, boolean var1) {
      SeamLayout var2 = SeamLayout.of(var0);
      int var3 = var2 == null ? -1 : SeamInteraction.regionFace(var2, var0.getX(), var0.getZ());
      double var4 = var0.getY();
      viewOffsetO = viewOffset;
      if (var3 != viewFace && var3 >= 0 && viewFace >= 0) {
         int[] var6 = var2.motion(viewFace, var3);
         viewOffset = SeamInteraction.rotate(var6, viewOffset);
         viewOffsetO = SeamInteraction.rotate(var6, viewOffsetO);
         groundY = Double.POSITIVE_INFINITY;
         traceLine(
            String.format(
               Locale.ROOT,
               "  view: face %d -> %d ground=%b y=%.2f offset=%.2f %.2f %.2f",
               viewFace,
               var3,
               var0.onGround(),
               var4,
               viewOffset.x,
               viewOffset.y,
               viewOffset.z
            )
         );
      }

      if (var0.onGround()) {
         groundY = var4;
      }

      boolean var10 = var1 && wideWeightO >= 1.0F;
      if (var0.isPassenger() || var3 < 0 || viewFace < 0 || var10) {
         viewOffset = Vec3.ZERO;
         viewOffsetO = Vec3.ZERO;
         groundY = var4;
      } else if (var0.isFallFlying()) {
         viewOffset = viewOffset.scale(0.65);
         groundY = var4;
      } else {
         Vec3 var7 = new Vec3(0.0, var0.onGround() ? 0.0 : Math.min(0.0, groundY - var4), 0.0);
         Vec3 var8 = viewOffset.subtract(0.0, var4 - var0.yo, 0.0);
         Vec3 var9 = var8.add(var7.subtract(var8).scale(0.35)).subtract(var7);
         viewOffset = var7.add(var9.length() > 1.0 ? var9.scale(1.0 / var9.length()) : var9);
      }

      viewFace = var3;
   }

   public static void tick(LocalPlayer var0) {
      weightO = weight;
      wideWeightO = wideWeight;
      lockWeightO = lockWeight;
      SeamLayout var1 = SeamLayout.of(var0);
      boolean var2 = var1 != null && var0.getAbilities().flying && !var0.isFallFlying() && !var0.isPassenger();
      wideWeight = spaceView ? (var2 ? 1.0F : 0.0F) : Mth.clamp(wideWeight + (var2 ? 1.0F : -1.0F) / 8.0F, 0.0F, 1.0F);
      boolean var3 = var1 != null && GravityLock.locked(var0);
      lockWeight = Mth.clamp(lockWeight + (var3 ? 1.0F : -1.0F) / 8.0F, 0.0F, 1.0F);
      if (var3) {
         lastLocked.set(lockedFrame(var1, var0));
         hasLastLocked = true;
      }

      boolean var4 = SeamLayout.of(var0) != null && SeamCrossing.flies(var0);
      weight = Mth.clamp(weight + (var4 ? 1.0F : -1.0F) / 8.0F, 0.0F, 1.0F);
      if (var4 || !var0.isPassenger() && !var0.isSpectator() || SeamCrossing.ridden(var0.getRootVehicle()) == var0) {
         cross(var0, var4);
      }

      tickGravityFrame(var0, var3);
      tickViewY(var0, var4);
      carryLook(var0);
      traceTick(var0);
      traceLook(var0);
   }

   private static boolean teleported(SeamLayout var0, int var1, int var2, Vec3 var3) {
      Vec3 var4 = lastPosition;
      if (var2 != var1) {
         int[] var5 = var0.motion(var1, var2);
         if (var5[4] == -1 && var1 != SeamLayout.SPACE && var2 != SeamLayout.SPACE) {
            return true;
         }

         var4 = new Vec3(
            var5[0] * var4.x + var5[1] * var4.y + var5[2] * var4.z + var5[9],
            var5[3] * var4.x + var5[4] * var4.y + var5[5] * var4.z + var5[10],
            var5[6] * var4.x + var5[7] * var4.y + var5[8] * var4.z + var5[11]
         );
      }

      return var4.distanceToSqr(var3) > 64.0;
   }

   private static void carryLook(LocalPlayer var0) {
      glideRollO = glideRoll;
      glideRoll *= 0.9F;
      SeamLayout var1 = SeamLayout.of(var0);
      int var2 = var1 == null ? -1 : SeamInteraction.regionFace(var1, var0.getX(), var0.getZ());
      Quaternionf var3 = viewFrame(var0, 1.0F);
      Vector3f var4 = var3.transform(new Vector3f(0.0F, 1.0F, 0.0F));
      Vector3f var5 = new Vector3f(lastUp);
      int var6 = lastUpFace;
      lastUp.set(var4);
      lastUpFace = var2;
      if (!inFrame && var2 >= 0) {
         if (BarrelRoll.rolling(var0)) {
            screenUpState = CubeFlight.ScreenUp.NONE;
            glideRoll = 0.0F;
            glideRollO = 0.0F;
         } else {
            boolean var7 = screenUpState == CubeFlight.ScreenUp.TILTED && isIdentity(var3);
            Vec3 var8 = var0.position();
            boolean var9 = var6 < 0 || !gravityView && teleported(var1, var6, var2, var8);
            lastPosition = var8;
            if (var9) {
               screenUpState = CubeFlight.ScreenUp.NONE;
            }

            syncScreenUp(var0, var3);
            if (var9 && !gravityView) {
               upright(screenUp, syncedLook, var3);
               lastUp.set(var4);
            }

            screenUpO.set(screenUp);
            if (gravityView) {
               SpaceGravityFrame.alignScreenUp(screenUp, syncedLook, var4);
            } else if (!var9 && !var7) {
               if (var2 != var6) {
                  int[] var10 = var1.motion(var6, var2);
                  var5.set(
                     var10[0] * var5.x + var10[1] * var5.y + var10[2] * var5.z,
                     var10[3] * var5.x + var10[4] * var5.y + var10[5] * var5.z,
                     var10[6] * var5.x + var10[7] * var5.y + var10[8] * var5.z
                  );
               }

               if (!(var5.distanceSquared(var4) < 1.0E-12F)) {
                  if (var0.isFallFlying()) {
                     Vector3f var15 = new Vector3f(screenUp);
                     upright(screenUp, syncedLook, var3);
                     glideRoll = glideRoll + (float)Math.atan2(new Vector3f(screenUp).cross(var15).dot(syncedLook), screenUp.dot(var15));
                  } else if (var2 == var6 || !(var5.dot(var4) < 0.866F)) {
                     float var14 = var0.getYRot();
                     float var11 = var0.getXRot();
                     Quaternionf var12 = new Quaternionf().rotationTo(var5, var4);
                     Vector3f var13 = var12.transform(look(var14, var11));
                     var0.setYRot(yaw(var13, var14));
                     var0.setXRot(pitch(var13));
                     var0.yBob = var0.yBob + (var0.getYRot() - var14);
                     var0.xBob = var0.xBob + (var0.getXRot() - var11);
                     var0.yHeadRot = var0.yHeadRot + (var0.getYRot() - var14);
                     var0.yBodyRot = var0.yBodyRot + (var0.getYRot() - var14);
                     var12.transform(screenUp);
                     syncedLook.set(look(var0.getYRot(), var0.getXRot()));
                     upright(screenUp, syncedLook, var3);
                  }
               }
            }
         }
      }
   }

   private static void yawToScreenHeading(LocalPlayer var0) {
      float var1 = var0.getYRot();
      float var2 = yaw(heading(look(var1, var0.getXRot()), new Quaternionf()), var1) - var1;
      var0.setYRot(var1 + var2);
      var0.yRotO += var2;
      swayHand(var0, var2, 0.0F);
   }

   private static void swayHand(LocalPlayer var0, float var1, float var2) {
      var0.yBob += var1;
      var0.yBobO += var1;
      var0.xBob += var2;
      var0.xBobO += var2;
   }

   private static Vector3f faceScreenUp(float var0, float var1) {
      return new Quaternionf()
         .rotationYXZ((float) Math.PI - var0 * (float) (Math.PI / 180.0), -var1 * (float) (Math.PI / 180.0), 0.0F)
         .transform(new Vector3f(0.0F, 1.0F, 0.0F));
   }

   private static void syncScreenUp(LocalPlayer var0, Quaternionf var1) {
      boolean var2 = !gravityView && isIdentity(var1);
      if (var2 && screenUpState == CubeFlight.ScreenUp.TILTED) {
         yawToScreenHeading(var0);
      }

      Vector3f var3 = look(var0.getYRot(), var0.getXRot());
      if (screenUpState == CubeFlight.ScreenUp.NONE || var2) {
         screenUp.set(faceScreenUp(var0.getYRot(), var0.getXRot()));
         screenUpO.set(faceScreenUp(var0.yRotO, var0.xRotO));
      } else if (!var3.equals(syncedLook, 1.0E-6F)) {
         new Quaternionf().rotationTo(syncedLook, var3).transform(screenUp);
         if (!gravityView) {
            upright(screenUp, var3, var1);
         }
      }

      syncedLook.set(var3);
      screenUpState = var2 ? CubeFlight.ScreenUp.FLAT : CubeFlight.ScreenUp.TILTED;
   }

   private static void upright(Vector3f var0, Vector3f var1, Quaternionf var2) {
      Vector3f var3 = var2.transform(new Vector3f(0.0F, 1.0F, 0.0F));
      float var4 = var3.dot(var1);
      if (Math.abs(var4) < 0.985F) {
         var0.set(var3).fma(-var4, var1).normalize();
      } else {
         var0.fma(-var0.dot(var1), var1).normalize();
      }
   }

   private static Vector3f heading(Vector3f var0, Quaternionf var1) {
      Vector3f var2 = var1.transform(new Vector3f(0.0F, 1.0F, 0.0F));
      float var3 = var0.dot(var2);
      Vector3f var4 = new Vector3f(var0).mul(screenUp.dot(var2)).fma(-var3, screenUp);
      if (var4.lengthSquared() < 1.0E-6F) {
         var4.set(var0).fma(-var3, var2);
      }

      return var4.normalize();
   }

   public static Vector3f screenUp(LocalPlayer var0, float var1) {
      syncScreenUp(var0, viewFrame(var0, 1.0F));
      return new Vector3f(screenUpO).lerp(screenUp, var1);
   }

   public static float glideRoll(float var0) {
      return Mth.lerp(var0, glideRollO, glideRoll);
   }

   public static float steadfastWobble(LocalPlayer var0, float var1) {
      MobEffectInstance var2 = var0.getEffect(GravityLock.STEADFAST);
      if (var2 != null && !var2.isAmbient() && !var2.isInfiniteDuration()) {
         float var3 = var2.getDuration() - var1;
         if (var3 >= 100.0F) {
            return 0.0F;
         }

         float var4 = 1.0F - Math.max(var3, 0.0F) / 100.0F;
         return var4 * 5.0F * (float) (Math.PI / 180.0) * Mth.sin((var0.tickCount + var1) * (float) (Math.PI * 2) / 20.0F);
      } else {
         return 0.0F;
      }
   }

   public static Vector3f vanillaScreenUp(float var0, float var1) {
      return faceScreenUp(var0, var1);
   }

   public static void traceLine(String var0) {
      if (ClientConfig.traceLook && lookLog != null && lookTicksLeft > 0) {
         lookLog.println(var0);
      }
   }

   private static void traceLook(LocalPlayer var0) {
      if (ClientConfig.traceLook) {
         Quaternionf var1 = viewFrame(var0, 1.0F);
         if (isIdentity(var1) && !BarrelRoll.rolling(var0) && !var0.hasEffect(GravityLock.STEADFAST)) {
            if (lookTicksLeft <= 0) {
               if (lookLog != null) {
                  lookLog.flush();
               }

               return;
            }

            lookTicksLeft--;
         } else {
            lookTicksLeft = 20;
         }

         try {
            if (lookLog == null) {
               Path var2 = FMLPaths.GAMEDIR.get().resolve("logs").resolve("cubism-look.log");
               lookLog = new PrintWriter(Files.newBufferedWriter(var2), false);
            }

            SeamLayout var7 = SeamLayout.of(var0);
            int var3 = var7 == null ? -1 : SeamInteraction.regionFace(var7, var0.getX(), var0.getZ());
            float[] var4 = anglesIn(var1, var0.getYRot(), var0.getXRot());
            Vec3 var5 = var0.getDeltaMovement();
            lookLog.println(
               String.format(
                  Locale.ROOT,
                  "t=%d face=%d pos=%.2f %.2f %.2f yaw=%.1f pitch=%.1f roll=%.1f airYaw=%.1f airPitch=%.1f moveYaw=%.1f tilt=%.1f vel=%.3f %.3f %.3f move=%s ground=%b viewY=%.2f lag=%.2f %.2f %.2f groundY=%.2f lock=%s fly=%b glide=%b sneak=%b",
                  var0.tickCount,
                  var3,
                  var0.getX(),
                  var0.getY(),
                  var0.getZ(),
                  var0.getYRot(),
                  var0.getXRot(),
                  BarrelRoll.roll(var0),
                  var4[0],
                  var4[1],
                  moveYaw(var0),
                  Math.toDegrees(var1.angle()),
                  var5.x,
                  var5.y,
                  var5.z,
                  var0.input.getMoveVector(),
                  var0.onGround(),
                  var0.getY() + viewOffset.y,
                  viewOffset.x,
                  viewOffset.y,
                  viewOffset.z,
                  groundY,
                  var0.hasEffect(GravityLock.STEADFAST) ? var0.getEffect(GravityLock.STEADFAST).getAmplifier() : "none",
                  var0.getAbilities().flying,
                  var0.isFallFlying(),
                  var0.isShiftKeyDown()
               )
            );
         } catch (IOException var6) {
            lookLog = null;
         }
      }
   }

   private static void traceTick(LocalPlayer var0) {
      if (LoadTrace.active()) {
         Quaternionf var1 = viewFrame(var0, 1.0F);
         Vec3 var2 = var0.getDeltaMovement();
         String var3 = String.format(
            Locale.ROOT,
            "  tick pos=%.3f %.3f %.3f vel=%.3f %.3f %.3f yaw=%.1f pitch=%.1f ground=%b tilt=%.1f",
            var0.getX(),
            var0.getY(),
            var0.getZ(),
            var2.x,
            var2.y,
            var2.z,
            var0.getYRot(),
            var0.getXRot(),
            var0.onGround(),
            Math.toDegrees(var1.angle())
         );
         Entity var4 = var0.getVehicle();
         if (var4 != null) {
            LoadTrace.event(
               var3
                  + String.format(
                     Locale.ROOT,
                     " vehicle=%d %.3f %.3f %.3f rot=%.1f %.1f",
                     var4.getId(),
                     var4.getX(),
                     var4.getY(),
                     var4.getZ(),
                     var4.getYRot(),
                     var4.getXRot()
                  )
            );
         } else if (traceTicksLeft > 0) {
            traceTicksLeft--;
            LoadTrace.event(var3);
         } else {
            RECENT_TICKS.addLast(var3);
            if (RECENT_TICKS.size() > 10) {
               RECENT_TICKS.removeFirst();
            }
         }
      }
   }

   public static Quaternionf frame(Entity var0, float var1) {
      SeamLayout var2 = SeamLayout.of(var0);
      if (var0 == lastGravityPlayer && gravityView && var2 == lastGrid) {
         return gravityFrame(var1);
      } else {
         float var3 = Mth.lerp(var1, weightO, weight);
         if (var2 != null && var0 instanceof LocalPlayer && !(var3 <= 0.0F)) {
            Vec3 var4 = var0.getPosition(var1).add(0.0, var0.getBbHeight() / 2.0, 0.0);
            return withLock(var2, var0, var1, () -> frameAt(var2, var4, var3, radiusAt(var2, var4, var2.gravity.turnRadius(), var1)));
         } else {
            return new Quaternionf();
         }
      }
   }

   private static double radiusAt(SeamLayout var0, Vec3 var1, double var2, float var4) {
      float var5 = Mth.lerp(var4, wideWeightO, wideWeight);
      return var5 <= 0.0F ? var2 : Mth.lerp(var5, var2, flightRadiusAt(var0, var1, var2));
   }

   private static double flightRadiusAt(SeamLayout var0, Vec3 var1, double var2) {
      int var4 = SeamInteraction.regionFace(var0, var1.x, var1.z);
      if (var4 < 0) {
         return var2;
      }

      Vec3 var5 = var0.cubeOffset(var4, var1.x, var1.y, var1.z);
      double var6 = Math.max(Math.abs(var5.x), Math.max(Math.abs(var5.y), Math.abs(var5.z)));
      return var0.gravity.flightRadius(var6);
   }

   private static Quaternionf withLock(SeamLayout var0, Entity var1, float var2, Supplier<Quaternionf> var3) {
      boolean var4 = GravityLock.locked(var1);
      float var5 = var1 instanceof LocalPlayer ? Mth.lerp(var2, lockWeightO, lockWeight) : (var4 ? 1.0F : 0.0F);
      if (!(var5 <= 0.0F) && (var4 || hasLastLocked)) {
         Quaternionf var6 = var4 ? lockedFrame(var0, var1) : new Quaternionf(lastLocked);
         return var5 >= 1.0F ? var6 : ((Quaternionf)var3.get()).slerp(var6, var5 * var5 * (3.0F - 2.0F * var5));
      } else {
         return (Quaternionf)var3.get();
      }
   }

   private static Quaternionf frameAt(SeamLayout var0, Vec3 var1, float var2, double var3) {
      if (var2 <= 0.0F) {
         return new Quaternionf();
      }

      Quaternionf var5 = new Quaternionf();
      ClientLevel var6 = Minecraft.getInstance().level;
      Vec3 var7 = var0.gravity.pullAt(var1.x, var1.y, var1.z, var3, var6.getGameTime());
      if (var7 != null && var7.lengthSqr() > 1.0E-6) {
         var5.rotationTo(0.0F, 1.0F, 0.0F, (float)(-var7.x), (float)(-var7.y), (float)(-var7.z));
      }

      return new Quaternionf().slerp(var5, var2 * var2 * (3.0F - 2.0F * var2));
   }

   private static Quaternionf gravityFrame(float var0) {
      return new Quaternionf(orientationO).slerp(orientation, var0);
   }

   private static void tickGravityFrame(LocalPlayer var0, boolean var1) {
      SeamLayout var2 = SeamLayout.of(var0);
      Vec3 var3 = var0.getBoundingBox().getCenter();
      int var4 = var2 == null ? -1 : var2.regionAt(Mth.floor(var3.x), Mth.floor(var3.z));
      boolean var5 = var0 == lastGravityPlayer && var2 == lastGrid && lastRegion >= 0;
      boolean var6 = var4 >= 0 && !var0.isPassenger() && !BarrelRoll.rolling(var0);
      boolean var7 = var6 && var4 == SeamLayout.SPACE && !var1;
      Vec3 var8 = var6 && !var1 ? SeamCrossing.spacePull(var2, var0) : null;
      boolean var9 = var7 || var8 != null;
      boolean var10 = var5 && gravityView;
      spaceView = var7;
      gravityView = var9 || var6 && var10;
      lastGravityPlayer = var0;
      if (gravityView) {
         if (!var10) {
            orientation.set(var5 ? lastView : new Quaternionf());
         }

         if (var5 && lastRegion != var4) {
            orientation.premul(SeamInteraction.motionRotation(var2.motion(lastRegion, var4)));
         }

         orientationO.set(orientation);
         if (var9) {
            spaceGravityAuthority = var8 == null ? 0.0F : SpaceGravityFrame.authority(var8);
            if (var8 != null) {
               SpaceGravityFrame.align(orientation, var8, spaceGravityAuthority);
            }
         } else {
            Quaternionf var11 = withLock(var2, var0, 1.0F, () -> freeViewFrame(var2, var0, 1.0F));
            boolean var12 = SpaceGravityFrame.approach(orientation, var11);
            if (var12
               && SpaceGravityFrame.sameRotation(orientationO, var11)
               && SpaceGravityFrame.screenSettled(screenUp, look(var0.getYRot(), var0.getXRot()), var11.transform(new Vector3f(0.0F, 1.0F, 0.0F)))) {
               gravityView = false;
            }
         }
      }

      lastGrid = var2;
      lastRegion = var4;
      lastView.set(viewFrame(var0, 1.0F));
   }

   public static void carrySpaceHandoff(
      LocalPlayer var0, CelestialPose var1, CelestialPose var2, Vec3 var3, Vec3 var4, Vec3 var5, Quaternionf var6, float var7, float var8
   ) {
      Quaternionf var9 = new Quaternionf().setFromNormalized(var2.localFrom(var1)).normalize();
      orientation.set(var6).premul(var9);
      orientationO.set(orientation);
      lastView.set(orientation);
      spaceView = true;
      gravityView = true;
      lastGravityPlayer = var0;
      lastGrid = SeamLayout.of(var0);
      lastRegion = SeamLayout.SPACE;
      lastUpFace = SeamLayout.SPACE;
      viewFace = SeamLayout.SPACE;
      viewOffset = Vec3.ZERO;
      viewOffsetO = Vec3.ZERO;
      lastPosition = var0.position();
      orientation.transform(lastUp.set(0.0F, 1.0F, 0.0F));
      Vector3f var10 = var9.transform(look(var7, var8));
      float var11 = yaw(var10, var0.getYRot());
      float var12 = pitch(var10);
      var0.setYRot(var11);
      var0.setXRot(var12);
      var0.setOldPosAndRot();
      var0.yBob = var0.yBobO = var11;
      var0.xBob = var0.xBobO = var12;
      var0.yHeadRot = var0.yHeadRotO = var11;
      var0.yBodyRot = var0.yBodyRotO = var11;
      syncedLook.set(var10);
      var9.transform(screenUp);
      screenUp.fma(-screenUp.dot(var10), var10);
      if (screenUp.lengthSquared() < 1.0E-6F || screenUpState == CubeFlight.ScreenUp.NONE) {
         var9.transform(faceScreenUp(var7, var8), screenUp);
      }

      screenUp.normalize();
      screenUpO.set(screenUp);
      screenUpState = CubeFlight.ScreenUp.TILTED;
      var0.setDeltaMovement(var2.toLocalVelocity(var4, var1.toSpaceVelocity(var3, var5)));
   }

   public static float spaceTurnTicks(float var0) {
      return 1.5F * var0 / SpaceGravityFrame.MAX_RADIANS_PER_TICK;
   }

   public static boolean carriesGravityView(Entity var0) {
      return var0 == lastGravityPlayer && gravityView && SeamLayout.of(var0) == lastGrid;
   }

   static void clearGravityView() {
      lastGravityPlayer = null;
      lastGrid = null;
      lastRegion = -1;
      lastUpFace = -1;
      gravityView = false;
      spaceView = false;
      screenUpState = CubeFlight.ScreenUp.NONE;
   }

   private static boolean isIdentity(Quaternionf var0) {
      return Math.abs(var0.x) < 1.0E-6F && Math.abs(var0.y) < 1.0E-6F && Math.abs(var0.z) < 1.0E-6F;
   }

   public static Vector3f look(float var0, float var1) {
      Vec3 var2 = Vec3.directionFromRotation(var1, var0);
      return new Vector3f((float)var2.x, (float)var2.y, (float)var2.z);
   }

   private static float yaw(Vector3f var0, float var1) {
      return var0.x * var0.x + var0.z * var0.z < 1.0E-6F ? var1 : var1 + Mth.wrapDegrees((float)Math.toDegrees(Math.atan2(-var0.x, var0.z)) - var1);
   }

   private static float pitch(Vector3f var0) {
      return (float)Math.toDegrees(Math.asin(Mth.clamp(-var0.y, -1.0F, 1.0F)));
   }

   private static float pitchFromUp(Vector3f var0, Vector3f var1) {
      return (float)Math.toDegrees(Math.asin(Mth.clamp(-var0.dot(var1), -1.0F, 1.0F)));
   }

   public static float[] anglesIn(Quaternionf var0, float var1, float var2) {
      Vector3f var3 = new Quaternionf(var0).conjugate().transform(look(var1, var2));
      return new float[]{yaw(var3, var1), pitch(var3)};
   }

   public static Quaternionf viewFrame(Entity var0, float var1) {
      SeamLayout var2 = SeamLayout.of(var0);
      if (var2 != null && (!(var0 instanceof LocalPlayer) || !BarrelRoll.rolling(var0))) {
         if (var0 == lastGravityPlayer && gravityView && var2 == lastGrid) {
            return gravityFrame(var1);
         }

         if (!(var0 instanceof LocalPlayer) && HollowTerrain.hasMass(var2) && !GravityLock.locked(var0)) {
            Vec3 var3 = var0.getPosition(var1).add(0.0, var0.getBbHeight() / 2.0, 0.0);
            int var4 = SeamInteraction.regionFace(var2, var3.x, var3.z);
            Vec3 var5 = HollowGravity.inStorage(var0.level(), var2, var4, var3, var0.level().getGameTime());
            float var6 = SpaceGravityFrame.authority(var5);
            if (var6 > 0.0F) {
               Vec3 var7 = var5.normalize();
               return new Quaternionf().slerp(new Quaternionf().rotationTo(0.0F, 1.0F, 0.0F, (float)(-var7.x), (float)(-var7.y), (float)(-var7.z)), var6);
            } else {
               return new Quaternionf();
            }
         } else {
            return withLock(var2, var0, var1, () -> freeViewFrame(var2, var0, var1));
         }
      } else {
         return new Quaternionf();
      }
   }

   private static Quaternionf freeViewFrame(SeamLayout var0, Entity var1, float var2) {
      Vec3 var3 = var1.getPosition(var2).add(0.0, var1.getBbHeight() / 2.0, 0.0);
      double var4 = var0.gravity.turnRadius();
      if (!(var1 instanceof LocalPlayer)) {
         return frameAt(var0, var3, 1.0F, var4);
      }

      boolean var6 = ClientConfig.edgeCameraTilt();
      Quaternionf var7 = frameAt(var0, var3.add(viewOffsetO.lerp(viewOffset, var2)), 1.0F, var6 ? var4 : 2.0);
      float var8 = Mth.lerp(var2, wideWeightO, wideWeight);
      float var9 = var6 ? var8 : flightWeight(var2);
      if (var9 <= 0.0F) {
         return var7;
      }

      Quaternionf var10 = frameAt(var0, var3, 1.0F, var8 > 0.0F ? flightRadiusAt(var0, var3, var4) : var4);
      return var7.slerp(var10, var9 * var9 * (3.0F - 2.0F * var9));
   }

   private static Quaternionf lockedFrame(SeamLayout var0, Entity var1) {
      if (SeamInteraction.regionFace(var0, var1.getX(), var1.getZ()) != SeamLayout.SPACE) {
         return new Quaternionf();
      }

      Vec3 var2 = var0.faceDown(GravityLock.lockFace(var0, var1));
      return new Quaternionf().rotationTo(0.0F, 1.0F, 0.0F, (float)(-var2.x), (float)(-var2.y), (float)(-var2.z));
   }

   public static float flightWeight(float var0) {
      return Mth.lerp(var0, weightO, weight);
   }

   public static boolean turn(LocalPlayer var0, double var1, double var3) {
      Quaternionf var5 = viewFrame(var0, 1.0F);
      if (isIdentity(var5) && !gravityView) {
         return false;
      }

      if (var1 == 0.0 && var3 == 0.0) {
         return true;
      }

      float var6 = (float)var1 * 0.15F;
      float var7 = (float)var3 * 0.15F;
      syncScreenUp(var0, var5);
      Vector3f var8 = look(var0.getYRot(), var0.getXRot());
      Vector3f var9 = var5.transform(new Vector3f(0.0F, 1.0F, 0.0F));
      float var10 = gravityView ? pitchFromUp(var8, var9) : (float)Math.toDegrees(Math.atan2(-var8.dot(var9), screenUp.dot(var9)));
      float var11 = gravityView ? Mth.clamp(var10, -89.9F, 89.9F) : var10;
      float var12 = Mth.clamp(var11 + var7, -89.9F, 89.9F) - var11;
      float var13 = spaceView ? (var7 - var12) * (1.0F - spaceGravityAuthority) : 0.0F;
      var12 += var13;
      Vector3f var14 = new Vector3f(screenUp).cross(var8).normalize();
      Quaternionf var15 = new Quaternionf()
         .rotationAxis(-var6 * (float) (Math.PI / 180.0), var9)
         .mul(new Quaternionf().rotationAxis(var12 * (float) (Math.PI / 180.0), var14));
      Vector3f var16 = var15.transform(new Vector3f(var8));
      Vector3f var17 = var15.transform(look(var0.yRotO, var0.xRotO));
      var15.transform(screenUp);
      var15.transform(screenUpO);
      if (var13 != 0.0F) {
         Quaternionf var18 = new Quaternionf().rotationAxis(var13 * (float) (Math.PI / 180.0), var14);
         orientation.premul(var18);
         orientationO.premul(var18);
      }

      float var21 = yaw(var16, var0.getYRot());
      float var19 = pitch(var16);
      swayHand(var0, var21 - var0.getYRot() - var6, var19 - var0.getXRot() - var12);
      var0.setYRot(var21);
      var0.setXRot(var19);
      var0.yRotO = yaw(var17, var21);
      var0.xRotO = pitch(var17);
      syncedLook.set(look(var0.getYRot(), var0.getXRot()));
      return true;
   }

   public static float moveYaw(LocalPlayer var0) {
      Quaternionf var1 = viewFrame(var0, 1.0F);
      if (!inFrame && !isIdentity(var1)) {
         syncScreenUp(var0, var1);
         return yaw(heading(look(var0.getYRot(), var0.getXRot()), var1), var0.getYRot());
      } else {
         return var0.getYRot();
      }
   }

   public static @Nullable Quaternionf spaceMoveFrame(LocalPlayer var0) {
      SeamLayout var1 = SeamLayout.of(var0);
      if (!inFrame && var1 != null && SeamInteraction.regionFace(var1, var0.getX(), var0.getZ()) == SeamLayout.SPACE) {
         Quaternionf var2 = viewFrame(var0, 1.0F);
         return isIdentity(var2) ? null : var2;
      } else {
         return null;
      }
   }

   public static float yawInFrame(LocalPlayer var0, Quaternionf var1) {
      syncScreenUp(var0, var1);
      Vector3f var2 = new Quaternionf(var1).conjugate().transform(heading(look(var0.getYRot(), var0.getXRot()), var1));
      return yaw(var2, var0.getYRot());
   }

   public static Vec3 fromFrame(Quaternionf var0, Vec3 var1) {
      return turn(var0, var1);
   }

   public static boolean enterFrame(LocalPlayer var0) {
      Quaternionf var1 = frame(var0, 1.0F);
      if (SeamCrossing.flies(var0) && !isIdentity(var1)) {
         physicsFrame.set(var1);
         worldYRot = var0.getYRot();
         worldXRot = var0.getXRot();
         syncScreenUp(var0, viewFrame(var0, 1.0F));
         Quaternionf var2 = new Quaternionf(var1).conjugate();
         Vector3f var3 = look(worldYRot, worldXRot);
         Vector3f var4 = var2.transform(heading(var3, var1));
         var0.setDeltaMovement(turn(var2, var0.getDeltaMovement()));
         var0.setYRot(yaw(var4, worldYRot));
         var0.setXRot(pitch(var2.transform(var3)));
         inFrame = true;
         return true;
      } else {
         return false;
      }
   }

   public static void leaveFrame(LocalPlayer var0) {
      inFrame = false;
      var0.setDeltaMovement(turn(physicsFrame, var0.getDeltaMovement()));
      var0.setYRot(worldYRot);
      var0.setXRot(worldXRot);
   }

   public static boolean inFrame() {
      return inFrame;
   }

   public static void moveInFaceFrame(LocalPlayer var0, Vec3 var1, Consumer<Vec3> var2) {
      float var3 = var0.getYRot();
      float var4 = var0.getXRot();
      leaveFrame(var0);

      try {
         var2.accept(turn(physicsFrame, var1));
      } finally {
         var0.setDeltaMovement(turn(new Quaternionf(physicsFrame).conjugate(), var0.getDeltaMovement()));
         var0.setYRot(var3);
         var0.setXRot(var4);
         inFrame = true;
      }
   }

   public static Vec3 upInFrame(LocalPlayer var0, Vec3 var1) {
      return turn(frame(var0, 1.0F), var1);
   }

   public static Vec3 eyePosition(Entity var0, float var1, Vec3 var2) {
      Quaternionf var3 = viewFrame(var0, var1);
      if (isIdentity(var3)) {
         return var2;
      }

      float var4 = var0.getBbHeight() / 2.0F;
      Vector3f var5 = var3.transform(new Vector3f(0.0F, var0.getEyeHeight() - var4, 0.0F));
      return SeamCrossing.clearEye(var0, var2, var0.getPosition(var1).add(var5.x, var4 + var5.y, var5.z));
   }

   public static Vec3 inAirFrame(LocalPlayer var0, Vec3 var1) {
      return turn(frame(var0, 1.0F).conjugate(), var1);
   }

   private static Vec3 turn(Quaternionf var0, Vec3 var1) {
      Vector3f var2 = var0.transform(new Vector3f((float)var1.x, (float)var1.y, (float)var1.z));
      return new Vec3(var2.x, var2.y, var2.z);
   }

   private static void cross(LocalPlayer var0, boolean var1) {
      SeamLayout var2 = SeamLayout.of(var0);
      if (var2 != null) {
         Entity var3 = var0.isPassenger() ? var0.getRootVehicle() : var0;
         Vec3 var4 = var3.getBoundingBox().getCenter();
         int var5 = SeamInteraction.regionFace(var2, var4.x, var4.z);
         int var6 = SeamCrossing.gravityFace(var2, var0);
         int var7 = var2.spaceHandoff(var5, var4.x, var4.y, var4.z, GravityLock.lockFace(var2, var0), 0.0);
         if (var7 < 0) {
            if (var5 == SeamLayout.SPACE) {
               return;
            }

            var7 = var6 >= 0 ? (var6 == var5 ? -1 : var6) : (GravityLock.locked(var0) ? -1 : var2.crossingFace(var4.x, var4.y, var4.z, 1.0));
            if (var7 < 0) {
               return;
            }

            var7 = var2.crossingTarget(var5, var7, var4.x, var4.y, var4.z);
         }

         if (var6 >= 0
            || var1
            || var7 == SeamLayout.SPACE
            || var5 == SeamLayout.SPACE
            || var2.crossingFace(var4.x, var4.y, var4.z, 3.0) >= 0
            || SeamCrossing.landsOn(var0.level(), (Entity)var3, SeamCrossing.turned(var2, (Entity)var3, var7).position())) {
            if (var7 == SeamLayout.SPACE
               || var5 == SeamLayout.SPACE
               || var6 < 0
               || !SeamCrossing.keepsHollowFrame(var2, var0)
               || GravityLock.locked(var0)
               || SpaceGravityFrame.prefersFace(viewFrame(var0, 1.0F), var2.motion(var5, var7))) {
               if (var7 == SeamLayout.SPACE) {
                  ((GravityEntityAccess)var0).cubism$setSpaceFace(var5);
                  ((GravityEntityAccess)var3).cubism$setSpaceFace(var5);
               }

               int[] var8 = var2.motion(var5, var7);
               SeamCrossing.Turned var9 = SeamCrossing.turned(var2, var0, var7);
               if (var3 != var0) {
                  float var10 = turnBody((Entity)var3, var8, SeamCrossing.turned(var2, (Entity)var3, var7));
                  if (var3 instanceof LivingEntity var11) {
                     var11.yBodyRot += var10;
                     var11.yBodyRotO += var10;
                     var11.yHeadRot += var10;
                     var11.yHeadRotO += var10;
                  }
               }

               turnPlayer(var0, var8, var9);
            }
         }
      }
   }

   public static void carriedAcross(LocalPlayer var0, int var1, int var2, double var3) {
      SeamLayout var5 = SeamLayout.of(var0);
      if (var5 != null) {
         int[] var6 = var5.motion(var1, var2);
         SeamCrossing.Turned var7 = SeamCrossing.turned(var5, var0, var2);
         Vec3 var8 = new Vec3(0.0, var3 - var0.getY(), 0.0);
         var7 = new SeamCrossing.Turned(SeamInteraction.move(var6, var0.position().add(var8)).subtract(var8), var7.velocity(), var7.yRot(), var7.xRot());
         turnPlayer(var0, var6, var7);
      }
   }

   private static void turnPlayer(LocalPlayer var0, int[] var1, SeamCrossing.Turned var2) {
      Vector3f var3 = turnLook(var1, look(var0.yRotO, var0.xRotO));
      turnBody(var0, var1, var2);
      ((ClientLevel)var0.level()).getChunkSource().updateViewCenter(SectionPos.blockToSectionCoord(var0.getX()), SectionPos.blockToSectionCoord(var0.getZ()));
      float var4 = var0.getYRot();
      float var5 = var0.getXRot();
      var0.yBob = var2.yRot() - Mth.wrapDegrees(var4 - var0.yBob);
      var0.yBobO = var2.yRot() - Mth.wrapDegrees(var4 - var0.yBobO);
      var0.xBob = var2.xRot() - (var5 - var0.xBob);
      var0.xBobO = var2.xRot() - (var5 - var0.xBobO);
      float var6 = var2.yRot() - var4;
      var0.yBodyRot += var6;
      var0.yBodyRotO += var6;
      var0.yHeadRot += var6;
      var0.yHeadRotO += var6;
      var0.setYRot(var2.yRot());
      var0.setXRot(var2.xRot());
      var0.yRotO = yaw(var3, var2.yRot());
      var0.xRotO = pitch(var3);
      screenUp.set(turnLook(var1, screenUp));
      screenUpO.set(turnLook(var1, screenUpO));
      syncedLook.set(look(var0.getYRot(), var0.getXRot()));
      if (LoadTrace.active()) {
         RECENT_TICKS.forEach(LoadTrace::event);
         RECENT_TICKS.clear();
         traceTicksLeft = 30;
      }
   }

   public static Quaternionf rolledView(float var0, float var1, float var2) {
      return new Quaternionf()
         .rotationYXZ((float) Math.PI - var0 * (float) (Math.PI / 180.0), -var1 * (float) (Math.PI / 180.0), -var2 * (float) (Math.PI / 180.0));
   }

   public static Vec3 timeFocus(Entity var0, float var1) {
      return var0.getPosition(var1).add(0.0, var0.getBbHeight() / 2.0, 0.0);
   }

   private static float turnBody(Entity var0, int[] var1, SeamCrossing.Turned var2) {
      double var3 = var0.getBbHeight() / 2.0;
      Vec3 var5 = SeamInteraction.move(var1, new Vec3(var0.xo, var0.yo + var3, var0.zo));
      Vec3 var6 = SeamInteraction.move(var1, new Vec3(var0.xOld, var0.yOld + var3, var0.zOld));
      Vec3 var7 = SeamInteraction.move(var1, new Vec3(var0.getX(), var0.getY() + var3, var0.getZ()));
      var0.setPos(var2.position());
      var0.setDeltaMovement(var2.velocity());
      Vec3 var8 = var2.position().subtract(var7.subtract(0.0, var3, 0.0));
      var0.xo = var5.x + var8.x;
      var0.yo = var5.y - var3 + var8.y;
      var0.zo = var5.z + var8.z;
      var0.xOld = var6.x + var8.x;
      var0.yOld = var6.y - var3 + var8.y;
      var0.zOld = var6.z + var8.z;
      if (var0 instanceof LocalPlayer) {
         return 0.0F;
      }

      float var9 = Mth.wrapDegrees(var2.yRot() - var0.getYRot());
      var0.setYRot(var2.yRot());
      var0.yRotO += var9;
      return var9;
   }

   private static Vector3f turnLook(int[] var0, Vector3f var1) {
      Vec3 var2 = SeamInteraction.rotate(var0, new Vec3(var1.x, var1.y, var1.z));
      return new Vector3f((float)var2.x, (float)var2.y, (float)var2.z);
   }

   private enum ScreenUp {
      NONE,
      FLAT,
      TILTED;
   }
}
