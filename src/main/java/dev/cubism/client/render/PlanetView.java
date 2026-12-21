package dev.cubism.client.render;

import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.ByteBufferBuilder;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.MeshData;
import com.mojang.blaze3d.vertex.VertexFormat.Mode;
import dev.cubism.cube.SeamLayout;
import dev.cubism.worldgen.PlanetMap;
import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CompletionException;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.texture.DynamicTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import org.jspecify.annotations.Nullable;
import org.slf4j.LoggerFactory;

public final class PlanetView {
   private static final int SINK = 6;
   private static final int ROWS_PER_RANGE = 8;
   private static final int UPLOAD_BYTES_PER_FRAME = 524288;
   public static final ResourceLocation TEXTURE = ResourceLocation.fromNamespaceAndPath("cubism", "dynamic/planet");
   private static final int TEXTURE_OFFSET = 1024;
   private static @Nullable DynamicTexture texture;
   private static final Map<ResourceLocation, byte[]> MAPS = new HashMap<>();
   private static final Map<ResourceLocation, PlanetView.Mesh> MESHES = new HashMap<>();
   private static final Map<ResourceLocation, CompletableFuture<PlanetView.PreparedMesh>> BUILDS = new HashMap<>();
   private static final ExecutorService WORKER = Executors.newSingleThreadExecutor(var0 -> {
      Thread var1 = new Thread(var0, "Cubism planet meshes");
      var1.setDaemon(true);
      return var1;
   });
   private static PlanetView.@Nullable Mesh textureSource;
   private static PlanetView.@Nullable MeshUpload upload;
   private static int uploadBytesLeft;

   static void beginFrame() {
      uploadBytesLeft = 524288;
      advanceUpload();
   }

   private static void advanceUpload() {
      PlanetView.MeshUpload var0 = upload;
      if (var0 != null && uploadBytesLeft != 0) {
         try {
            int var1 = Math.min(uploadBytesLeft, var0.payload.capacity() - var0.copied);
            ByteBuffer var2 = var0.payload.slice(var0.copied, var1);
            var0.buffer.write(var0.copied, var2);
            var0.copied += var1;
            uploadBytesLeft -= var1;
         } catch (RuntimeException | Error var8) {
            upload = null;
            var0.cancel();
            throw var8;
         }

         if (var0.copied == var0.payload.capacity()) {
            PlanetView.PreparedMesh var9 = var0.mesh;
            PlanetView.Mesh var10 = new PlanetView.Mesh(var9.layout(), var9.source(), var0.buffer, var9.faces(), var9.top(), var9.cold());
            PlanetView.Mesh var3 = MESHES.put(var9.layout().gridId(), var10);
            upload = null;

            try {
               if (var3 != null && !var3.buffer().isClosed()) {
                  var3.buffer().close();
               }
            } finally {
               var9.close();
            }
         }
      }
   }

   private PlanetView() {
   }

   public static void load(ResourceLocation var0, byte[] var1) {
      if (var1.length != PlanetMap.MAP_BYTES) {
         LoggerFactory.getLogger("cubism").warn("Invalid planet map size for {}", var0);
      } else {
         MAPS.put(var0, var1);
      }
   }

   public static void patch(ResourceLocation var0, byte[] var1) {
      byte[] var2 = MAPS.get(var0);
      if (var2 != null && var1.length % 10 == 0 && var1.length <= PlanetMap.NODE_COUNT * 10) {
         byte[] var3 = var2;
         ByteBuffer var4 = ByteBuffer.wrap(var1);

         while (var4.hasRemaining()) {
            int var5 = var4.getInt();
            if (var5 < 0 || var5 >= PlanetMap.NODE_COUNT) {
               return;
            }

            int var6 = var5 * 6;
            int var7 = var4.position();
            int var8 = var7 + 6;
            if (!Arrays.equals(var3, var6, var6 + 6, var1, var7, var8)) {
               if (var3 == var2) {
                  var3 = (byte[])var2.clone();
               }

               var4.get(var3, var6, 6);
            } else {
               var4.position(var8);
            }
         }

         if (var3 != var2) {
            MAPS.put(var0, var3);
         }
      }
   }

