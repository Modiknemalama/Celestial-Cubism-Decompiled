package dev.cubism.gravity;

import dev.cubism.cube.SeamLayout;
import java.util.List;
import java.util.Map;
import net.minecraft.ChatFormatting;
import net.minecraft.Util;
import net.minecraft.core.Direction;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.tags.TagKey;
import net.minecraft.util.Mth;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectCategory;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.flag.FeatureFlag;
import net.minecraft.world.item.ArmorItem;
import net.minecraft.world.item.ArmorMaterial;
import net.minecraft.world.item.CreativeModeTabs;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.SmithingTemplateItem;
import net.minecraft.world.item.ArmorItem.Type;
import net.minecraft.world.item.ArmorMaterial.Layer;
import net.minecraft.world.item.CreativeModeTab.TabVisibility;
import net.minecraft.world.item.Item.Properties;
import net.minecraft.world.item.alchemy.Potion;
import net.minecraft.world.item.alchemy.Potions;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.BuildCreativeModeTabContentsEvent;
import net.neoforged.neoforge.event.brewing.RegisterBrewingRecipesEvent;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredItem;
import net.neoforged.neoforge.registries.DeferredRegister;
import net.neoforged.neoforge.registries.DeferredRegister.Items;

public final class GravityLock {
   private static final DeferredRegister<MobEffect> EFFECTS = DeferredRegister.create(Registries.MOB_EFFECT, "cubism");
   private static final DeferredRegister<Potion> POTIONS = DeferredRegister.create(Registries.POTION, "cubism");
   private static final DeferredRegister<ArmorMaterial> ARMOR = DeferredRegister.create(Registries.ARMOR_MATERIAL, "cubism");
   private static final Items ITEMS = DeferredRegister.createItems("cubism");
   public static final Holder<MobEffect> STEADFAST = EFFECTS.register("steadfast", () -> new MobEffect(MobEffectCategory.BENEFICIAL, 10116294) {});
   public static final Holder<Potion> STEADFAST_POTION = POTIONS.register(
      "steadfast", () -> new Potion("steadfast", new MobEffectInstance[]{new MobEffectInstance(STEADFAST, 3600)})
   );
   public static final Holder<Potion> LONG_STEADFAST_POTION = POTIONS.register(
      "long_steadfast", () -> new Potion("steadfast", new MobEffectInstance[]{new MobEffectInstance(STEADFAST, 9600)})
   );
   private static final DeferredHolder<ArmorMaterial, ArmorMaterial> HEAVY = ARMOR.register(
      "heavy_boots",
      () -> new ArmorMaterial(
         Map.of(Type.BOOTS, 3),
         10,
         SoundEvents.ARMOR_EQUIP_NETHERITE,
         () -> Ingredient.of(TagKey.create(Registries.ITEM, id("repairs_heavy_boots"))),
         List.of(new Layer(id("heavy_boots"))),
         2.0F,
         0.1F
      )
   );
   public static final DeferredItem<Item> HEAVY_BOOTS = ITEMS.register(
      "heavy_boots", () -> new ArmorItem(HEAVY, Type.BOOTS, new Properties().durability(Type.BOOTS.getDurability(33)))
   );
   public static final DeferredItem<Item> HEAVY_UPGRADE_TEMPLATE = ITEMS.register(
      "heavy_upgrade_smithing_template",
      () -> new SmithingTemplateItem(
         templateText("applies_to"),
         templateText("ingredients"),
         templateText("upgrade"),
         templateText("base_slot_description"),
         templateText("additions_slot_description"),
         List.of(ResourceLocation.withDefaultNamespace("item/empty_armor_slot_boots")),
         List.of(ResourceLocation.withDefaultNamespace("item/empty_slot_ingot")),
         new FeatureFlag[0]
      )
   );
   private static final int BOOTS_TICKS = 200;

   private GravityLock() {
   }

