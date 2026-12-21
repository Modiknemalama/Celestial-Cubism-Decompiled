package dev.cubism.core;

import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.CreativeModeTabs;
import net.neoforged.neoforge.event.BuildCreativeModeTabContentsEvent;
import net.minecraft.world.item.CreativeModeTab.TabVisibility;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockBehaviour.Properties;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredBlock;
import net.neoforged.neoforge.registries.DeferredItem;
import net.neoforged.neoforge.registries.DeferredRegister;
import net.neoforged.neoforge.registries.DeferredRegister.Blocks;
import net.neoforged.neoforge.registries.DeferredRegister.Items;

public final class CoreBlocks {
   private static final Blocks BLOCKS = DeferredRegister.createBlocks("cubism");
   private static final Items ITEMS = DeferredRegister.createItems("cubism");
   public static final DeferredBlock<Block> BUDDING_BEDROCK = BLOCKS.register(
      "budding_bedrock", () -> new BuddingBedrockBlock(Properties.ofFullCopy(net.minecraft.world.level.block.Blocks.BEDROCK).randomTicks())
   );
   private static final DeferredItem<BlockItem> BUDDING_BEDROCK_ITEM = ITEMS.register(
      "budding_bedrock", () -> new BlockItem((Block)BUDDING_BEDROCK.get(), new net.minecraft.world.item.Item.Properties())
   );

   private CoreBlocks() {
   }

   public static void register(IEventBus var0) {
      BLOCKS.register(var0);
      ITEMS.register(var0);
      var0.addListener(
         (BuildCreativeModeTabContentsEvent var0x) -> {
            if (var0x.getTabKey().equals(CreativeModeTabs.NATURAL_BLOCKS)) {
               var0x.insertAfter(
                  net.minecraft.world.item.Items.BUDDING_AMETHYST.getDefaultInstance(),
                  ((BlockItem)BUDDING_BEDROCK_ITEM.get()).getDefaultInstance(),
                  TabVisibility.PARENT_AND_SEARCH_TABS
               );
            }
         }
      );
   }
}