   public static void close() {
      if (upload != null) {
         try {
            upload.cancel();
         } finally {
            upload = null;
         }
      }

      for (PlanetView.Mesh var0 : MESHES.values()) {
         if (!var0.buffer().isClosed()) {
            var0.buffer().close();
         }
      }

      MESHES.clear();
      BUILDS.values().forEach(var0x -> var0x.thenAccept(PlanetView.PreparedMesh::close));
      BUILDS.clear();
      textureSource = null;
   }

   public static void clear() {
      close();
      MAPS.clear();
   }

   static PlanetView.@Nullable Mesh mesh(SeamLayout var0) {
      PlanetView.Mesh var1 = MESHES.get(var0.gridId());
      return var1 != null && var1.layout() == var0 && !var1.buffer().isClosed() ? var1 : null;
   }

   static PlanetView.@Nullable Mesh prepareMesh(SeamLayout var0) {
      ResourceLocation var1 = var0.gridId();
      byte[] var2 = MAPS.get(var1);
      if (var2 == null) {
         return null;
      }

      PlanetView.Mesh var3 = MESHES.get(var1);
      boolean var4 = upload != null && upload.mesh.layout().gridId().equals(var1);
      CompletableFuture var5 = BUILDS.get(var1);
      if (upload == null && uploadBytesLeft > 0 && var5 != null && var5.isDone()) {
         BUILDS.remove(var1);

         try {
            PlanetView.PreparedMesh var6 = (PlanetView.PreparedMesh)var5.join();
            if (var6.layout() != var0) {
               var6.close();
            } else {
               try {
                  upload = new PlanetView.MeshUpload(var6);
               } catch (RuntimeException | Error var8) {
                  var6.close();
                  throw var8;
               }

               advanceUpload();
               var3 = MESHES.get(var1);
               var4 = upload != null;
            }
         } catch (CompletionException var9) {
            LoggerFactory.getLogger("cubism").error("Could not build planet mesh for {}", var1, var9);
            return var3;
         }

         var5 = null;
      }

      if (!var4 && var5 == null && (var3 == null || var3.buffer().isClosed() || var3.layout() != var0 || var3.source() != var2)) {
         BUILDS.put(var1, CompletableFuture.supplyAsync(() -> build(var0, var2), WORKER));
      }

      return var3 != null && var3.layout() == var0 && !var3.buffer().isClosed() ? var3 : null;
   }

   static void prepare(SeamLayout var0) {
      PlanetView.Mesh var1 = prepareMesh(var0);
      if (var1 != null && var1 != textureSource) {
         fillTexture(var0, var1.top(), var1.cold());
         textureSource = var1;
      }
   }

