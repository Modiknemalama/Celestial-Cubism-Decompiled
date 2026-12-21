package dev.cubism.client.render;

import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.VertexFormat;
import com.mojang.blaze3d.vertex.VertexFormat.Mode;
import java.io.IOException;
import java.util.Objects;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.ShaderInstance;
import net.minecraft.client.renderer.texture.AbstractTexture;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.neoforge.client.event.RegisterShadersEvent;
import org.joml.Matrix4f;
import org.joml.Vector3f;
import org.joml.Vector4f;
import org.jspecify.annotations.Nullable;

public enum CelestialShaders {
   AIR("extended_air", DefaultVertexFormat.POSITION),
   PLANET("extended_planet", DefaultVertexFormat.POSITION_COLOR),
   RINGS("planet_rings", DefaultVertexFormat.POSITION),
   SUN("solar_cube", DefaultVertexFormat.POSITION_TEX),
   PILLARS("end_pillar", DefaultVertexFormat.POSITION_TEX_COLOR);

   private final String name;
   private final VertexFormat format;
   private @Nullable ShaderInstance shader;

   CelestialShaders(String var3, VertexFormat var4) {
      this.name = var3;
      this.format = var4;
   }

   public static void register(RegisterShadersEvent var0) throws IOException {
      CelestialShaders[] var4;
      int var3 = (var4 = values()).length;

      for (int var2 = 0; var2 < var3; var2++) {
         CelestialShaders var1 = var4[var2];
         ResourceLocation var5 = ResourceLocation.fromNamespaceAndPath("cubism", var1.name);
         var0.registerShader(new ShaderInstance(var0.getResourceProvider(), var5, var1.format), var1x -> var1.shader = var1x);
      }
   }

   boolean ready() {
      return this.shader != null;
   }

   ShaderInstance bind(Matrix4f var1, Matrix4f var2, Matrix4f var3, Vector4f var4, @Nullable Vector3f var5, @Nullable AbstractTexture var6) {
      ShaderInstance var7 = Objects.requireNonNull(this.shader);
      var7.setDefaultUniforms(Mode.TRIANGLES, var1, var2, Minecraft.getInstance().getWindow());
      var7.safeGetUniform("CubismFrame").set(var3);
      var7.safeGetUniform("CubismParameters").set(var4);
      if (var5 != null) {
         var7.safeGetUniform("CubismSun").set(var5);
      }

      if (var6 != null) {
         var7.setSampler("Sampler0", var6);
      }

      var7.apply();
      return var7;
   }
}
