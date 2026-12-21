package dev.cubism.extended;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Supplier;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.util.ColorRGBA;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ItemLike;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.ColoredFallingBlock;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockBehaviour.Properties;
import net.minecraft.world.level.material.MapColor;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.event.BuildCreativeModeTabContentsEvent;
import net.neoforged.neoforge.registries.DeferredBlock;
import net.neoforged.neoforge.registries.DeferredRegister;
import net.neoforged.neoforge.registries.DeferredRegister.Blocks;
import net.neoforged.neoforge.registries.DeferredRegister.Items;

final class PlanetMaterials {
   private static final Blocks BLOCKS = DeferredRegister.createBlocks("cubism");
   private static final Items ITEMS = DeferredRegister.createItems("cubism");
   private static final DeferredRegister<CreativeModeTab> TABS = DeferredRegister.create(Registries.CREATIVE_MODE_TAB, "cubism");

   private PlanetMaterials() {
   }

   static void register(IEventBus var0) {
      ArrayList<Supplier<? extends Item>> var1 = new ArrayList<>();
      Supplier<? extends Item> var2 = block("moon_dust", () -> new Block(Properties.of().mapColor(MapColor.COLOR_LIGHT_GRAY).strength(0.5F).sound(SoundType.SAND)));
      var1.add(var2);
      var1.add(registerBlock("lunar_stone", MapColor.COLOR_LIGHT_GRAY, 1.5F));
      var1.add(registerBlock("lunar_basalt", MapColor.DEEPSLATE, 2.0F));
      var1.add(registerBlock("ilmenite_ore", MapColor.DEEPSLATE, 3.0F));
      var1.add(registerItem("raw_ilmenite"));
      var1.add(registerItem("titanium_ingot"));
      var1.add(registerBlock("lunar_bricks", MapColor.COLOR_LIGHT_GRAY, 1.5F));
      var1.add(registerBlock("titanium_block", MapColor.METAL, 4.0F));
      var1.add(registerBlock("martian_sand", MapColor.TERRACOTTA_ORANGE, 0.5F));
      var1.add(registerBlock("martian_sandstone", MapColor.TERRACOTTA_ORANGE, 0.8F));
      var1.add(registerBlock("martian_stone", MapColor.TERRACOTTA_RED, 1.5F));
      var1.add(registerBlock("martian_basalt", MapColor.TERRACOTTA_BLACK, 2.0F));
      var1.add(registerBlock("hematite_ore", MapColor.TERRACOTTA_RED, 3.0F));
      var1.add(registerItem("raw_hematite"));
      BLOCKS.register("gravity_stone", PlanetMaterials::gravityStone);
      var1.add(block("fractured_gravity_stone", PlanetMaterials::gravityStone));
      var1.add(block("gravity_core", PlanetMaterials::gravityStone));
      var1.add(block("stabilised_gravity_inducer", PlanetMaterials::gravityStone));
      List<Supplier<? extends Item>> var3 = List.copyOf(var1);
      TABS.register(
         "celestial",
         () -> CreativeModeTab.builder()
            .title(Component.translatable("itemGroup.cubism.celestial"))
            .icon(() -> new ItemStack((ItemLike)var2.get()))
            .displayItems((var1xx, var2x) -> var3.forEach(var1xxx -> var2x.accept((ItemLike)var1xxx.get())))
            .build()
      );
      BLOCKS.register(var0);
      ITEMS.register(var0);
      TABS.register(var0);
   }

   private static Supplier<? extends Item> registerBlock(String var0, MapColor var1, float var2) {
      return block(
         var0,
         () -> {
            Properties var3 = Properties.of().mapColor(var1);
            return (Block)(var0.equals("martian_sand")
               ? new ColoredFallingBlock(new ColorRGBA(-6071492), var3.strength(var2).sound(SoundType.SAND))
               : new Block(var3.strength(var2, 6.0F).requiresCorrectToolForDrops().sound(var0.equals("titanium_block") ? SoundType.METAL : SoundType.STONE)));
         }
      );
   }

   private static Supplier<? extends Item> block(String var0, Supplier<Block> var1) {
      DeferredBlock var2 = BLOCKS.register(var0, var1);
      return ITEMS.register(var0, () -> new BlockItem((Block)var2.get(), new net.minecraft.world.item.Item.Properties()));
   }

   private static Supplier<? extends Item> registerItem(String var0) {
      return ITEMS.register(var0, () -> new Item(new net.minecraft.world.item.Item.Properties()));
   }

   private static Block gravityStone() {
      return new Block(Properties.of().mapColor(MapColor.COLOR_CYAN).sound(SoundType.DEEPSLATE).strength(3.5F, 6.0F).requiresCorrectToolForDrops());
   }
}
