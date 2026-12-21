package dev.cubism.core;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.BlockBehaviour.Properties;

public class BuddingBedrockBlock extends Block {
   public static final int GROWTH_CHANCE = 40;

   public BuddingBedrockBlock(Properties var1) {
      super(var1);
   }

   protected void randomTick(BlockState var1, ServerLevel var2, BlockPos var3, RandomSource var4) {
      if (var4.nextInt(40) == 0) {
         BlockPos var5 = var3.relative(Direction.values()[var4.nextInt(6)]);
         if (var2.getBlockState(var5).isAir()) {
            var2.setBlockAndUpdate(var5, Blocks.HEAVY_CORE.defaultBlockState());
         }
      }
   }
}
