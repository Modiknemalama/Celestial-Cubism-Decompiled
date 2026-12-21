package dev.cubism.mixin.structure;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;
import dev.cubism.cube.SeamLayout;
import dev.cubism.worldgen.structure.WholeRooms;
import java.util.List;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.level.levelgen.structure.PoolElementStructurePiece;
import net.minecraft.world.level.levelgen.structure.StructurePiece;
import net.minecraft.world.level.levelgen.structure.pools.StructurePoolElement;
import net.minecraft.world.phys.shapes.BooleanOp;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(targets = "net.minecraft.world.level.levelgen.structure.pools.JigsawPlacement$Placer")
public abstract class JigsawPlacerMixin {
   @Shadow
   @Final
   private ChunkGenerator chunkGenerator;
   @Shadow
   @Final
   private List<? super PoolElementStructurePiece> pieces;

   @WrapOperation(
      method = "tryPlacingChildren",
      at = @At(
         value = "INVOKE",
         target = "Lnet/minecraft/world/phys/shapes/Shapes;joinIsNotEmpty(Lnet/minecraft/world/phys/shapes/VoxelShape;Lnet/minecraft/world/phys/shapes/VoxelShape;Lnet/minecraft/world/phys/shapes/BooleanOp;)Z"
      )
   )
   private boolean cubism$refuseSplitPiece(
      VoxelShape var1,
      VoxelShape var2,
      BooleanOp var3,
      Operation<Boolean> var4,
      @Local(ordinal = 2) BoundingBox var5,
      @Local(ordinal = 3) BoundingBox var6,
      @Local(ordinal = 1) StructurePoolElement var7
   ) {
      SeamLayout var8 = SeamLayout.of(this.chunkGenerator);
      return var8 != null && WholeRooms.refusesChild(var8, var7, var6, var5, ((StructurePiece)this.pieces.getFirst()).getBoundingBox())
         ? true
         : (Boolean)var4.call(new Object[]{var1, var2, var3});
   }
}
