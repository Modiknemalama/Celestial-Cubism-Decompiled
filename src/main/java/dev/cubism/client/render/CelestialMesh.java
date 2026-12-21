package dev.cubism.client.render;

import com.mojang.blaze3d.platform.GlStateManager;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.BufferUploader;
import com.mojang.blaze3d.vertex.VertexFormat;
import java.nio.ByteBuffer;
import org.lwjgl.opengl.GL30;

final class CelestialMesh implements AutoCloseable {
   private final int array;
   private int buffer;

   CelestialMesh(VertexFormat var1, int var2) {
      RenderSystem.assertOnRenderThread();
      this.array = GL30.glGenVertexArrays();
      this.buffer = GL30.glGenBuffers();
      BufferUploader.reset();
      GlStateManager._glBindVertexArray(this.array);
      GlStateManager._glBindBuffer(34962, this.buffer);
      GL30.glBufferData(34962, var2, 35044);
      var1.setupBufferState();
      GlStateManager._glBindVertexArray(0);
      GlStateManager._glBindBuffer(34962, 0);
   }

   static CelestialMesh upload(VertexFormat var0, ByteBuffer var1) {
      CelestialMesh var2 = new CelestialMesh(var0, var1.remaining());
      var2.write(0, var1);
      return var2;
   }

   void write(int var1, ByteBuffer var2) {
      GlStateManager._glBindBuffer(34962, this.buffer);
      GL30.glBufferSubData(34962, var1, var2);
      GlStateManager._glBindBuffer(34962, 0);
   }

   void bind() {
      BufferUploader.reset();
      GlStateManager._glBindVertexArray(this.array);
   }

   void draw(int var1, int var2) {
      GL30.glDrawArrays(4, var1, var2);
   }

   static void unbind() {
      GlStateManager._glBindVertexArray(0);
   }

   boolean isClosed() {
      return this.buffer == 0;
   }

   @Override
   public void close() {
      RenderSystem.assertOnRenderThread();
      if (this.buffer != 0) {
         GlStateManager._glDeleteBuffers(this.buffer);
         GlStateManager._glDeleteVertexArrays(this.array);
         this.buffer = 0;
      }
   }
}
