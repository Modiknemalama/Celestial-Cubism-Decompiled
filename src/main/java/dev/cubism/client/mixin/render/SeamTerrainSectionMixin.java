package dev.cubism.client.mixin.render;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.mojang.blaze3d.vertex.VertexSorting;
import dev.cubism.client.render.SeamTerrainRenderer;
import java.util.Collection;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.client.renderer.chunk.SectionRenderDispatcher.RenderSection;
import net.minecraft.world.level.block.entity.BlockEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(RenderSection.class)
public abstract class SeamTerrainSectionMixin {
   @Inject(method = "createVertexSorting", at = @At("HEAD"), cancellable = true)
   private void cubism$sortFromFaceCamera(CallbackInfoReturnable<VertexSorting> var1) {
      SeamTerrainSectionMixin var3 = this;
      if ((Object)this instanceof SeamTerrainRenderer.Section) {
         SeamTerrainRenderer.Section var2 = (SeamTerrainRenderer.Section)(Object)var3;
         var1.setReturnValue(var2.seamSorting());
      }
   }

   @WrapOperation(
      method = "updateGlobalBlockEntities",
      at = @At(
         value = "INVOKE",
         target = "Lnet/minecraft/client/renderer/LevelRenderer;updateGlobalBlockEntities(Ljava/util/Collection;Ljava/util/Collection;)V"
      )
   )
   private void cubism$keepDetachedEntitiesOutOfVanilla(LevelRenderer var1, Collection<BlockEntity> var2, Collection<BlockEntity> var3, Operation<Void> var4) {
      if (!((Object)this instanceof SeamTerrainRenderer.Section)) {
         var4.call(new Object[]{var1, var2, var3});
      }
   }

   @WrapOperation(
      method = "setCompiled",
      at = @At(
         value = "INVOKE",
         target = "Lnet/minecraft/client/renderer/LevelRenderer;addRecentlyCompiledSection(Lnet/minecraft/client/renderer/chunk/SectionRenderDispatcher$RenderSection;)V"
      )
   )
   private void cubism$skipVanillaOcclusionGraph(LevelRenderer var1, RenderSection var2, Operation<Void> var3) {
      if (!(var2 instanceof SeamTerrainRenderer.Section)) {
         var3.call(new Object[]{var1, var2});
      }
   }
}
