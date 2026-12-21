package dev.cubism.client.render;

import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.ByteBufferBuilder;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.MeshData;
import com.mojang.blaze3d.vertex.VertexFormat.Mode;
import dev.cubism.cube.SeamLayout;
import dev.cubism.end.EndPillarGrids;
import dev.cubism.end.EndPlanet;
import dev.cubism.seam.SeamInteraction;
import java.util.EnumMap;
import java.util.HashSet;
import java.util.Locale;
import java.util.Map;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.ShaderInstance;
import net.minecraft.client.renderer.texture.AbstractTexture;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix4f;
import org.joml.Matrix4fc;
import org.joml.Vector4f;
import org.jspecify.annotations.Nullable;

public final class EndPillarRenderer {
   private static final int[][] FACES = new int[][]{{0, 4, 6, 2}, {1, 3, 7, 5}, {0, 1, 5, 4}, {2, 6, 7, 3}, {0, 2, 3, 1}, {4, 5, 7, 6}};
   private static final int[] TRIANGLES = new int[]{0, 1, 2, 0, 2, 3};
   private static final int[] SHADES = new int[]{165, 191, 128, 255, 178, 204};
   private static final Map<EndPillarGrids.Material, EndPillarRenderer.Mesh> MESHES = new EnumMap<>(EndPillarGrids.Material.class);

   private EndPillarRenderer() {
   }

   public static void prepare(Vec3 var0) {
      SeamLayout var1 = cameraLayout(var0);
      if (var1 != null && var1.gridId().equals(EndPlanet.ID)) {
         EndPillarGrids.Material[] var5;
         int var4 = (var5 = EndPillarGrids.Material.values()).length;

         for (int var3 = 0; var3 < var4; var3++) {
            EndPillarGrids.Material var2 = var5[var3];
            MESHES.computeIfAbsent(var2, EndPillarRenderer::build);
         }
      }
   }

   public static void draw(Matrix4fc var0, Matrix4f var1, Vec3 var2) {
      SeamLayout var3 = cameraLayout(var2);
      if (var3 != null && var0 != null && !MESHES.isEmpty() && CelestialShaders.PILLARS.ready()) {
         int var4 = SeamInteraction.regionFace(var3, var2.x, var2.z);
         if (var4 >= 0) {
            Vec3 var5 = EndPillarGrids.storage(var3, var4, Vec3.ZERO).subtract(var2);
            float var6 = EndCloak.visibility(var5.length());
            if (!(var6 <= 0.0F)) {
               int[] var7 = var3.rotation(var4);
               double var8 = EndOrbitClock.frame();
               Matrix4f var10 = new Matrix4f(var0)
                  .translate((float)var5.x, (float)var5.y, (float)var5.z)
                  .mul(new Matrix4f(var7[0], var7[1], var7[2], 0.0F, var7[3], var7[4], var7[5], 0.0F, var7[6], var7[7], var7[8], 0.0F, 0.0F, 0.0F, 0.0F, 1.0F))
                  .rotateY((float)EndPillarGrids.angle(var8));
               RenderSystem.enableDepthTest();
               RenderSystem.depthMask(true);
               RenderSystem.disableCull();

               try {
                  for (EndPillarRenderer.Mesh var11 : MESHES.values()) {
                     ShaderInstance var13 = CelestialShaders.PILLARS
                        .bind(var10, var1, new Matrix4f(), new Vector4f(1.0F, 1.0F, 1.0F, var6), null, var11.texture);

                     try {
                        var11.vertices.bind();
                        var11.vertices.draw(0, var11.count);
                     } finally {
                        CelestialMesh.unbind();
                        var13.clear();
                     }
                  }
               } finally {
                  RenderSystem.enableCull();
               }
            }
         }
      }
   }

