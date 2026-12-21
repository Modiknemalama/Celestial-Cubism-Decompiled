package dev.cubism.client.render;

import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.ByteBufferBuilder;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.MeshData;
import com.mojang.blaze3d.vertex.VertexFormat.Mode;
import dev.cubism.cube.PlanetDefinition;
import dev.cubism.cube.SeamLayout;
import net.minecraft.client.renderer.ShaderInstance;
import net.minecraft.util.FastColor.ARGB32;
import org.joml.Matrix4f;
import org.joml.Vector3f;
import org.joml.Vector4f;
import org.jspecify.annotations.Nullable;

final class PlanetRings {
   private static final int SIDES = 128;
   private static final int VERTICES = 768;
   private static @Nullable CelestialMesh mesh;

   private PlanetRings() {
   }

   // $VF: Could not inline inconsistent finally blocks
   // Please report this to the Vineflower issue tracker, at https://github.com/Vineflower/vineflower/issues with a copy of the class file (if you have the rights to distribute it!)
   static void prepare() {
      if (mesh == null || mesh.isClosed()) {
         Throwable var0 = null;
         Object var1 = null;

         try {
            ByteBufferBuilder var2 = new ByteBufferBuilder(768 * DefaultVertexFormat.POSITION.getVertexSize());

            try {
               BufferBuilder var3 = new BufferBuilder(var2, Mode.TRIANGLES, DefaultVertexFormat.POSITION);
               float var4 = 1.0F;
               float var5 = 0.0F;

               for (int var6 = 1; var6 <= 128; var6++) {
                  double var7 = (Math.PI * 2) * var6 / 128.0;
                  float var9 = (float)Math.cos(var7);
                  float var10 = (float)Math.sin(var7);
                  var3.addVertex(var4, 0.0F, var5);
                  var3.addVertex(var4, 1.0F, var5);
                  var3.addVertex(var9, 1.0F, var10);
                  var3.addVertex(var4, 0.0F, var5);
                  var3.addVertex(var9, 1.0F, var10);
                  var3.addVertex(var9, 0.0F, var10);
                  var4 = var9;
                  var5 = var10;
               }

               Throwable var31 = null;
               Object var32 = null;

               try {
                  MeshData var8 = var3.buildOrThrow();

                  try {
                     mesh = CelestialMesh.upload(DefaultVertexFormat.POSITION, var8.vertexBuffer());
                  } finally {
                     if (var8 != null) {
                        var8.close();
                     }
                  }
               } catch (Throwable var28) {
                  if (var31 == null) {
                     var31 = var28;
                  } else if (var31 != var28) {
                     var31.addSuppressed(var28);
                  }

                  throw var31;
               }
            } finally {
               if (var2 != null) {
                  var2.close();
               }
            }
         } catch (Throwable var30) {
            if (var0 == null) {
               var0 = var30;
            } else if (var0 != var30) {
               var0.addSuppressed(var30);
            }

            throw var0;
         }
      }
   }

   static void draw(Matrix4f var0, Matrix4f var1, Matrix4f var2, Vector3f var3, SeamLayout var4, PlanetDefinition.Rings var5, boolean var6) {
      CelestialMesh var7 = mesh;
      if (var7 != null && !var7.isClosed()) {
         Matrix4f var8 = new Matrix4f(var2)
            .m03(var5.innerRadius() * var4.radius)
            .m13(var5.outerRadius() * var4.radius)
            .m23((float)Math.toRadians(var5.tiltDegrees()))
            .m33((float)(var4.radius * var4.polarScale()));
         int var9 = var5.color();
         Vector4f var10 = new Vector4f(ARGB32.red(var9) / 255.0F, ARGB32.green(var9) / 255.0F, ARGB32.blue(var9) / 255.0F, var6 ? 1.0F : -1.0F);
         ShaderInstance var11 = CelestialShaders.RINGS.bind(var0, var1, var8, var10, var3, null);

         try {
            var7.bind();
            var7.draw(0, 768);
         } finally {
            CelestialMesh.unbind();
            var11.clear();
         }
      }
   }
}
