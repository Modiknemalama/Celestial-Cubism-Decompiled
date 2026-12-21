package dev.cubism.client.render;

import com.mojang.blaze3d.pipeline.RenderTarget;
import com.mojang.blaze3d.platform.NativeImage;
import com.mojang.blaze3d.platform.GlStateManager.DestFactor;
import com.mojang.blaze3d.platform.GlStateManager.SourceFactor;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.ByteBufferBuilder;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.MeshData;
import com.mojang.blaze3d.vertex.VertexFormat.Mode;
import dev.cubism.client.SeamClient;
import dev.cubism.cube.CelestialBody;
import dev.cubism.cube.CelestialPose;
import dev.cubism.cube.CelestialWorlds;
import dev.cubism.cube.PlanetDefinition;
import dev.cubism.cube.SeamLayout;
import dev.cubism.cube.SolarPrimary;
import dev.cubism.cube.SolarSystem;
import dev.cubism.end.EndPlanet;
import dev.cubism.time.CubeTime;
import dev.cubism.time.CubeTimeLevel;
import java.util.Arrays;
import java.util.Comparator;
import java.util.List;
import java.util.Objects;
import java.util.stream.Stream;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.ShaderInstance;
import net.minecraft.client.renderer.texture.DynamicTexture;
import net.minecraft.util.CubicSampler;
import net.minecraft.util.Mth;
import net.minecraft.util.FastColor.ARGB32;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.phys.Vec3;
import org.joml.FrustumIntersection;
import org.joml.Matrix3f;
import org.joml.Matrix4f;
import org.joml.Quaternionf;
import org.joml.Vector2f;
import org.joml.Vector2fc;
import org.joml.Vector3f;
import org.joml.Vector3fc;
import org.joml.Vector4f;
import org.joml.Vector4fc;
import org.jspecify.annotations.Nullable;

public final class CubeSky {
   private static final int TABLE_SIZE = 96;
   private static @Nullable CelestialMesh box;
   private static @Nullable DynamicTexture table;
   private static @Nullable SeamLayout paletteLayout;
   private static long paletteTick = Long.MIN_VALUE;
   private static boolean active;
   private static boolean planetMeshesVisible = true;
   private static boolean atmosphereVisible = true;
   private static boolean hasAtmosphere;
   private static @Nullable SeamLayout cameraGrid;
   private static final Matrix4f FRAME = new Matrix4f();
   private static final Vector3f SUN = new Vector3f();
   private static final Vector3f AIR_SUN = new Vector3f();
   private static Vec3 spaceCamera = Vec3.ZERO;
   private static CelestialPose cameraPose = CelestialPose.IDENTITY;
   private static double orbitTicks;
   private static final Matrix4f AIR_FRAME = new Matrix4f();
   private static final Matrix4f LEVEL_PROJECTION = new Matrix4f();
   private static final Matrix4f MODEL_VIEW = new Matrix4f();
   private static final Matrix4f SKY_CLIP = new Matrix4f();
   private static final Vector4f AIR_CORNER = new Vector4f();
   private static final Matrix4f PLANET_CLIP = new Matrix4f();
   private static final FrustumIntersection PLANET_FRUSTUM = new FrustumIntersection();
   private static final int SKY_SIDE_PLANES = 15;
   private static @Nullable SeamLayout airGrid;
   private static float airOrbit;
   private static final double ORBIT_START = 64.0;
   private static final double ORBIT_SPAN = 400.0;
   private static float orbit;
   private static float planetSkyEnd = 1.0F;
   private static float fogClear;
   private static final double FOG_CLEAR_SPAN = 20.0;
   private static float starMax;
   private static @Nullable Matrix3f celestial;
   private static final Matrix3f TILT = new Matrix3f();
   private static final Vector3f SURFACE_UP = new Vector3f(0.0F, 1.0F, 0.0F);
   private static final Matrix4f CUBE_FROM_FEET = new Matrix4f();
   private static final Vector3f LAST_CUBE_CAMERA = new Vector3f();
   private static final Vector2f PLANE_SCROLL = new Vector2f();
   private static final Vector3f VIEW_UP = new Vector3f(0.0F, 1.0F, 0.0F);
   private static boolean cubeLevel;
   private static float core;
   private static final Vector3f DAY_SKY = new Vector3f();
   private static float daySkyMax = 1.0E-4F;
   private static float centerY;
   private static final float SHADOW_REACH = 256.0F;
   private static final float REACH_STEP = 8.0F;
   private static final int REACH_DIRECTIONS = 8;

   private static double sq(double var0) {
      return var0 * var0;
   }

   private CubeSky() {
   }

   public static @Nullable Matrix3f celestial() {
      return celestial;
   }

   public static @Nullable Matrix3f tiltedCelestial() {
      return celestial == null ? null : new Matrix3f(TILT).mul(celestial);
   }

