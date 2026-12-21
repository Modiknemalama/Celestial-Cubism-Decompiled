package dev.cubism.client.render;

import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.ByteBufferBuilder;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.MeshData;
import com.mojang.blaze3d.vertex.VertexFormat.Mode;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.ShaderInstance;
import net.minecraft.client.renderer.texture.AbstractTexture;
import net.minecraft.resources.ResourceLocation;
import org.joml.Matrix4f;
import org.joml.Vector3f;
import org.joml.Vector4f;
import org.jspecify.annotations.Nullable;

final class SolarView {
   private static final ResourceLocation TEXTURE = ResourceLocation.withDefaultNamespace("textures/environment/sun.png");
   private static @Nullable CelestialMesh mesh;
   private static @Nullable AbstractTexture texture;

   private SolarView() {
   }

   static void prepare(int var0) {
      texture = Minecraft.getInstance().getTextureManager().getTexture(TEXTURE);
      if (mesh == null || mesh.isClosed()) {
         mesh = build(var0);
      }
   }

   static void draw(Matrix4f var0, Matrix4f var1, Matrix4f var2, float var3, float var4) {
      CelestialMesh var5 = mesh;
      AbstractTexture var6 = texture;
      if (var5 != null && var6 != null) {
         ShaderInstance var7 = CelestialShaders.SUN.bind(var0, var1, var2, new Vector4f(var3, var4, 0.0F, 0.0F), null, var6);
         RenderSystem.enableCull();

         try {
            var5.bind();
            var5.draw(0, 36);
         } finally {
            CelestialMesh.unbind();
            var7.clear();
            RenderSystem.disableCull();
         }
      }
   }

   private static CelestialMesh build(float radius) {
      ByteBufferBuilder buffer = new ByteBufferBuilder(36 * DefaultVertexFormat.POSITION_TEX.getVertexSize());
      try {
         BufferBuilder builder = new BufferBuilder(buffer, Mode.TRIANGLES, DefaultVertexFormat.POSITION_TEX);
         for (int axis = 0; axis < 3; axis++) {
            for (int side : new int[]{-1, 1}) {
               int[] indices = side > 0 ? new int[]{0, 1, 3, 3, 2, 0} : new int[]{0, 2, 3, 3, 1, 0};
               for (int index : indices) {
                  float u = index & 1;
                  float v = index >> 1;
                  Vector3f vertex = new Vector3f()
                     .setComponent(axis, side * radius)
                     .setComponent((axis + 1) % 3, (2.0F * u - 1.0F) * radius)
                     .setComponent((axis + 2) % 3, (2.0F * v - 1.0F) * radius);
                  builder.addVertex(vertex.x, vertex.y, vertex.z).setUv(u, 1.0F - v);
               }
            }
         }

         MeshData meshData = builder.buildOrThrow();
         try {
            return CelestialMesh.upload(DefaultVertexFormat.POSITION_TEX, meshData.vertexBuffer());
         } finally {
            meshData.close();
         }
      } finally {
         buffer.close();
      }
   }

}
