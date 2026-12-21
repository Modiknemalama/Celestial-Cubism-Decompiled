package dev.cubism.client.render;

import com.mojang.blaze3d.shaders.Uniform;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.VertexBuffer;
import com.mojang.blaze3d.vertex.VertexSorting;
import dev.cubism.client.SeamClient;
import dev.cubism.cube.SeamLayout;
import dev.cubism.seam.SeamInteraction;
import it.unimi.dsi.fastutil.longs.Long2ObjectOpenHashMap;
import it.unimi.dsi.fastutil.longs.LongLinkedOpenHashSet;
import it.unimi.dsi.fastutil.longs.LongOpenHashSet;
import it.unimi.dsi.fastutil.objects.ObjectIterator;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.ShaderInstance;
import net.minecraft.client.renderer.chunk.RenderRegionCache;
import net.minecraft.client.renderer.chunk.SectionRenderDispatcher;
import net.minecraft.client.renderer.chunk.SectionRenderDispatcher.RenderSection;
import net.minecraft.client.renderer.culling.Frustum;
import net.minecraft.core.BlockPos;
import net.minecraft.core.SectionPos;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.level.chunk.LevelChunkSection;
import net.minecraft.world.level.chunk.status.ChunkStatus;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix4f;
import org.jspecify.annotations.Nullable;

public final class SeamTerrainRenderer {
   private static final int BUILDS_PER_FRAME = 12;
   private static final int SORTS_PER_FRAME = 6;
   private static final LongOpenHashSet chunks = new LongOpenHashSet();
   private static final LongLinkedOpenHashSet pending = new LongLinkedOpenHashSet();
   private static final Long2ObjectOpenHashMap<SeamTerrainRenderer.Section> sections = new Long2ObjectOpenHashMap();
   private static final List<SeamTerrainRenderer.Visible> visible = new ArrayList<>();
   private static final Long2ObjectOpenHashMap<int[][]> seamRanges = new Long2ObjectOpenHashMap();
   private static final int[][] NO_RANGES = new int[0][];
   private static boolean markingAcross;
   private static @Nullable SectionRenderDispatcher dispatcher;
   private static @Nullable Vec3 lastSortCamera;
   private static int lastSortFace = -1;

   private SeamTerrainRenderer() {
   }

   public static void loaded(ChunkPos var0) {
      long var1 = var0.toLong();
      chunks.add(var1);
      pending.add(var1);
      queueNeighbours(var0);
   }

   public static void unloaded(ChunkPos var0) {
      long var1 = var0.toLong();
      chunks.remove(var1);
      pending.remove(var1);
      ObjectIterator var3 = sections.values().iterator();

      while (var3.hasNext()) {
         SeamTerrainRenderer.Section var4 = (SeamTerrainRenderer.Section)var3.next();
         if (var4.column == var1) {
            var4.releaseBuffers();
            var3.remove();
         }
      }

      queueNeighbours(var0);
   }

   private static void queueNeighbours(ChunkPos var0) {
      for (int var1 = -1; var1 <= 1; var1++) {
         for (int var2 = -1; var2 <= 1; var2++) {
            long var3 = ChunkPos.asLong(var0.x + var1, var0.z + var2);
            if (chunks.contains(var3)) {
               pending.add(var3);
            }
         }
      }
   }

   public static void dirty(int var0, int var1, int var2, boolean var3) {
      SeamTerrainRenderer.Section var4 = (SeamTerrainRenderer.Section)sections.get(SectionPos.asLong(var0, var1, var2));
      if (var4 != null) {
         var4.setDirty(var3);
      } else {
         long var5 = ChunkPos.asLong(var0, var2);
         if (chunks.contains(var5)) {
            pending.add(var5);
         }
      }
   }