   public static float shadowLightSign() {
      if (celestial == null) {
         return 1.0F;
      }

      Vector3f var0 = celestial.getColumn(1, new Vector3f());
      Vector3f var1 = celestial.getColumn(2, new Vector3f());
      if (packLightIsSun(var0, var1, SURFACE_UP)) {
         return 1.0F;
      }

      Matrix3f var2 = CUBE_FROM_FEET.get3x3(new Matrix3f());
      Matrix3f var3 = new Matrix3f(var2).transpose();
      Vector3f var4 = CUBE_FROM_FEET.getTranslation(new Vector3f());
      Vector3f var5 = var2.transform(new Vector3f(SURFACE_UP));
      float var6 = Math.max(var4.distance(clampToCore(var4)), 1.0F);
      Vector3f var7 = var5.cross(Math.abs(var5.y) < 0.9F ? new Vector3f(0.0F, 1.0F, 0.0F) : new Vector3f(1.0F, 0.0F, 0.0F), new Vector3f()).normalize();
      Vector3f var8 = var5.cross(var7, new Vector3f());
      Vector3f var9 = new Vector3f();
      Vector3f var10 = new Vector3f();
      Vector3f var11 = new Vector3f();
      Vector3f var12 = new Vector3f();

      for (int var13 = 0; var13 < 8; var13++) {
         double var14 = var13 * 2.0 * Math.PI / 8.0;
         var9.set(var4);
         var10.set(var7).mul((float)Math.cos(var14)).fma((float)Math.sin(var14), var8);

         for (float var16 = 8.0F; var16 <= 256.0F; var16 += 8.0F) {
            var9.fma(8.0F, var10);
            Vector3f var17 = clampToCore(var9);
            var11.set(var9).sub(var17).normalize();
            var9.set(var17).fma(var6, var11);
            var10.fma(-var10.dot(var11), var11).normalize();
            if (packLightIsSun(var0, var1, var3.transform(var11, var12))) {
               return 1.0F;
            }
         }
      }

      return -1.0F;
   }

   private static Vector3f clampToCore(Vector3f var0) {
      return new Vector3f(Mth.clamp(var0.x, -core, core), Mth.clamp(var0.y, -core, core), Mth.clamp(var0.z, -core, core));
   }

   private static boolean packLightIsSun(Vector3f var0, Vector3f var1, Vector3f var2) {
      double var3 = Math.acos(Mth.clamp(var0.dot(var2) / 0.81649658, -1.0, 1.0));
      if (var0.dot(var1.cross(var2, new Vector3f())) < 0.0F) {
         var3 = -var3;
      }

      double var5 = Mth.frac(var3 / (Math.PI * 2));
      double var7 = Mth.frac((2.0 * var5 + 0.5 - Math.cos(var5 * Math.PI) * 0.5) / 3.0 + 0.25);
      double var9 = Mth.frac(var7 - 0.033333333);
      double var11 = var9 < 0.433333333 ? var9 * 1.15384615385 : var9 * 0.882352941176 + 0.117647058824;
      double var13 = var11 > 0.5 ? 1.0 : 0.0;
      double var15 = Mth.frac(var11 * 2.0);
      double var17 = var15 * var15 * (3.0 - 2.0 * var15);
      double var19 = var13 < 0.5 ? 0.3 : -0.1;
      double var21 = (var15 * (1.0 - var19) + var17 * var19 + var13) * 0.5;
      return var21 < 0.5325 || var21 > 0.9675;
   }

   public static void setCelestial(@Nullable Matrix3f var0) {
      celestial = var0;
      if (var0 == null) {
         active = false;
         cameraGrid = null;
         airGrid = null;
         fogClear = 0.0F;
      }
   }

   public static Vector3f surfaceUp() {
      return SURFACE_UP;
   }

   public static void setSurfaceUp(@Nullable SeamLayout var0, Vec3 var1) {
      if (var0 == null) {
         SURFACE_UP.set(0.0F, 1.0F, 0.0F);
      } else {
         double[] var2 = CubeTime.surfaceNormal(var0, var1.x, var1.y, var1.z);
         SURFACE_UP.set((float)var2[0], (float)var2[1], (float)var2[2]).normalize();
      }
   }

   public static void setCubeFrame(SeamLayout var0, Vec3 var1, Vector3fc var2) {
      cubeLevel = true;
      VIEW_UP.set(var2);
      int var3 = var0.regionOfX(Mth.floor(var1.x));
      int[] var4 = var0.rotation(var3);
      FRAME.identity();

      for (int var5 = 0; var5 < 3; var5++) {
         for (int var6 = 0; var6 < 3; var6++) {
            FRAME.setRowColumn(var5, var6, var4[var5 * 3 + var6]);
         }
      }

      double var13 = var1.x - var0.offsetX(var3) - 0.5;
      double var7 = var1.y - var0.offsetY(var3) - 0.5;
      double var9 = var1.z - var0.offsetZ(var3) - 0.5;
      Vector3f var11 = new Vector3f(
         (float)(var4[0] * var13 + var4[1] * var7 + var4[2] * var9),
         (float)(var4[3] * var13 + var4[4] * var7 + var4[5] * var9),
         (float)(var4[6] * var13 + var4[7] * var7 + var4[8] * var9)
      );
      FRAME.setColumn(3, new Vector4f(var11, 1.0F));
      CUBE_FROM_FEET.set(FRAME);
      Vector3f var12 = var11.sub(LAST_CUBE_CAMERA, new Vector3f());
      if (var12.lengthSquared() < 256.0F) {
         FRAME.get3x3(new Matrix3f()).transpose().transform(var12);
         new Quaternionf().rotationTo(VIEW_UP, new Vector3f(0.0F, 1.0F, 0.0F)).transform(var12);
         PLANE_SCROLL.add(var12.x, var12.z);
      }

      LAST_CUBE_CAMERA.set(var11);
   }

