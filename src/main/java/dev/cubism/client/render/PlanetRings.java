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

   static void prepare() {
      if (mesh == null || mesh.isClosed()) {
         ByteBufferBuilder buffer = new ByteBufferBuilder(VERTICES * DefaultVertexFormat.POSITION.getVertexSize());
         try {
            BufferBuilder builder = new BufferBuilder(buffer, Mode.TRIANGLES, DefaultVertexFormat.POSITION);
            float x = 1.0F;
            float z = 0.0F;

            for (int side = 1; side <= SIDES; side++) {
               double angle = (Math.PI * 2.0) * side / SIDES;
               float nextX = (float)Math.cos(angle);
               float nextZ = (float)Math.sin(angle);
               builder.addVertex(x, 0.0F, z);
               builder.addVertex(x, 1.0F, z);
               builder.addVertex(nextX, 1.0F, nextZ);
               builder.addVertex(x, 0.0F, z);
               builder.addVertex(nextX, 1.0F, nextZ);
               builder.addVertex(nextX, 0.0F, nextZ);
               x = nextX;
               z = nextZ;
            }

            MeshData meshData = builder.buildOrThrow();
            try {
               mesh = CelestialMesh.upload(DefaultVertexFormat.POSITION, meshData.vertexBuffer());
            } finally {
               meshData.close();
            }
         } finally {
            buffer.close();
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