   private static @Nullable SeamLayout cameraLayout(Vec3 var0) {
      ClientLevel var1 = Minecraft.getInstance().level;
      if (var1 != null && var0 != null) {
         SeamLayout var2 = SeamLayout.at(var1, BlockPos.containing(var0));
         return var2 != null && var2.gridId().equals(EndPlanet.ID) ? var2 : null;
      } else {
         return null;
      }
   }

   public static void close() {
      MESHES.values().forEach(var0 -> var0.vertices.close());
      MESHES.clear();
   }

   private static EndPillarRenderer.Mesh build(EndPillarGrids.Material material) {
      ByteBufferBuilder buffer = new ByteBufferBuilder(1048576);
      try {
         BufferBuilder builder = new BufferBuilder(buffer, Mode.TRIANGLES, DefaultVertexFormat.POSITION_TEX_COLOR);
         for (EndPillarGrids.Grid grid : EndPillarGrids.GRIDS) {
            for (EndPillarGrids.Pillar pillar : grid.pillars()) {
               HashSet<BlockPos> obsidianCentres = new HashSet<>();
               if (material == EndPillarGrids.Material.OBSIDIAN) {
                  for (EndPillarGrids.Piece piece : pillar.pieces()) {
                     if (piece.material() == EndPillarGrids.Material.OBSIDIAN) {
                        obsidianCentres.add(BlockPos.containing(piece.bounds().getCenter()));
                     }
                  }
               }

               for (EndPillarGrids.Piece piece : pillar.pieces()) {
                  if (piece.material() == material) {
                     byte sideMask = 0;
                     if (material == EndPillarGrids.Material.OBSIDIAN) {
                        BlockPos centre = BlockPos.containing(piece.bounds().getCenter());
                        if (obsidianCentres.contains(centre.west())) {
                           sideMask |= 1;
                        }
                        if (obsidianCentres.contains(centre.east())) {
                           sideMask |= 2;
                        }
                        if (obsidianCentres.contains(centre.north())) {
                           sideMask |= 16;
                        }
                        if (obsidianCentres.contains(centre.south())) {
                           sideMask |= 32;
                        }
                     }

                     box(builder, piece.bounds().move(pillar.centre()), sideMask);
                  }
               }
            }
         }

         MeshData meshData = builder.buildOrThrow();
         try {
            String textureName = material.name().toLowerCase(Locale.ROOT);
            AbstractTexture texture = Minecraft.getInstance()
               .getTextureManager()
               .getTexture(ResourceLocation.withDefaultNamespace("textures/block/" + textureName + ".png"));
            return new EndPillarRenderer.Mesh(
               texture,
               CelestialMesh.upload(DefaultVertexFormat.POSITION_TEX_COLOR, meshData.vertexBuffer()),
               meshData.drawState().vertexCount()
            );
         } finally {
            meshData.close();
         }
      } finally {
         buffer.close();
      }
   }

   private static void box(BufferBuilder var0, AABB var1, int var2) {
      for (int var3 = 0; var3 < FACES.length; var3++) {
         if ((var2 & 1 << var3) == 0) {
            int[] var7 = TRIANGLES;
            int var6 = TRIANGLES.length;

            for (int var5 = 0; var5 < var6; var5++) {
               int var4 = var7[var5];
               int var8 = FACES[var3][var4];
               float var9 = (float)((var8 & 1) == 0 ? var1.minX : var1.maxX);
               float var10 = (float)((var8 & 2) == 0 ? var1.minY : var1.maxY);
               float var11 = (float)((var8 & 4) == 0 ? var1.minZ : var1.maxZ);
               float var12 = var3 < 2 ? var11 : var9;
               float var13 = var3 != 2 && var3 != 3 ? -var10 : var11;
               int var14 = SHADES[var3];
               var0.addVertex(var9, var10, var11).setUv(var12, var13).setColor(var14, var14, var14, 255);
            }
         }
      }
   }

   private record Mesh(AbstractTexture texture, CelestialMesh vertices, int count) {
   }
}