   public static Vector2fc planeScroll() {
      return PLANE_SCROLL;
   }

   public static Vector3fc viewUp() {
      return VIEW_UP;
   }

   public static boolean cubeLevel() {
      return cubeLevel;
   }

   public static void setFlatScroll(Vec3 var0) {
      cubeLevel = false;
      VIEW_UP.set(0.0F, 1.0F, 0.0F);
      PLANE_SCROLL.set((float)var0.x, (float)var0.z);
      LAST_CUBE_CAMERA.set(Float.MAX_VALUE);
   }

   public static Matrix4f cubeFromFeet() {
      return CUBE_FROM_FEET;
   }

   public static float core() {
      return core;
   }

   public static float centerY() {
      return centerY;
   }

   public static void init() {
   }

   public static boolean active() {
      return active;
   }

   public static boolean hasAtmosphere() {
      return hasAtmosphere;
   }

   public static boolean customSky() {
      return !hasAtmosphere || atmosphereVisible;
   }

   public static boolean atmosphereVisible() {
      return atmosphereVisible;
   }

   public static void setAtmosphereVisible(boolean var0) {
      atmosphereVisible = var0;
   }

   public static boolean planetMeshesVisible() {
      return planetMeshesVisible;
   }

   public static void setPlanetMeshesVisible(boolean var0) {
      planetMeshesVisible = var0;
   }

   public static Vector3fc daySky() {
      return DAY_SKY;
   }

   public static float orbit() {
      return orbit;
   }

   public static float fogClear() {
      return fogClear;
   }

   public static Vector3fc sun() {
      return SUN;
   }

   public static float starMax() {
      return starMax > 0.0F ? starMax : 0.5F;
   }

   public static void extract(ClientLevel var0, Vec3 var1, Vec3 var2, double var3, double var5) {
      SeamLayout var7 = SeamLayout.at(var0, Mth.floor(var1.x), Mth.floor(var1.z));
      CubeTime.State var8 = ((CubeTimeLevel)var0).cubism$cubeTime();
      cameraGrid = var7;
      active = var7 != null && var8 != null;
      if (active) {
         PlanetView.beginFrame();
         hasAtmosphere = var7.hasAtmosphere();
         orbitTicks = var5;
         cameraPose = var7.pose(orbitTicks);
         double[] var9 = CubeTime.surfaceNormal(var7, var2.x, var2.y, var2.z);
         SURFACE_UP.set((float)var9[0], (float)var9[1], (float)var9[2]).normalize();
         TILT.rotation(new Quaternionf().rotationTo(SURFACE_UP, new Vector3f(0.0F, 1.0F, 0.0F)));
         core = var7.radius - var7.edgeRounding();
         centerY = var7.centerY;
         int var10 = var7.regionOfX(Mth.floor(var1.x));
         int[] var11 = var7.rotation(var10);
         FRAME.identity();

         for (int var12 = 0; var12 < 3; var12++) {
            for (int var13 = 0; var13 < 3; var13++) {
               FRAME.setRowColumn(var12, var13, var11[var12 * 3 + var13]);
            }
         }

         double var47 = var1.x - var7.offsetX(var10) - 0.5;
         double var14 = var1.y - var7.offsetY(var10) - 0.5;
         double var16 = var1.z - var7.offsetZ(var10) - 0.5;
         long var18 = Math.floorMod((long)var3 + CubeTime.offsetTicks(var7, var2.x, var2.y, var2.z, orbitTicks), 24000);
         double var20 = var11[0] * var47 + var11[1] * var14 + var11[2] * var16;
         double var22 = var11[3] * var47 + var11[4] * var14 + var11[5] * var16;
         double var24 = var11[6] * var47 + var11[7] * var14 + var11[8] * var16;
         FRAME.setColumn(3, new Vector4f((float)var20, (float)var22, (float)var24, (float)var18));
         double var26 = Math.sqrt(
               sq(var20 - Math.clamp(var20, -core, core)) + sq(var22 - Math.clamp(var22, -core, core)) + sq(var24 - Math.clamp(var24, -core, core))
            )
            - var7.edgeRounding()
            - 64.0;
         orbit = (float)Mth.smoothstep(Mth.clamp((float)(var26 / 400.0), 0.0F, 1.0F));
         double var28 = var7.stratosphereTop() - var7.radius;
         if (var7.isCompanion() && var7.atmosphere() != null) {
            var28 = var7.atmosphere().height();
         }

         double var30 = var26 + 64.0 - var28;
         double var32 = Math.abs(var20);
         double var34 = Math.abs(var22);
         double var36 = Math.abs(var24);
         double var38 = Math.max(Math.min(var32, var34), Math.min(Math.max(var32, var34), var36));
         double var40 = var38 - var7.sideSpaceLevel() + 4.0 + 20.0;
         fogClear = (float)Mth.smoothstep(Mth.clamp((float)(Math.max(var30, var40) / 20.0), 0.0F, 1.0F));
         if (!hasAtmosphere) {
            orbit = 1.0F;
            fogClear = 1.0F;
         }

         CUBE_FROM_FEET.set(FRAME).m33(1.0F);
         spaceCamera = cameraPose.toSpace(new Vec3(var20, var22, var24));
         setSun(SUN, cameraPose, var7);
         SeamLayout var42 = SeamLayout.clientOverworld();
         airGrid = var7.hasAtmosphere() ? var7 : var42;
         if (airGrid != null && atmosphereVisible) {
            CelestialPose var43 = airGrid.pose(orbitTicks);
            Vec3 var44 = var43.toLocal(cameraPose.toSpace(new Vec3(var20, var22, var24)));
            AIR_FRAME.set(bodyFrame(var43, var44));
            setSun(AIR_SUN, var43, airGrid);
            airOrbit = airGrid == var7 ? orbit : 1.0F;
            if (paletteLayout != airGrid || paletteTick != var0.getGameTime()) {
               Vec3 var45 = new Vec3(airGrid.offsetX(0) + 0.5, airGrid.surfaceY, 0.5);
               Vec3 var46 = airOrbit >= 1.0F ? var45 : airGrid.ownerStorage(var1);
               updatePalette(var8, var0, var46, var45);
               planetSkyEnd = Math.max(32.0F, Minecraft.getInstance().options.getEffectiveRenderDistance() * 16.0F);
               paletteLayout = airGrid;
               paletteTick = var0.getGameTime();
            }
         }
      }
   }