   private static PlanetView.PreparedMesh build(SeamLayout var0, byte[] var1) {
      byte var2 = 64;
      int var3 = var2 + 1;
      int var4 = SeamLayout.FACES.length;
      ByteBuffer var5 = ByteBuffer.wrap(var1);
      short[][] var6 = new short[var4][var3 * var3];
      int[][] var7 = new int[var4][var3 * var3];
      boolean[][] var8 = new boolean[var4][var3 * var3];
      boolean[][] var9 = new boolean[var4][var3 * var3];
      boolean[][] var10 = new boolean[var4][var3 * var3];

      for (int var11 = 0; var11 < var4; var11++) {
         for (int var12 = 0; var12 < var3 * var3; var12++) {
            var6[var11][var12] = var5.getShort();
            var7[var11][var12] = (var5.get() & 255) << 16 | (var5.get() & 255) << 8 | var5.get() & 255;
            byte var13 = var5.get();
            var8[var11][var12] = (var13 & 1) != 0;
            var9[var11][var12] = (var13 & 2) != 0;
            var10[var11][var12] = (var13 & 4) != 0;
         }
      }

      int[][] var38 = new int[var4][var2 * var2];
      int[][] var39 = new int[var4][var2 * var2];
      boolean[][] var40 = new boolean[var4][var2 * var2];

      for (int var14 = 0; var14 < var4; var14++) {
         for (int var15 = 0; var15 < var2; var15++) {
            for (int var16 = 0; var16 < var2; var16++) {
               int var17 = var15 * var3 + var16;
               int[] var18 = new int[]{var17, var17 + 1, var17 + var3, var17 + var3 + 1};
               int var19 = var17;
               boolean var20 = true;
               boolean var21 = true;
               int[] var25 = var18;
               int var24 = var18.length;

               for (int var23 = 0; var23 < var24; var23++) {
                  int var22 = var25[var23];
                  if (var6[var14][var22] < var6[var14][var19]) {
                     var19 = var22;
                  }

                  var20 &= var9[var14][var22];
                  var21 &= var10[var14][var22];
               }

               var38[var14][var15 * var2 + var16] = var6[var14][var19] - (var20 ? 1 : 6);
               var40[var14][var15 * var2 + var16] = var21;
               var39[var14][var15 * var2 + var16] = cellTint(var7[var14], var19, var18);
            }
         }
      }

      int var41 = Mth.positiveCeilDiv(var2, 8);
      int[][] var42 = new int[var4][var41 + 1];
      PlanetView.Corners var43 = new PlanetView.Corners(var0);
      HashMap<PlanetView.EdgeKey, List<int[]>> var44 = new HashMap<>();

      for (int var45 = 0; var45 < var4; var45++) {
         for (int var47 = 0; var47 < var2; var47++) {
            for (int var49 = 0; var49 < var2; var49++) {
               if (var47 + 1 == var2) {
                  var44.computeIfAbsent(edge(var43, var45, var47 + 1, var49, var47 + 1, var49 + 1), var0x -> new ArrayList<>())
                     .add(new int[]{var45, var38[var45][var47 * var2 + var49]});
               }

               if (var47 == 0) {
                  var44.computeIfAbsent(edge(var43, var45, var47, var49, var47, var49 + 1), var0x -> new ArrayList<>())
                     .add(new int[]{var45, var38[var45][var47 * var2 + var49]});
               }

               if (var49 + 1 == var2) {
                  var44.computeIfAbsent(edge(var43, var45, var47, var49 + 1, var47 + 1, var49 + 1), var0x -> new ArrayList<>())
                     .add(new int[]{var45, var38[var45][var47 * var2 + var49]});
               }

               if (var49 == 0) {
                  var44.computeIfAbsent(edge(var43, var45, var47, var49, var47 + 1, var49), var0x -> new ArrayList<>())
                     .add(new int[]{var45, var38[var45][var47 * var2 + var49]});
               }
            }
         }
      }

      ByteBufferBuilder var46 = new ByteBufferBuilder(1048576);

      try {
         BufferBuilder var48 = new BufferBuilder(var46, Mode.TRIANGLES, DefaultVertexFormat.POSITION_COLOR);
         int var50 = 0;
         float[] var52 = new float[3];
         float[] var53 = new float[3];
         float[] var54 = new float[3];
         float[] var55 = new float[3];
         float[] var56 = new float[3];
         float[] var26 = new float[3];

         for (int var27 = 0; var27 < var4; var27++) {
            var42[var27][0] = var50;

            for (int var28 = 0; var28 < var2; var28++) {
               for (int var29 = 0; var29 < var2; var29++) {
                  if (!var40[var27][var28 * var2 + var29]) {
                     int var30 = var38[var27][var28 * var2 + var29];
                     int var31 = var39[var27][var28 * var2 + var29];
                     var43.at(var27, var28, var29, var30, var52);
                     var43.at(var27, var28, var29 + 1, var30, var53);
                     var43.at(var27, var28 + 1, var29, var30, var54);
                     var43.at(var27, var28 + 1, var29 + 1, var30, var55);
                     var50 += emit(var48, var31, var52, var53, var54);
                     var50 += emit(var48, var31, var54, var53, var55);
                     int var32 = var28 + 1 < var2
                        ? var38[var27][(var28 + 1) * var2 + var29]
                        : across(var44, edge(var43, var27, var28 + 1, var29, var28 + 1, var29 + 1), var27, var30);
                     if (var32 < var30) {
                        var43.at(var27, var28 + 1, var29, var32, var56);
                        var43.at(var27, var28 + 1, var29 + 1, var32, var26);
                        var50 += wall(var48, var31, var54, var55, var56, var26, true);
                     }

                     int var33 = var28 > 0
                        ? var38[var27][(var28 - 1) * var2 + var29]
                        : across(var44, edge(var43, var27, var28, var29, var28, var29 + 1), var27, var30);
                     if (var33 < var30) {
                        var43.at(var27, var28, var29, var33, var56);
                        var43.at(var27, var28, var29 + 1, var33, var26);
                        var50 += wall(var48, var31, var52, var53, var56, var26, false);
                     }

                     int var34 = var29 + 1 < var2
                        ? var38[var27][var28 * var2 + var29 + 1]
                        : across(var44, edge(var43, var27, var28, var29 + 1, var28 + 1, var29 + 1), var27, var30);
                     if (var34 < var30) {
                        var43.at(var27, var28, var29 + 1, var34, var56);
                        var43.at(var27, var28 + 1, var29 + 1, var34, var26);
                        var50 += wall(var48, var31, var53, var55, var56, var26, false);
                     }

                     int var35 = var29 > 0
                        ? var38[var27][var28 * var2 + var29 - 1]
                        : across(var44, edge(var43, var27, var28, var29, var28 + 1, var29), var27, var30);
                     if (var35 < var30) {
                        var43.at(var27, var28, var29, var35, var56);
                        var43.at(var27, var28 + 1, var29, var35, var26);
                        var50 += wall(var48, var31, var52, var54, var56, var26, true);
                     }
                  }
               }

               if ((var28 + 1) % 8 == 0) {
                  var42[var27][(var28 + 1) / 8] = var50;
               }
            }

            var42[var27][var41] = var50;
         }

         MeshData var57 = var48.buildOrThrow();

         try {
            ByteBuffer var58 = var57.vertexBuffer().order(ByteOrder.nativeOrder());
            PlanetView.MeshRange[][] var59 = new PlanetView.MeshRange[var4][var41];

            for (int var60 = 0; var60 < var4; var60++) {
               for (int var61 = 0; var61 < var41; var61++) {
                  var59[var60][var61] = PlanetView.MeshRange.bounds(var58, var42[var60][var61], var42[var60][var61 + 1]);
               }
            }

            return new PlanetView.PreparedMesh(var0, var1, var46, var57, var59, var38, var8);
         } catch (RuntimeException | Error var36) {
            var57.close();
            throw var36;
         }
      } catch (RuntimeException | Error var37) {
         var46.close();
         throw var37;
      }
   }