   public static void register(IEventBus var0) {
      EFFECTS.register(var0);
      POTIONS.register(var0);
      NeoForge.EVENT_BUS.addListener((RegisterBrewingRecipesEvent var0x) -> {
         var0x.getBuilder().addMix(Potions.AWKWARD, net.minecraft.world.item.Items.SHULKER_SHELL, STEADFAST_POTION);
         var0x.getBuilder().addMix(STEADFAST_POTION, net.minecraft.world.item.Items.REDSTONE, LONG_STEADFAST_POTION);
      });
      ARMOR.register(var0);
      ITEMS.register(var0);
      var0.addListener(
         (BuildCreativeModeTabContentsEvent var0x) -> {
            if (var0x.getTabKey().equals(CreativeModeTabs.COMBAT)) {
               var0x.insertAfter(
                  net.minecraft.world.item.Items.TURTLE_HELMET.getDefaultInstance(),
                  ((Item)HEAVY_BOOTS.get()).getDefaultInstance(),
                  TabVisibility.PARENT_AND_SEARCH_TABS
               );
            } else if (var0x.getTabKey().equals(CreativeModeTabs.INGREDIENTS)) {
               var0x.insertAfter(
                  net.minecraft.world.item.Items.NETHERITE_UPGRADE_SMITHING_TEMPLATE.getDefaultInstance(),
                  ((Item)HEAVY_UPGRADE_TEMPLATE.get()).getDefaultInstance(),
                  TabVisibility.PARENT_AND_SEARCH_TABS
               );
            }
         }
      );
   }

   private static Component templateText(String var0) {
      MutableComponent var1 = Component.translatable(Util.makeDescriptionId("item", id("smithing_template.heavy_upgrade." + var0)));
      return var0.endsWith("slot_description") ? var1 : var1.withStyle(ChatFormatting.BLUE);
   }

   private static ResourceLocation id(String var0) {
      return ResourceLocation.fromNamespaceAndPath("cubism", var0);
   }

   public static boolean locked(Entity var0) {
      return var0 instanceof LivingEntity var1 && var1.hasEffect(STEADFAST) && !var1.isFallFlying()
         || var0 instanceof Player var2 && GravityContact.touching(SeamLayout.of(var2), var2) != null;
   }

   public static int forcedFace(Entity var0) {
      if (var0 instanceof Player var1) {
         GravityContact var2 = GravityContact.touching(SeamLayout.of(var1), var1);
         if (var2 != null) {
            return var2.face();
         }
      }

      if (var0 instanceof LivingEntity var4 && !var4.isFallFlying() && var4.hasEffect(STEADFAST)) {
         int var3 = var4.getEffect(STEADFAST).getAmplifier();
         return var3 >= 1 && var3 <= 6 ? SeamLayout.indexOf(Direction.from3DDataValue(var3 - 1)) : -1;
      } else {
         return -1;
      }
   }

   public static int lockFace(SeamLayout var0, Entity var1) {
      if (!locked(var1)) {
         return -1;
      }

      int var2 = forcedFace(var1);
      if (var2 >= 0) {
         return var2;
      }

      int var3 = var0.regionAt(Mth.floor(var1.getX()), Mth.floor(var1.getZ()));
      if (var3 != SeamLayout.SPACE) {
         return var3;
      }

      int var4 = ((GravityEntityAccess)var1).cubism$spaceFace();
      if (var4 < 0) {
         Vec3 var5 = var0.cubeOffset(var3, var1.getX(), var1.getY(), var1.getZ());
         var4 = var0.ownerFace(Mth.floor(var5.x), Mth.floor(var5.y) + var0.centerY, Mth.floor(var5.z));
         ((GravityEntityAccess)var1).cubism$setSpaceFace(var4);
      }

      return var4;
   }

   public static boolean fallsOn(Entity var0) {
      SeamLayout var1 = locked(var0) ? SeamLayout.of(var0) : null;
      if (var1 == null) {
         return false;
      }

      int var2 = var1.faceIndexAt(Mth.floor(var0.getX()));
      double var3 = Math.abs(var0.getX() - var1.offsetX(var2) - 0.5);
      double var5 = Math.abs(var0.getY() - var1.centerY - 0.5);
      double var7 = Math.abs(var0.getZ() - 0.5);
      return Math.max(var3, Math.max(var5, var7)) > var1.innerBedrockRadius;
   }

   public static void tickBoots(Player var0) {
      if (var0.getItemBySlot(EquipmentSlot.FEET).is((Item)HEAVY_BOOTS.get())) {
         var0.addEffect(new MobEffectInstance(STEADFAST, 200, 0, false, false, true));
      } else {
         MobEffectInstance var1 = var0.getEffect(STEADFAST);
         if (var1 != null && var1.getAmplifier() == 0 && !var1.isVisible() && !var1.isInfiniteDuration() && var1.getDuration() <= 200) {
            var0.removeEffect(STEADFAST);
         }
      }
   }
}