   public static double orbitTicks() {
      return orbitTicks;
   }

   private static Matrix4f bodyFrame(CelestialPose var0, Vec3 var1) {
      return var0.localFrom(cameraPose).mul(FRAME).setColumn(3, new Vector4f((float)var1.x, (float)var1.y, (float)var1.z, FRAME.m33()));
   }

   private static void setSun(Vector3f var0, CelestialPose var1, SeamLayout var2) {
      Vec3 var3 = var1.toLocalDirection(CubeTime.sunDirection(var2, orbitTicks));
      var0.set(var3.x, var3.y, var3.z);
   }

   private static Vec3 sampleBiomeFog(ClientLevel var0, Vec3 var1) {
      return CubicSampler.gaussianSampleVec3(
         var1.subtract(2.0, 2.0, 2.0).scale(0.25),
         (var1x, var2, var3) -> Vec3.fromRGB24(((Biome)var0.getBiomeManager().getNoiseBiomeAtQuart(var1x, var2, var3).value()).getFogColor())
      );
   }

   private static void updatePalette(CubeTime.State var0, ClientLevel var1, Vec3 var2, Vec3 var3) {
      DynamicTexture var4 = skyTexture();
      NativeImage var5 = var4.getPixels();
      boolean var6 = false;
      float var7 = 0.0F;
      float var8 = 1.0E-4F;
      boolean var9 = airOrbit > 0.0F && airOrbit < 1.0F;
      Vec3 var10 = sampleBiomeFog(var1, var2);
      Vec3 var11 = var9 ? sampleBiomeFog(var1, var3) : var10;

      for (int var12 = 0; var12 < 96; var12++) {
         long var13 = var12 * 24000L / 96L;
         CubeSky.SkySample var15 = var0.sampleAt(var13, () -> {
            CubeSky.SkySample var6x = CubeSky.SkySample.read(var1, var2, var10);
            return var9 ? var6x.blend(CubeSky.SkySample.read(var1, var3, var11), airOrbit) : var6x;
         });
         Vector3fc var16 = var15.sky();
         Vector3fc var17 = var15.fog();
         Vector4fc var18 = var15.glow();
         var6 |= setPalettePixel(var5, var12, 0, abgr(var15.stars(), var16.x(), var16.y(), var16.z()));
         var6 |= setPalettePixel(var5, var12, 1, abgr(1.0F, var17.x(), var17.y(), var17.z()));
         var6 |= setPalettePixel(var5, var12, 2, abgr(var18.w(), var18.x(), var18.y(), var18.z()));
         var7 = Math.max(var7, var15.stars());
         float var19 = Math.max(var16.x(), Math.max(var16.y(), var16.z()));
         if (var19 > var8) {
            var8 = var19;
            DAY_SKY.set(var16);
         }
      }

      if (var6) {
         var4.upload();
         var4.setFilter(true, false);
      }

      starMax = Math.max(var7, 0.01F);
   }