   private static int cellTint(int[] var0, int var1, int[] var2) {
      int var3 = -16777216;

      for (byte var4 = 0; var4 <= 16; var4 += 8) {
         int var5 = 4 * (var0[var1] >> var4 & 0xFF);
         int[] var9 = var2;
         int var8 = var2.length;

         for (int var7 = 0; var7 < var8; var7++) {
            int var6 = var9[var7];
            var5 += var0[var6] >> var4 & 0xFF;
         }

         var3 |= var5 / 8 << var4;
      }

      return var3;
   }

   private static void fillTexture(SeamLayout var0, int[][] var1, boolean[][] var2) {
      byte var3 = 64;
      DynamicTexture var4 = texture;
      if (var4 == null) {
         var4 = new DynamicTexture(var3 * SeamLayout.FACES.length, var3 + 1, false);
         Minecraft.getInstance().getTextureManager().register(TEXTURE, var4);
         texture = var4;
      }

      int var5 = var0.radius;
      int var6 = Integer.MIN_VALUE;

      for (int var7 = 0; var7 < SeamLayout.FACES.length; var7++) {
         int[] var8 = var0.rotation(var7);

         for (int var9 = 0; var9 < var3; var9++) {
            double var10 = -var5 + 2.0 * var5 * (var9 + 0.5) / var3;

            for (int var12 = 0; var12 < var3; var12++) {
               double var13 = -var5 + 2.0 * var5 * (var12 + 0.5) / var3;
               double[] var15 = new double[]{
                  var8[0] * var10 + var8[1] * var5 + var8[2] * var13,
                  var8[3] * var10 + var8[4] * var5 + var8[5] * var13,
                  var8[6] * var10 + var8[7] * var5 + var8[8] * var13
               };
               int var16 = Math.abs(var15[0]) >= Math.abs(var15[1]) && Math.abs(var15[0]) >= Math.abs(var15[2])
                  ? 0
                  : (Math.abs(var15[1]) >= Math.abs(var15[2]) ? 1 : 2);
               int var17 = (var16 * 2 + (var15[var16] < 0.0 ? 1 : 0)) * var3 + texel(var15[var16 == 0 ? 1 : 0], var5);
               int var18 = texel(var15[var16 == 2 ? 1 : 2], var5);
               int var19 = var1[var7][var9 * var3 + var12];
               var6 = Math.max(var6, var19);
               var4.getPixels().setPixelRGBA(var17, var18, packed(var19, var2[var7][var9 * (var3 + 1) + var12]));
            }
         }
      }

      var4.getPixels().setPixelRGBA(0, var3, packed(var0.edgeRounding(), false));
      var4.getPixels().setPixelRGBA(1, var3, packed(var6, false));
      var4.upload();
   }