   public static void markAcrossSeamDirty(LevelRenderer var0, int var1, int var2, int var3) {
      SeamLayout var4 = SeamClient.layout;
      if (!markingAcross && var4 != null) {
         int[][] var5 = (int[][])seamRanges.computeIfAbsent(SectionPos.asLong(var1, var2, var3), var4x -> rangesAcross(var4, var1, var2, var3));
         markingAcross = true;

         try {
            int[][] var9 = var5;
            int var8 = var5.length;

            for (int var7 = 0; var7 < var8; var7++) {
               int[] var6 = var9[var7];
               if (var6 != null) {
                  for (int var10 = var6[0]; var10 <= var6[3]; var10++) {
                     for (int var11 = var6[1]; var11 <= var6[4]; var11++) {
                        for (int var12 = var6[2]; var12 <= var6[5]; var12++) {
                           var0.setSectionDirty(var10, var11, var12);
                        }
                     }
                  }
               }
            }
         } finally {
            markingAcross = false;
         }
      }
   }

   public static void markAcrossSeamsDirty(ClientLevel var0, ChunkPos var1) {
      SeamLayout var2 = SeamClient.layout;
      if (var2 != null && var2.inRegion(var1.getMiddleBlockX(), var1.getMiddleBlockZ())) {
         int var3 = var2.offsetX(var2.regionOfX(var1.getMiddleBlockX()));
         int[] var4 = new int[3];
         LongOpenHashSet var5 = new LongOpenHashSet();

         for (int var6 = var1.getMinBlockX(); var6 <= var1.getMaxBlockX(); var6++) {
            for (int var7 = var1.getMinBlockZ(); var7 <= var1.getMaxBlockZ(); var7++) {
               int var8 = var2.centerY + Math.max(Math.abs(var6 - var3), Math.abs(var7)) - 1;
               if (!var0.isOutsideBuildHeight(var8) && var2.ownerStorage(var6, var8, var7, var4)) {
                  var5.add(
                     SectionPos.asLong(
                        SectionPos.blockToSectionCoord(var4[0]), SectionPos.blockToSectionCoord(var4[1]), SectionPos.blockToSectionCoord(var4[2])
                     )
                  );
               }
            }
         }

         LevelRenderer var10 = Minecraft.getInstance().levelRenderer;

         for (long var11 : var5) {
            var10.setSectionDirty(SectionPos.x(var11), SectionPos.y(var11), SectionPos.z(var11));
         }
      }
   }

   private static int[][] rangesAcross(SeamLayout var0, int var1, int var2, int var3) {
      int var4 = SectionPos.sectionToBlockCoord(var1) - 1;
      int var5 = SectionPos.sectionToBlockCoord(var2) - 1;
      int var6 = SectionPos.sectionToBlockCoord(var3) - 1;
      int[] var7 = new int[3];
      int var8 = 0;

      for (int var9 = 0; var9 < 8; var9++) {
         if (outside(var0, var4 + ((var9 & 1) != 0 ? 17 : 0), var5 + ((var9 & 2) != 0 ? 17 : 0), var6 + ((var9 & 4) != 0 ? 17 : 0), var7)) {
            var8++;
         }
      }

      if (var8 != 0 && (var8 != 8 || !outside(var0, var4 + 9, var5 + 9, var6 + 9, var7))) {
         int[][] var18 = new int[SeamLayout.FACES.length][];

         for (int var10 = 0; var10 <= 17; var10++) {
            for (int var11 = 0; var11 <= 17; var11++) {
               boolean var12 = var10 == 0 || var10 == 17 || var11 == 0 || var11 == 17;

               for (byte var13 = 0; var13 <= 17; var13 += var12 ? 1 : 17) {
                  if (outside(var0, var4 + var10, var5 + var11, var6 + var13, var7)) {
                     int var14 = var0.regionOfX(var7[0]);
                     int[] var15 = var18[var14];
                     if (var15 == null) {
                        var15 = var18[var14] = new int[]{
                           Integer.MAX_VALUE, Integer.MAX_VALUE, Integer.MAX_VALUE, Integer.MIN_VALUE, Integer.MIN_VALUE, Integer.MIN_VALUE
                        };
                     }

                     for (int var16 = 0; var16 < 3; var16++) {
                        int var17 = SectionPos.blockToSectionCoord(var7[var16]);
                        var15[var16] = Math.min(var15[var16], var17);
                        var15[var16 + 3] = Math.max(var15[var16 + 3], var17);
                     }
                  }
               }
            }
         }

         return var18;
      } else {
         return NO_RANGES;
      }
   }