   private static int abgr(float var0, float var1, float var2, float var3) {
      return ARGB32.colorFromFloat(var0, var3, var2, var1);
   }

   private static boolean setPalettePixel(NativeImage var0, int var1, int var2, int var3) {
      if (var0.getPixelRGBA(var1, var2) == var3) {
         return false;
      }

      var0.setPixelRGBA(var1, var2, var3);
      return true;
   }

   public static void prepareRender() {
      skyTexture();
      if (box == null || box.isClosed()) {
         box = buildBox();
      }

      if (CelestialWorlds.SUN != null) {
         SolarView.prepare(CelestialWorlds.SUN.radius());
      }

      if (planetMeshesVisible && cameraGrid != null) {
         SeamLayout var0 = cameraGrid.systemRoot();
         prepareBodyMesh(var0);

         for (SeamLayout var1 : var0.grids()) {
            prepareBodyMesh(var1);
         }

         if (cameraGrid != var0 && !var0.grids().contains(cameraGrid)) {
            prepareBodyMesh(cameraGrid);
         }
      }
   }

   private static void prepareBodyMesh(SeamLayout var0) {
      if (rings(var0) != null) {
         PlanetRings.prepare();
      }

      if (var0 == cameraGrid) {
         Vec3 var1 = cameraPose.toLocal(spaceCamera);
         double var2 = var0.terrainDistance(var1.x, var1.y, var1.z);
         if (var2 < (SeamClient.VOXY ? 96 : 8)) {
            return;
         }
      }

      PlanetView.prepareMesh(var0);
   }

   public static void renderSpace() {
      draw(0, FRAME, new Vector4f(), SUN);
   }

   private static void renderSolarGlow(SolarPrimary var0, float var1, float var2) {
      Vec3 var3 = cameraPose.toLocalDirection(spaceCamera.reverse().normalize());
      Vector3f var4 = new Matrix3f(FRAME).transpose().transform((float)var3.x, (float)var3.y, (float)var3.z, new Vector3f());
      float var5 = (float)(var0.radius() / Math.max(var0.radius(), spaceCamera.length()));
      draw(2, FRAME, new Vector4f(var5, var1, var2, 0.0F), var4);
   }

   public static void setMatrices(Matrix4f var0, Matrix4f var1) {
      MODEL_VIEW.set(var0);
      LEVEL_PROJECTION.set(var1);
   }

   public static boolean shadersReady() {
      return CelestialShaders.AIR.ready() && CelestialShaders.PLANET.ready() && CelestialShaders.SUN.ready() && CelestialShaders.RINGS.ready();
   }

   public static void renderAir() {
      if (atmosphereVisible && cameraGrid != null) {
         SeamLayout var0 = cameraGrid.systemRoot();
         SKY_CLIP.set(LEVEL_PROJECTION).mul(MODEL_VIEW);
         boolean var1 = !SeamClient.IRIS && SKY_CLIP.m30() == 0.0F && SKY_CLIP.m31() == 0.0F && SKY_CLIP.m33() == 0.0F;

         for (SeamLayout var3 : Stream.concat(Stream.of(var0), var0.grids().stream())
            .filter(var0x -> var0x != airGrid && var0x.atmosphere() != null)
            .sorted(Comparator.<SeamLayout>comparingDouble(var0x -> var0x.pose(orbitTicks).center().distanceToSqr(spaceCamera)).reversed())
            .toList()) {
            CelestialPose var5 = var3.pose(orbitTicks);
            Vector3f var6 = new Vector3f();
            setSun(var6, var5, var3);
            drawAtmosphere(var3, bodyFrame(var5, var5.toLocal(spaceCamera)), 1.0F, var6, var1);
         }

         if (airGrid != null && airGrid.atmosphere() != null) {
            drawAtmosphere(airGrid, AIR_FRAME, airOrbit, AIR_SUN, var1);
         }
      }
   }

   private static void drawAtmosphere(SeamLayout var0, Matrix4f var1, float var2, Vector3f var3, boolean var4) {
      PlanetDefinition.Atmosphere var5 = Objects.requireNonNull(var0.atmosphere());
      float var6 = var0.radius + var5.height();
      int var7 = var4 ? boundAtmosphere(var1, var6 + 2.0F) : 0;
      if (var7 >= 0) {
         try {
            Matrix4f var8 = new Matrix4f(var1).m03(var5.color()).m13(var5.density()).m23(var5.height());
            draw(1, var8, new Vector4f(var0.radius, var0.edgeRounding(), var2, planetSkyEnd), var3);
         } finally {
            if (var7 > 0) {
               RenderSystem.disableScissor();
            }
         }
      }
   }