   private static int texel(double var0, int var2) {
      return Mth.clamp((int)Math.floor((var0 + var2) / (2.0 * var2) * 64.0), 0, 63);
   }

   private static int packed(int var0, boolean var1) {
      int var2 = Mth.clamp(var0 + 1024, 0, 65535);
      return 0xFF000000 | (var1 ? 16711680 : 0) | var2;
   }

   private static PlanetView.EdgeKey edge(PlanetView.Corners var0, int var1, int var2, int var3, int var4, int var5) {
      float[] var6 = var0.at(var1, var2, var3, 0);
      float[] var7 = var0.at(var1, var4, var5, 0);
      int[] var8 = new int[]{Math.round(var6[0] * 2.0F), Math.round(var6[1] * 2.0F), Math.round(var6[2] * 2.0F)};
      int[] var9 = new int[]{Math.round(var7[0] * 2.0F), Math.round(var7[1] * 2.0F), Math.round(var7[2] * 2.0F)};
      boolean var10 = var8[0] != var9[0] ? var8[0] > var9[0] : (var8[1] != var9[1] ? var8[1] > var9[1] : var8[2] > var9[2]);
      int[] var11 = var10 ? var9 : var8;
      int[] var12 = var10 ? var8 : var9;
      return new PlanetView.EdgeKey(var11[0], var11[1], var11[2], var12[0], var12[1], var12[2]);
   }

   private static int across(Map<PlanetView.EdgeKey, List<int[]>> var0, PlanetView.EdgeKey var1, int var2, int var3) {
      for (int[] var4 : var0.getOrDefault(var1, List.of())) {
         if (var4[0] != var2) {
            return var4[1];
         }
      }

      return var3;
   }

   private static int emit(BufferBuilder var0, int var1, float[] var2, float[] var3, float[] var4) {
      var0.addVertex(var2[0], var2[1], var2[2]).setColor(var1);
      var0.addVertex(var3[0], var3[1], var3[2]).setColor(var1);
      var0.addVertex(var4[0], var4[1], var4[2]).setColor(var1);
      return 3;
   }

   private static int wall(BufferBuilder var0, int var1, float[] var2, float[] var3, float[] var4, float[] var5, boolean var6) {
      if (var6) {
         emit(var0, var1, var2, var3, var4);
         emit(var0, var1, var3, var5, var4);
      } else {
         emit(var0, var1, var2, var4, var3);
         emit(var0, var1, var3, var4, var5);
      }

      return 6;
   }

   private static final class Corners {
      private final SeamLayout layout;
      private final int radius;
      private final int cells;
      private final double rounding;
      private final double core;

      Corners(SeamLayout var1) {
         this(var1, var1.radius, var1.edgeRounding(), 64);
      }

      Corners(SeamLayout var1, int var2, int var3, int var4) {
         this.layout = var1;
         this.radius = var2;
         this.cells = var4;
         this.rounding = var3;
         this.core = var2 - var3;
      }

