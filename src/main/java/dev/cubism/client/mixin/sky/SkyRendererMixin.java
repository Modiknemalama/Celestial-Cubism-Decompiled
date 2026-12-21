package dev.cubism.client.mixin.sky;

import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.VertexBuffer;
import dev.cubism.client.CubeFlight;
import dev.cubism.client.render.CubeSky;
import dev.cubism.cube.SeamLayout;
import dev.cubism.time.CubeTime;
import net.minecraft.client.Camera;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.FogRenderer;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.client.renderer.DimensionSpecialEffects.SkyType;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.material.FogType;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix3f;
import org.joml.Matrix4f;
import org.joml.Quaternionf;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.At.Shift;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(LevelRenderer.class)
public abstract class SkyRendererMixin {
   @Shadow
   private ClientLevel level;
   @Shadow
   private VertexBuffer starBuffer;

   @Shadow
   private boolean doesMobEffectBlockSky(Camera var1) {
      throw new AssertionError();
   }

   @Inject(method = "renderSky", at = @At(value = "INVOKE", target = "Ljava/lang/Runnable;run()V", shift = Shift.AFTER), cancellable = true)
   private void cubism$drawSky(Matrix4f var1, Matrix4f var2, float var3, Camera var4, boolean var5, Runnable var6, CallbackInfo var7) {
      Vec3 var8 = var4.getPosition();
      SeamLayout var9 = SeamLayout.at(this.level, Mth.floor(var8.x), Mth.floor(var8.z));
      if (var9 != null && this.level.effects().skyType() == SkyType.NORMAL) {
         double var10 = (double)this.level.getGameTime() + var3;
         Matrix3f var12 = CubeTime.celestial(var9, var9.regionOfX(Mth.floor(var8.x)), var10);
         CubeSky.setCelestial(var12);
         if (CubeSky.shadersReady()) {
            Entity var13 = var4.getEntity();
            double var14 = (double)this.level.getLevelData().getDayTime() + var3;
            CubeSky.extract(this.level, var8, var13 == null ? var8 : CubeFlight.timeFocus(var13, var3), var14, var10);
            FogType var16 = var4.getFluidInCamera();
            if (var12 != null
               && CubeSky.active()
               && CubeSky.customSky()
               && !var5
               && var16 != FogType.LAVA
               && var16 != FogType.POWDER_SNOW
               && !this.doesMobEffectBlockSky(var4)) {
               CubeSky.setMatrices(var1, var2);
               CubeSky.prepareRender();
               FogRenderer.levelFogColor();
               RenderSystem.depthMask(false);
               RenderSystem.disableCull();
               RenderSystem.enableBlend();
               CubeSky.premultipliedBlend();

               try {
                  CubeSky.renderSpace();
                  float var17 = CubeSky.starMax() * (1.0F - this.level.getRainLevel(var3));
                  if (var17 > 0.0F) {
                     RenderSystem.setShaderColor(var17, var17, var17, var17);
                     FogRenderer.setupNoFog();
                     this.starBuffer.bind();
                     this.starBuffer
                        .drawWithShader(new Matrix4f(var1).rotate(new Quaternionf().setFromNormalized(var12)), var2, GameRenderer.getPositionShader());
                     VertexBuffer.unbind();
                     var6.run();
                     RenderSystem.setShaderColor(1.0F, 1.0F, 1.0F, 1.0F);
                  }

                  CubeSky.renderAir();
                  CubeSky.renderCelestialBodies(1.0F - this.level.getRainLevel(var3));
               } finally {
                  RenderSystem.setShaderColor(1.0F, 1.0F, 1.0F, 1.0F);
                  RenderSystem.depthMask(true);
                  RenderSystem.enableCull();
                  RenderSystem.disableBlend();
                  RenderSystem.defaultBlendFunc();
               }

               var7.cancel();
            }
         }
      } else {
         CubeSky.setCelestial(null);
      }
   }
}