   private static int boundAtmosphere(Matrix4f var0, float var1) {
      float var2 = Float.POSITIVE_INFINITY;
      float var3 = Float.POSITIVE_INFINITY;
      float var4 = Float.NEGATIVE_INFINITY;
      float var5 = Float.NEGATIVE_INFINITY;
      int var6 = 0;

      for (int var7 = 0; var7 < 8; var7++) {
         float var8 = ((var7 & 1) == 0 ? -var1 : var1) - var0.m30();
         float var9 = ((var7 & 2) == 0 ? -var1 : var1) - var0.m31();
         float var10 = ((var7 & 4) == 0 ? -var1 : var1) - var0.m32();
         SKY_CLIP.transform(
            AIR_CORNER.set(
               var0.m00() * var8 + var0.m01() * var9 + var0.m02() * var10,
               var0.m10() * var8 + var0.m11() * var9 + var0.m12() * var10,
               var0.m20() * var8 + var0.m21() * var9 + var0.m22() * var10,
               0.0F
            )
         );
         if (!(AIR_CORNER.w <= 0.0F)) {
            var6++;
            float var11 = AIR_CORNER.x / AIR_CORNER.w;
            float var12 = AIR_CORNER.y / AIR_CORNER.w;
            var2 = Math.min(var2, var11);
            var3 = Math.min(var3, var12);
            var4 = Math.max(var4, var11);
            var5 = Math.max(var5, var12);
         }
      }

      if (var6 != 8) {
         return var6 == 0 ? -1 : 0;
      }

      RenderTarget var13 = Minecraft.getInstance().getMainRenderTarget();
      int var14 = Mth.floor(Mth.clamp((var2 * 0.5F + 0.5F) * var13.width - 2.0F, 0.0F, var13.width));
      int var15 = Mth.floor(Mth.clamp((var3 * 0.5F + 0.5F) * var13.height - 2.0F, 0.0F, var13.height));
      int var16 = Mth.ceil(Mth.clamp((var4 * 0.5F + 0.5F) * var13.width + 2.0F, 0.0F, var13.width));
      int var17 = Mth.ceil(Mth.clamp((var5 * 0.5F + 0.5F) * var13.height + 2.0F, 0.0F, var13.height));
      if (var14 >= var16 || var15 >= var17) {
         return -1;
      }

      if (var14 == 0 && var16 == var13.width && var15 == 0 && var17 == var13.height) {
         return 0;
      }

      RenderSystem.enableScissor(var14, var15, var16 - var14, var17 - var15);
      return 1;
   }

   public static void renderCelestialBodies(float var0) {
      SolarPrimary var1 = CelestialWorlds.SUN;
      float var2 = Mth.lerp(fogClear, var0, 1.0F);
      boolean var3 = var1 != null && var2 > 0.0F;
      float var4 = var3 ? var1.exposure(spaceCamera) : 0.0F;
      if (var3) {
         renderSolarGlow(var1, var4, var2);
      }

      SKY_CLIP.set(LEVEL_PROJECTION).mul(MODEL_VIEW);
      ClientLevel var5 = Minecraft.getInstance().level;
      SeamLayout var6 = cameraGrid;
      SeamLayout var7 = var5 == null ? null : SeamLayout.of(var5);
      if (planetMeshesVisible && var6 != null && var7 != null) {
         cameraPose.toLocal(spaceCamera);
         SolarSystem var8 = var6.gravity.solarSystem(orbitTicks);
         List<CelestialBody> var9 = Stream.concat(Stream.of(var8.home()), var8.companions().stream())
            .filter(var0x -> !var0x.id().equals("sun"))
            .sorted(Comparator.<CelestialBody>comparingDouble(var0x -> cameraPose.toSpace(var0x.center()).distanceToSqr(spaceCamera)).reversed())
            .toList();
         double var10 = spaceCamera.lengthSqr();

         for (CelestialBody var12 : var9) {
            SeamLayout var14;
            if (var12 == var8.home()) {
               var14 = var6;
            } else if (var12.id().equals("home")) {
               var14 = var7.isCompanion() ? SeamLayout.clientOverworld() : var7;
            } else {
               var14 = var7.grids()
                  .stream()
                  .filter(var1x -> var1x.celestialDefinition() != null && var1x.celestialDefinition().name().equals(var12.id()))
                  .findFirst()
                  .orElse(null);
            }

            if (var14 != null) {
               CelestialPose var15 = var14.pose(orbitTicks);
               if (var3 && var15.center().distanceToSqr(spaceCamera) <= var10) {
                  SolarView.draw(MODEL_VIEW, LEVEL_PROJECTION, bodyFrame(CelestialPose.IDENTITY, spaceCamera), var4, var2);
                  var3 = false;
               }

               Vec3 var16 = var15.toLocal(spaceCamera);
               PlanetDefinition.Rings var17 = rings(var14);
               Matrix4f var18 = var17 == null ? null : bodyFrame(var15, var16);
               if (var18 != null && !SeamClient.IRIS) {
                  float var19 = var17.outerRadius() * var14.radius + 2.0F;
                  setPlanetFrustum(var18);
                  if (PLANET_FRUSTUM.intersectAab(-var19, -var19, -var19, var19, var19, var19, 15) >= 0) {
                     var18 = null;
                  }
               }

               Vector3f var20 = var18 == null ? null : new Vector3f();
               if (var18 != null) {
                  setSun(var20, var15, var14);
                  PlanetRings.draw(MODEL_VIEW, LEVEL_PROJECTION, var18, var20, var14, var17, false);
               }

               renderBody(var14, var15, var16);
               if (var18 != null) {
                  PlanetRings.draw(MODEL_VIEW, LEVEL_PROJECTION, var18, var20, var14, var17, true);
               }
            }
         }
      }

      if (var3) {
         SolarView.draw(MODEL_VIEW, LEVEL_PROJECTION, bodyFrame(CelestialPose.IDENTITY, spaceCamera), var4, var2);
      }
   }