   private static boolean outside(SeamLayout var0, int var1, int var2, int var3, int[] var4) {
      return var0.ownerStorage(var1, var2, var3, var4) && (var4[0] != var1 || var4[1] != var2 || var4[2] != var3);
   }

   public static void reset() {
      sections.values().forEach(RenderSection::releaseBuffers);
      sections.clear();
      visible.clear();
      pending.clear();
      pending.addAll(chunks);
      dispatcher = null;
      lastSortCamera = null;
      lastSortFace = -1;
   }

   public static void clear() {
      seamRanges.clear();
      chunks.clear();
      reset();
   }

   public static void prepare(LevelRenderer var0, ClientLevel var1, Vec3 var2) {
      visible.clear();
      SeamLayout var3 = SeamClient.layout;
      SectionRenderDispatcher var4 = var0.getSectionRenderDispatcher();
      int var5 = var3 == null ? -1 : SeamInteraction.regionFace(var3, var2.x, var2.z);
      if (var5 >= 0 && var4 != null && !SeamClient.SODIUM) {
         if (dispatcher != var4) {
            reset();
            dispatcher = var4;
         }

         scanPending(var1, var4);
         Frustum var6 = var0.getFrustum();

         for (SeamTerrainRenderer.Section var7 : sections.values()) {
            int var9 = SeamInteraction.regionFace(var3, var7.getOrigin().getX() + 8.0, var7.getOrigin().getZ() + 8.0);
            if (var9 >= 0 && !SeamClient.faceHidden(var3, var2, var9)) {
               int[] var10 = var3.motion(var9, var5);
               if (var10[4] != -1 || SeamClient.seesOpposite(var3, var2, Minecraft.getInstance().options.getEffectiveRenderDistance() * 16.0)) {
                  AABB var11 = var7.shownBox(var10);
                  if (var6 == null || var6.isVisible(var11)) {
                     Vec3 var12 = SeamInteraction.move(var10, Vec3.atLowerCornerOf(var7.getOrigin()));
                     double var13 = var11.getCenter().distanceToSqr(var2);
                     var7.camera = SeamInteraction.move(var3.motion(var5, var9), var2);
                     var7.distance = var13;
                     visible.add(new SeamTerrainRenderer.Visible(var7, var10, var12, var13));
                  }
               }
            }
         }

         visible.sort(Comparator.comparingDouble(SeamTerrainRenderer.Visible::distance));
         RenderRegionCache var15 = new RenderRegionCache();
         int var16 = 0;
         boolean var17 = false;

         for (SeamTerrainRenderer.Visible var18 : visible) {
            SeamTerrainRenderer.Section var22 = var18.section();
            if (var22.isDirty()) {
               if (!var17 && var22.isDirtyFromPlayer()) {
                  var4.rebuildSectionSync(var22, var15);
                  var17 = true;
               } else {
                  var22.rebuildSectionAsync(var4, var15);
               }

               var22.setNotDirty();
               if (++var16 == 12) {
                  break;
               }
            }
         }

         if (lastSortFace != var5 || lastSortCamera == null || lastSortCamera.distanceToSqr(var2) > 1.0) {
            lastSortFace = var5;
            lastSortCamera = var2;
            int var19 = 0;

            for (SeamTerrainRenderer.Visible var21 : visible) {
               if (var21.section().resortTransparency(RenderType.translucent(), var4)) {
                  if (++var19 == 6) {
                     break;
                  }
               }
            }
         }
      }
   }