      float[] at(int var1, int var2, int var3, int var4) {
         float[] var5 = new float[3];
         this.at(var1, var2, var3, var4, var5);
         return var5;
      }

      void at(int var1, int var2, int var3, int var4, float[] var5) {
         double var6 = -this.radius + 2.0 * this.radius * var2 / this.cells;
         double var8 = -this.radius + 2.0 * this.radius * var3 / this.cells;
         double var10 = Mth.clamp(var6, -this.core, this.core);
         double var12 = Mth.clamp(var8, -this.core, this.core);
         double var14 = var6 - var10;
         double var16 = this.radius - this.core;
         double var18 = var8 - var12;
         double var20 = Math.sqrt(var14 * var14 + var16 * var16 + var18 * var18);
         double var22 = Math.max(0.5, this.rounding + var4);
         double var24 = Math.min(0.0, this.rounding + var4 - var22);
         double var26 = this.core > 0.0 ? Math.max(0.0, this.core + var24) / this.core : 1.0;
         double var28 = var10 * var26 + var14 / var20 * var22;
         double var30 = this.core * var26 + var16 / var20 * var22;
         double var32 = var12 * var26 + var18 / var20 * var22;
         int[] var34 = this.layout.rotation(var1);
         var5[0] = (float)(var34[0] * var28 + var34[1] * var30 + var34[2] * var32);
         var5[1] = (float)((var34[3] * var28 + var34[4] * var30 + var34[5] * var32) * this.layout.polarScale());
         var5[2] = (float)(var34[6] * var28 + var34[7] * var30 + var34[8] * var32);
      }
   }

   private record EdgeKey(int ax, int ay, int az, int bx, int by, int bz) {
   }

   record Mesh(SeamLayout layout, byte[] source, CelestialMesh buffer, PlanetView.MeshRange[][] faces, int[][] top, boolean[][] cold) {
   }

   record MeshRange(int start, int end, float minX, float minY, float minZ, float maxX, float maxY, float maxZ) {
      static PlanetView.MeshRange bounds(ByteBuffer var0, int var1, int var2) {
         int var3 = DefaultVertexFormat.POSITION_COLOR.getVertexSize();
         float var4 = Float.POSITIVE_INFINITY;
         float var5 = Float.POSITIVE_INFINITY;
         float var6 = Float.POSITIVE_INFINITY;
         float var7 = Float.NEGATIVE_INFINITY;
         float var8 = Float.NEGATIVE_INFINITY;
         float var9 = Float.NEGATIVE_INFINITY;

         for (int var10 = var1; var10 < var2; var10++) {
            int var11 = var0.position() + var10 * var3;
            float var12 = var0.getFloat(var11);
            float var13 = var0.getFloat(var11 + 4);
            float var14 = var0.getFloat(var11 + 8);
            var4 = Math.min(var4, var12);
            var5 = Math.min(var5, var13);
            var6 = Math.min(var6, var14);
            var7 = Math.max(var7, var12);
            var8 = Math.max(var8, var13);
            var9 = Math.max(var9, var14);
         }

         return new PlanetView.MeshRange(var1, var2, var4 - 2.0F, var5 - 2.0F, var6 - 2.0F, var7 + 2.0F, var8 + 2.0F, var9 + 2.0F);
      }
   }

   private static final class MeshUpload {
      private final PlanetView.PreparedMesh mesh;
      private final CelestialMesh buffer;
      private final ByteBuffer payload;
      private int copied;

      MeshUpload(PlanetView.PreparedMesh var1) {
         this.mesh = var1;
         this.payload = var1.vertices().vertexBuffer().slice();
         this.buffer = new CelestialMesh(DefaultVertexFormat.POSITION_COLOR, this.payload.remaining());
      }

      void cancel() {
         try {
            this.buffer.close();
         } finally {
            this.mesh.close();
         }
      }
   }

   private record PreparedMesh(
      SeamLayout layout, byte[] source, ByteBufferBuilder allocation, MeshData vertices, PlanetView.MeshRange[][] faces, int[][] top, boolean[][] cold
   ) implements AutoCloseable {
      @Override
      public void close() {
         try {
            this.vertices.close();
         } finally {
            this.allocation.close();
         }
      }
   }
}