   private static void renderBody(SeamLayout var0, CelestialPose var1, Vec3 var2) {
      double var3 = var0.terrainDistance(var2.x, var2.y, var2.z);
      float var5 = var0.gridId().equals(EndPlanet.ID) ? EndCloak.visibility(var2.length()) : 1.0F;
      if (!(var5 <= 0.0F)) {
         double var6 = var0 == cameraGrid && SeamClient.VOXY ? 128.0 : 16.0;
         float var8 = (float)Mth.smoothstep(Mth.clamp((float)((var3 - var6) / 80.0), 0.0F, 1.0F));
         PlanetView.Mesh var9 = var8 > 0.0F ? PlanetView.mesh(var0) : null;
         if (var9 != null) {
            Matrix4f var10 = bodyFrame(var1, var2);
            setPlanetFrustum(var10);
            long[] var11 = new long[var9.faces().length];
            boolean var12 = false;

            for (int var13 = 0; var13 < var9.faces().length; var13++) {
               PlanetView.MeshRange[] var14 = var9.faces()[var13];

               for (int var15 = 0; var15 < var14.length; var15++) {
                  PlanetView.MeshRange var16 = var14[var15];
                  if (var16.end() > var16.start() && (SeamClient.IRIS || planetRangeVisible(var16))) {
                     var11[var13] |= 1L << var15;
                     var12 = true;
                  }
               }
            }

            if (var12) {
               var10.m03((float)var0.polarScale()).m13(var5);
               Vector3f var28 = new Vector3f();
               setSun(var28, var1, var0);
               RenderSystem.enableCull();
               RenderSystem.defaultBlendFunc();
               ShaderInstance var29 = CelestialShaders.PLANET
                  .bind(
                     MODEL_VIEW, LEVEL_PROJECTION, var10, new Vector4f(var0.radius, var0.edgeRounding(), var8, var0.hasAtmosphere() ? 1.0F : 0.0F), var28, null
                  );
               var9.buffer().bind();

               try {
                  Integer[] var30 = new Integer[SeamLayout.FACES.length];
                  double[] var31 = new double[var30.length];

                  for (int var17 = 0; var17 < var30.length; var17++) {
                     int[] var18 = var0.rotation(var17);
                     double var19 = var18[1] * var0.radius - var2.x;
                     double var21 = var18[4] * var0.radius - var2.y;
                     double var23 = var18[7] * var0.radius - var2.z;
                     var31[var17] = var19 * var19 + var21 * var21 + var23 * var23;
                     var30[var17] = var17;
                  }

                  Arrays.sort(var30, (var1x, var2x) -> Double.compare(var31[var2x], var31[var1x]));
                  Integer[] var20 = var30;
                  int var34 = var30.length;

                  for (int var33 = 0; var33 < var34; var33++) {
                     int var32 = var20[var33];
                     drawPlanetRanges(var9.buffer(), var9.faces()[var32], var11[var32]);
                  }
               } finally {
                  CelestialMesh.unbind();
                  var29.clear();
                  RenderSystem.disableCull();
                  premultipliedBlend();
               }
            }
         }
      }
   }

   private static PlanetDefinition.@Nullable Rings rings(SeamLayout var0) {
      CelestialWorlds.Definition var1 = var0.celestialDefinition();
      return var1 != null && var1.custom() != null ? var1.custom().rings().orElse(null) : null;
   }

   private static void setPlanetFrustum(Matrix4f var0) {
      float var1 = var0.m30();
      float var2 = var0.m31();
      float var3 = var0.m32();
      float var4 = 40.0F / Math.max((float)Math.sqrt(var1 * var1 + var2 * var2 + var3 * var3), 1.0F);
      PLANET_CLIP.set(new Matrix3f(var0).transpose()).scale(var4).translate(-var1, -var2, -var3);
      PLANET_FRUSTUM.set(SKY_CLIP.mul(PLANET_CLIP, PLANET_CLIP), false);
   }

   private static boolean planetRangeVisible(PlanetView.MeshRange var0) {
      return PLANET_FRUSTUM.intersectAab(var0.minX(), var0.minY(), var0.minZ(), var0.maxX(), var0.maxY(), var0.maxZ(), 15) < 0;
   }

   private static void drawPlanetRanges(CelestialMesh var0, PlanetView.MeshRange[] var1, long var2) {
      while (var2 != 0L) {
         int var4 = Long.numberOfTrailingZeros(var2);
         int var5 = Long.numberOfTrailingZeros(~(var2 >>> var4));
         int var6 = var1[var4].start();
         int var7 = var1[var4 + var5 - 1].end();
         var0.draw(var6, var7 - var6);
         var2 &= -1L << var4 + var5;
      }
   }

