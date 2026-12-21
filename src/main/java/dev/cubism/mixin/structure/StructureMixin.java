package dev.cubism.mixin.structure;

import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import dev.cubism.cube.SeamLayout;
import dev.cubism.debug.StructureAudit;
import dev.cubism.worldgen.structure.StructureMargins;
import dev.cubism.worldgen.structure.WholeRooms;
import java.util.List;
import java.util.Optional;
import java.util.function.Predicate;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.RegistryAccess;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.LevelHeightAccessor;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.biome.BiomeSource;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.levelgen.RandomState;
import net.minecraft.world.level.levelgen.Heightmap.Types;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.level.levelgen.structure.BuiltinStructures;
import net.minecraft.world.level.levelgen.structure.Structure;
import net.minecraft.world.level.levelgen.structure.StructurePiece;
import net.minecraft.world.level.levelgen.structure.StructureStart;
import net.minecraft.world.level.levelgen.structure.StructureType;
import net.minecraft.world.level.levelgen.structure.Structure.GenerationContext;
import net.minecraft.world.level.levelgen.structure.Structure.GenerationStub;
import net.minecraft.world.level.levelgen.structure.pieces.PiecesContainer;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructureTemplateManager;
import org.jspecify.annotations.Nullable;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(Structure.class)
public abstract class StructureMixin {
   @Unique
   private static final int FORTRESS_TRIES = 16;
   @Unique
   private static final int MAX_SHIFT = 16;

   @Unique
   private static @Nullable StructureStart cubism$shiftOntoFace(
      SeamLayout var0, int var1, Structure var2, StructureStart var3, ChunkGenerator var4, LevelHeightAccessor var5, RandomState var6
   ) {
      BoundingBox var7 = (BoundingBox)BoundingBox.encapsulatingBoxes(var3.getPieces().stream().map(StructurePiece::getBoundingBox).toList()).orElseThrow();
      int var8 = cubism$stepInside(var7.minX() - var1, var7.maxX() - var1, var0.radius);
      int var9 = cubism$stepInside(var7.minZ(), var7.maxZ(), var0.radius);
      if (Math.abs(var8) <= 16 && Math.abs(var9) <= 16) {
         int var10 = 0;
         Optional<Types> var11 = var2 instanceof JigsawStructureAccessor var12 ? var12.cubism$projectStartToHeightmap() : Optional.empty();
         if (var11.isPresent()) {
            BoundingBox var13 = ((StructurePiece)var3.getPieces().getFirst()).getBoundingBox();
            int var14 = (var13.minX() + var13.maxX()) / 2;
            int var15 = (var13.minZ() + var13.maxZ()) / 2;
            var10 = var4.getFirstFreeHeight(var14 + var8, var15 + var9, (Types)var11.get(), var5, var6)
               - var4.getFirstFreeHeight(var14, var15, (Types)var11.get(), var5, var6);
         }

         int var16 = var10;
         List<StructurePiece> var17 = var3.getPieces();
         var17.forEach(var3x -> var3x.move(var8, var16, var9));
         return new StructureStart(var2, var3.getChunkPos(), var3.getReferences(), new PiecesContainer(var17));
      } else {
         return null;
      }
   }

   @Unique
   private static int cubism$stepInside(int var0, int var1, int var2) {
      int var3 = var2 - 1;
      if (var1 - var0 > 2 * var3) {
         return Integer.MAX_VALUE;
      } else {
         return var1 > var3 ? var3 - var1 : (var0 < -var3 ? -var3 - var0 : 0);
      }
   }

   @ModifyReturnValue(method = "findValidGenerationPoint", at = @At("RETURN"))
   private Optional<GenerationStub> cubism$startInsideWedge(Optional<GenerationStub> var1, GenerationContext var2) {
      SeamLayout var3 = SeamLayout.of(var2.chunkGenerator());
      if (!var1.isEmpty() && var3 != null) {
         BlockPos var4 = ((GenerationStub)var1.get()).position();
         StructureType var5 = ((Structure)(Object)this).type();
         if (var5 != StructureType.MINESHAFT && var5 != StructureType.STRONGHOLD) {
            return var3.insideWedge(var4.getX(), var4.getY(), var4.getZ()) ? var1 : Optional.empty();
         } else {
            return var1;
         }
      } else {
         return var1;
      }
   }

