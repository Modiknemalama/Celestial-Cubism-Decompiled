package dev.cubism.seam;

import dev.cubism.cube.SeamLayout;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.SectionPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.TagKey;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import org.jspecify.annotations.Nullable;

public final class SeamContact {
   public static final TagKey<Block> ANY_FACE = TagKey.create(Registries.BLOCK, ResourceLocation.fromNamespaceAndPath("cubism", "acts_on_any_face"));

   private SeamContact() {
   }

   public static BlockState touched(Level var0, BlockPos var1, BlockState var2) {
      BlockState var3 = across(var0, var1);
      return var3 == null ? var2 : var3;
   }

   public static BlockState acting(Level var0, BlockPos var1, BlockState var2) {
      BlockState var3 = across(var0, var1);
      return var3 == null ? var2 : (var3.is(ANY_FACE) ? var3 : Blocks.STONE.defaultBlockState());
   }

   public static BlockState wire(BlockGetter var0, BlockPos var1, BlockState var2) {
      BlockState var3 = var0 instanceof Level var4 ? across(var4, var1) : null;
      return var3 != null && var3.is(Blocks.REDSTONE_WIRE) ? var3 : var2;
   }

   public static BlockPos real(Level var0, BlockPos var1) {
      BlockPos var2 = loadedOwner(var0, var1);
      return var2 == null ? var1 : var2;
   }

   private static @Nullable BlockState across(Level var0, BlockPos var1) {
      BlockPos var2 = loadedOwner(var0, var1);
      return var2 == null
         ? null
         : var0.getChunkSource().getChunkNow(SectionPos.blockToSectionCoord(var2.getX()), SectionPos.blockToSectionCoord(var2.getZ())).getBlockState(var2);
   }

   public static Direction turned(Level var0, BlockPos var1, BlockPos var2, Direction var3) {
      return SeamInteraction.rotate(SeamLayout.at(var0, var1).motionBetween(var1.getX(), var2.getX()), var3);
   }

   public static @Nullable BlockPos loadedOwner(Level var0, BlockPos var1) {
      SeamLayout var2 = SeamLayout.at(var0, var1);
      BlockPos var3 = var2 == null ? null : SeamInteraction.loadedOwner(var0, var2, var1);
      return var3 == var1 ? null : var3;
   }
}