   private static DynamicTexture skyTexture() {
      if (table == null) {
         table = new DynamicTexture(96, 3, false);
         table.setFilter(true, false);
      }

      return table;
   }

   public static void premultipliedBlend() {
      SourceFactor var0 = SourceFactor.ONE;
      DestFactor var1 = DestFactor.ONE_MINUS_SRC_ALPHA;
      RenderSystem.blendFuncSeparate(var0, var1, var0, var1);
   }

   private static void draw(int var0, Matrix4f var1, Vector4f var2, Vector3f var3) {
      DynamicTexture var4 = table;
      CelestialMesh var5 = box;
      if (var4 != null && var5 != null) {
         ShaderInstance var6 = CelestialShaders.AIR.bind(MODEL_VIEW, LEVEL_PROJECTION, var1, var2, new Vector3f(var3).mul(starMax()), var4);

         try {
            var6.safeGetUniform("CubismAirPass").set(var0);
            var6.apply();
            var5.bind();
            var5.draw(0, 36);
         } finally {
            CelestialMesh.unbind();
            var6.clear();
         }
      }
   }

   // $VF: Could not inline inconsistent finally blocks
   // Please report this to the Vineflower issue tracker, at https://github.com/Vineflower/vineflower/issues with a copy of the class file (if you have the rights to distribute it!)
   private static CelestialMesh buildBox() {
      Throwable var0 = null;
      Object var1 = null;

      try {
         ByteBufferBuilder var2 = new ByteBufferBuilder(36 * DefaultVertexFormat.POSITION.getVertexSize());

         CelestialMesh var10000;
         try {
            BufferBuilder var3 = new BufferBuilder(var2, Mode.TRIANGLES, DefaultVertexFormat.POSITION);
            float var4 = 50.0F;

            for (int var5 = 0; var5 < 3; var5++) {
               for (byte var6 = -1; var6 <= 1; var6 += 2) {
                  Vector3f[] var7 = new Vector3f[4];

                  for (int var8 = 0; var8 < 4; var8++) {
                     float var9 = var8 != 1 && var8 != 2 ? -var4 : var4;
                     float var10 = var8 >= 2 ? var4 : -var4;
                     float[] var11 = new float[3];
                     var11[var5] = var6 * var4;
                     var11[(var5 + 1) % 3] = var9;
                     var11[(var5 + 2) % 3] = var10;
                     var7[var8] = new Vector3f(var11[0], var11[1], var11[2]);
                  }

                  int[] var38;
                  int var37 = (var38 = new int[]{0, 1, 2, 0, 2, 3}).length;

                  for (int var36 = 0; var36 < var37; var36++) {
                     int var35 = var38[var36];
                     var3.addVertex(var7[var35].x, var7[var35].y, var7[var35].z);
                  }
               }
            }

            Throwable var32 = null;
            Object var33 = null;

            try {
               MeshData var34 = var3.buildOrThrow();

               try {
                  var10000 = CelestialMesh.upload(DefaultVertexFormat.POSITION, var34.vertexBuffer());
               } finally {
                  if (var34 != null) {
                     var34.close();
                  }
               }
            } catch (Throwable var29) {
               if (var32 == null) {
                  var32 = var29;
               } else if (var32 != var29) {
                  var32.addSuppressed(var29);
               }

               throw var32;
            }
         } finally {
            if (var2 != null) {
               var2.close();
            }
         }

         return var10000;
      } catch (Throwable var31) {
         if (var0 == null) {
            var0 = var31;
         } else if (var0 != var31) {
            var0.addSuppressed(var31);
         }

         throw var0;
      }
   }

   private record SkySample(Vector3fc sky, Vector3fc fog, float stars, Vector4fc glow) {
      private static CubeSky.SkySample read(ClientLevel var0, Vec3 var1, Vec3 var2) {
         float var3 = var0.getTimeOfDay(1.0F);
         float var4 = Mth.clamp(Mth.cos(var3 * (float) (Math.PI * 2)) * 2.0F + 0.5F, 0.0F, 1.0F);
         Vec3 var5 = var0.effects().getBrightnessDependentFogColor(var2, var4);
         float[] var6 = var0.effects().getSunriseColor(var3, 1.0F);
         return new CubeSky.SkySample(
            var0.getSkyColor(var1, 1.0F).toVector3f(), var5.toVector3f(), var0.getStarBrightness(1.0F), var6 == null ? new Vector4f() : new Vector4f(var6)
         );
      }

      private CubeSky.SkySample blend(CubeSky.SkySample var1, float var2) {
         return new CubeSky.SkySample(
            new Vector3f(this.sky).lerp(var1.sky, var2),
            new Vector3f(this.fog).lerp(var1.fog, var2),
            Mth.lerp(var2, this.stars, var1.stars),
            new Vector4f(this.glow).lerp(var1.glow, var2)
         );
      }
   }
}