   @WrapMethod(method = "generate")
   private StructureStart cubism$startFits(
      RegistryAccess var1,
      ChunkGenerator var2,
      BiomeSource var3,
      RandomState var4,
      StructureTemplateManager var5,
      long var6,
      ChunkPos var8,
      int var9,
      LevelHeightAccessor var10,
      Predicate<Holder<Biome>> var11,
      Operation<StructureStart> var12
   ) {
      SeamLayout var13 = SeamLayout.of(var2);
      if (var13 == null) {
         return (StructureStart)var12.call(new Object[]{var1, var2, var3, var4, var5, var6, var8, var9, var10, var11});
      }

      Holder var14 = var1.registryOrThrow(Registries.STRUCTURE).wrapAsHolder((Structure)(Object)this);
      if (var13.nether && var14.is(BuiltinStructures.BASTION_REMNANT)) {
         var11 = var0 -> true;
      }

      StructureStart var15 = (StructureStart)var12.call(new Object[]{var1, var2, var3, var4, var5, var6, var8, var9, var10, var11});
      if (!var15.isValid()) {
         return var15;
      }

      boolean var16 = !var13.nether && ((Structure)var14.value()).type() == StructureType.JIGSAW && !var14.is(BuiltinStructures.ANCIENT_CITY);
      if (var16) {
         int var17 = var13.offsetX(var13.faceIndexAt(var8.getMiddleBlockX()));
         int var18 = var8.getMinBlockX() - var17;
         int var19 = var8.getMinBlockZ();
         int var20 = var18 >= var13.radius ? -1 : (var18 < -var13.radius ? 1 : 0);
         int var21 = var19 >= var13.radius ? -1 : (var19 < -var13.radius ? 1 : 0);
         if (var20 != 0 || var21 != 0) {
            StructureStart var37 = cubism$shiftOntoFace(var13, var17, (Structure)var14.value(), var15, var2, var10, var4);
            if (var37 != null) {
               return cubism$audit(var14, var37);
            }

            for (int var23 = 1; var23 <= 4; var23++) {
               ChunkPos var24 = new ChunkPos(var8.x + var20 * var23, var8.z + var21 * var23);
               int var25 = var24.getMinBlockX() - var17;
               int var26 = var24.getMinBlockZ();
               if (var25 < var13.radius && var25 >= -var13.radius && var26 < var13.radius && var26 >= -var13.radius) {
                  StructureStart var27 = (StructureStart)var12.call(new Object[]{var1, var2, var3, var4, var5, var6, var24, var9, var10, var11});
                  if (var27.isValid()) {
                     return cubism$audit(
                        var14, new StructureStart((Structure)var14.value(), var8, var9, new PiecesContainer(WholeRooms.offEdge(var13, var27).getPieces()))
                     );
                  }
               }
            }

            return cubism$audit(var14, StructureStart.INVALID_START);
         }
      }

      StructureStart var28 = StructureMargins.settle(var13, var14, var15);
      if (var28 != null && var16) {
         var28 = WholeRooms.offEdge(var13, var28);
      }

      if (var28 != null) {
         return cubism$audit(var14, var28);
      }

      if (var13.nether && var14.is(BuiltinStructures.FORTRESS)) {
         for (int var29 = 1; var29 <= 16; var29++) {
            ChunkPos var31 = new ChunkPos(var8.x + var29, var8.z);
            StructureStart var33 = (StructureStart)var12.call(new Object[]{var1, var2, var3, var4, var5, var6, var31, var9, var10, var11});
            if (var33.isValid()) {
               var33.getPieces().forEach(var2x -> var2x.move(-16 * (var31.x - var8.x), 0, 0));
               StructureStart var35 = new StructureStart((Structure)var14.value(), var8, var9, new PiecesContainer(var33.getPieces()));
               if (StructureMargins.settle(var13, var14, var35) != null) {
                  return cubism$audit(var14, var35);
               }
            }
         }
      }

      if (StructureMargins.of(var14) == -1) {
         return cubism$audit(var14, StructureStart.INVALID_START);
      }

      BoundingBox var30 = var15.getBoundingBox();

      for (int var32 = 1; var32 <= 4; var32++) {
         ChunkPos var34 = StructureMargins.inward(var13, var30, var8, var32);
         if (var34.equals(var8)) {
            break;
         }

         StructureStart var36 = (StructureStart)var12.call(new Object[]{var1, var2, var3, var4, var5, var6, var34, var9, var10, var11});
         StructureStart var22 = var36.isValid() ? StructureMargins.settle(var13, var14, var36) : null;
         if (var22 != null) {
            return cubism$audit(var14, new StructureStart((Structure)var14.value(), var8, var9, new PiecesContainer(var22.getPieces())));
         }
      }

      return cubism$audit(var14, StructureStart.INVALID_START);
   }

   private static StructureStart cubism$audit(Holder<Structure> var0, StructureStart var1) {
      if (StructureAudit.ENABLED) {
         StructureAudit.start(var0.unwrapKey().map(var0x -> var0x.location().toString()).orElse("?"), !var1.isValid());
      }

      return var1;
   }
}