   private static void scanPending(ClientLevel var0, SectionRenderDispatcher var1) {
      while (!pending.isEmpty()) {
         long var2 = pending.removeFirstLong();
         int var4 = ChunkPos.getX(var2);
         int var5 = ChunkPos.getZ(var2);
         LevelChunk var6 = var0.getChunkSource().getChunk(var4, var5, ChunkStatus.FULL, false);
         if (var6 != null) {
            LevelChunkSection[] var7 = var6.getSections();

            for (int var8 = 0; var8 < var7.length; var8++) {
               int var9 = var6.getSectionYFromSectionIndex(var8);
               long var10 = SectionPos.asLong(var4, var9, var5);
               SeamTerrainRenderer.Section var12 = (SeamTerrainRenderer.Section)sections.get(var10);
               if (var7[var8].hasOnlyAir()) {
                  if (var12 != null) {
                     var12.releaseBuffers();
                     sections.remove(var10);
                  }
               } else if (var12 == null) {
                  sections.put(var10, new SeamTerrainRenderer.Section(var1, SectionPos.of(var4, var9, var5).origin(), var2));
               } else {
                  var12.setDirty(false);
               }
            }
         }
      }
   }

   public static void draw(RenderType var0, Vec3 var1, Matrix4f var2) {
      if (!visible.isEmpty()) {
         ShaderInstance var3 = RenderSystem.getShader();
         if (var3 != null) {
            boolean var4 = var0 == RenderType.translucent();
            Uniform var5 = var3.CHUNK_OFFSET;
            Uniform var6 = var3.MODEL_VIEW_MATRIX;
            if (var6 != null) {
               Matrix4f var7 = new Matrix4f();
               Matrix4f var8 = new Matrix4f();
               if (var5 != null) {
                  var5.set(0.0F, 0.0F, 0.0F);
                  var5.upload();
               }

               try {
                  for (int var9 = 0; var9 < visible.size(); var9++) {
                     SeamTerrainRenderer.Visible var10 = visible.get(var4 ? visible.size() - var9 - 1 : var9);
                     SeamTerrainRenderer.Section var11 = var10.section();
                     if (!var11.getCompiled().isEmpty(var0)) {
                        Vec3 var12 = var10.origin();
                        int[] var13 = var10.motion();
                        var8.set(
                           var13[0], var13[3], var13[6], 0.0F, var13[1], var13[4], var13[7], 0.0F, var13[2], var13[5], var13[8], 0.0F, 0.0F, 0.0F, 0.0F, 1.0F
                        );
                        var7.set(var2).translate((float)(var12.x - var1.x), (float)(var12.y - var1.y), (float)(var12.z - var1.z)).mul(var8);
                        var6.set(var7);
                        var6.upload();
                        VertexBuffer var14 = var11.getBuffer(var0);
                        var14.bind();
                        var14.draw();
                     }
                  }
               } finally {
                  var6.set(var2);
                  var6.upload();
               }
            }
         }
      }
   }

   public static final class Section extends RenderSection {
      private final long column;
      private volatile Vec3 camera = Vec3.ZERO;
      private double distance;
      private int @Nullable [] cachedMotion;
      private @Nullable AABB cachedBox;

      private Section(SectionRenderDispatcher var1, BlockPos var2, long var3) {
         super(var1, -1, var2.getX(), var2.getY(), var2.getZ());
         this.column = var3;
      }

      private AABB shownBox(int[] var1) {
         AABB var2 = this.cachedBox;
         if (var2 == null || this.cachedMotion != var1) {
            Vec3 var3 = Vec3.atLowerCornerOf(this.getOrigin());
            this.cachedBox = var2 = new AABB(SeamInteraction.move(var1, var3), SeamInteraction.move(var1, var3.add(16.0, 16.0, 16.0)));
            this.cachedMotion = var1;
         }

         return var2;
      }

      public boolean hasAllNeighbors() {
         return true;
      }

      protected double getDistToPlayerSqr() {
         return this.distance;
      }

      public VertexSorting seamSorting() {
         Vec3 var1 = this.camera.subtract(Vec3.atLowerCornerOf(this.getOrigin()));
         return VertexSorting.byDistance((float)var1.x, (float)var1.y, (float)var1.z);
      }
   }

   private record Visible(SeamTerrainRenderer.Section section, int[] motion, Vec3 origin, double distance) {
   }
}
