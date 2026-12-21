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

   // $VF: Could not inline inconsistent finally blocks
   // Please report this to the Vineflower issue tracker, at https://github.com/Vineflower/vineflower/issues with a copy of the class file (if you have the rights to distribute it!)
   private static CelestialMesh build(float var0) {
      Throwable var1 = null;
      Object var2 = null;

      try {
         ByteBufferBuilder var3 = new ByteBufferBuilder(36 * DefaultVertexFormat.POSITION_TEX.getVertexSize());

         CelestialMesh var10000;
         try {
            BufferBuilder var4 = new BufferBuilder(var3, Mode.TRIANGLES, DefaultVertexFormat.POSITION_TEX);

            for (int var5 = 0; var5 < 3; var5++) {
               int[] var9;
               int var8 = (var9 = new int[]{-1, 1}).length;

               for (int var7 = 0; var7 < var8; var7++) {
                  int var6 = var9[var7];
                  int[] var10 = var6 > 0 ? new int[]{0, 1, 3, 3, 2, 0} : new int[]{0, 2, 3, 3, 1, 0};
                  int[] var14 = var10;
                  int var13 = var10.length;

                  for (int var12 = 0; var12 < var13; var12++) {
                     int var11 = var14[var12];
                     float var15 = var11 & 1;
                     float var16 = var11 >> 1;
                     Vector3f var17 = new Vector3f()
                        .setComponent(var5, var6 * var0)
                        .setComponent((var5 + 1) % 3, (2.0F * var15 - 1.0F) * var0)
                        .setComponent((var5 + 2) % 3, (2.0F * var16 - 1.0F) * var0);
                     var4.addVertex(var17.x, var17.y, var17.z).setUv(var15, 1.0F - var16);
                  }
               }
            }

            Throwable var38 = null;
            Object var39 = null;

            try {
               MeshData var40 = var4.buildOrThrow();

               try {
                  var10000 = CelestialMesh.upload(DefaultVertexFormat.POSITION_TEX, var40.vertexBuffer());
               } finally {
                  if (var40 != null) {
                     var40.close();
                  }
               }
            } catch (Throwable var35) {
               if (var38 == null) {
                  var38 = var35;
               } else if (var38 != var35) {
                  var38.addSuppressed(var35);
               }

               throw var38;
            }
         } finally {
            if (var3 != null) {
               var3.close();
            }
         }

         return var10000;
      } catch (Throwable var37) {
         if (var1 == null) {
            var1 = var37;
         } else if (var1 != var37) {
            var1.addSuppressed(var37);
         }

         throw var1;
      }
   }
}
