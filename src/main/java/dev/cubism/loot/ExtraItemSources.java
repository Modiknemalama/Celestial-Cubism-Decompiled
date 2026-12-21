package dev.cubism.loot;

import com.google.gson.JsonParseException;
import com.google.gson.JsonParser;
import com.mojang.logging.LogUtils;
import com.mojang.serialization.Codec;
import com.mojang.serialization.JsonOps;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import dev.cubism.worldgen.CubeSettings;
import java.io.BufferedReader;
import java.io.IOException;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.RegistryOps;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.packs.resources.Resource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.trading.ItemCost;
import net.minecraft.world.item.trading.MerchantOffer;
import net.minecraft.world.item.trading.MerchantOffers;
import net.minecraft.world.level.storage.loot.LootContext;
import net.minecraft.world.level.storage.loot.predicates.LootItemCondition;
import net.minecraft.world.level.storage.loot.predicates.LootItemConditionType;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.RegisterEvent;
import org.slf4j.Logger;

public final class ExtraItemSources {
   private static final Logger LOGGER = LogUtils.getLogger();
   private static final ResourceLocation CONDITION_ID = ResourceLocation.fromNamespaceAndPath("cubism", "extra_item_sources");
   private static final LootItemConditionType CONDITION = new LootItemConditionType(MapCodec.unit(new ExtraItemSources.Condition()));

   public static boolean enabled(ServerLevel var0) {
      return CubeSettings.of(var0.getServer().overworld().getChunkSource().getGenerator()).extraItemSources();
   }

   public static void addTradeSet(ServerLevel var0, MerchantOffers var1, RandomSource var2, String var3) {
      ResourceLocation var4 = ResourceLocation.fromNamespaceAndPath("cubism", var3);
      Optional<ExtraItemSources.TradeSet> var5 = read(var0, var4.withPrefix("trade_set/").withSuffix(".json"), ExtraItemSources.TradeSet.CODEC);
      if (!var5.isEmpty()) {
         ArrayList<MerchantOffer> var6 = new ArrayList<>();

         for (ResourceLocation var7 : ((ExtraItemSources.TradeSet)var5.get()).trades()) {
            read(var0, var7.withPrefix("villager_trade/").withSuffix(".json"), ExtraItemSources.Trade.CODEC)
               .map(ExtraItemSources.Trade::createOffer)
               .ifPresent(var6::add);
         }

         for (int var9 = 0; var9 < ((ExtraItemSources.TradeSet)var5.get()).amount() && !var6.isEmpty(); var9++) {
            var1.add(var6.remove(var2.nextInt(var6.size())));
         }
      }
   }

   // $VF: Could not inline inconsistent finally blocks
   // Please report this to the Vineflower issue tracker, at https://github.com/Vineflower/vineflower/issues with a copy of the class file (if you have the rights to distribute it!)
   private static <T> Optional<T> read(ServerLevel var0, ResourceLocation var1, Codec<T> var2) {
      Optional var3 = var0.getServer().getResourceManager().getResource(var1);
      if (var3.isEmpty()) {
         return Optional.empty();
      }

      try {
         Throwable var4 = null;
         Object var5 = null;

         try {
            BufferedReader var6 = ((Resource)var3.get()).openAsReader();

            Optional var10000;
            try {
               RegistryOps var7 = var0.registryAccess().createSerializationContext(JsonOps.INSTANCE);
               var10000 = var2.parse(var7, JsonParser.parseReader(var6))
                  .resultOrPartial(var1x -> LOGGER.debug("Ignoring unavailable or invalid Cubism trade in {}: {}", var1, var1x));
            } finally {
               if (var6 != null) {
                  var6.close();
               }
            }

            return var10000;
         } catch (Throwable var15) {
            if (var4 == null) {
               var4 = var15;
            } else if (var4 != var15) {
               var4.addSuppressed(var15);
            }

            throw var4;
         }
      } catch (IOException | JsonParseException var16) {
         LOGGER.warn("Could not read Cubism trade resource {}", var1, var16);
         return Optional.empty();
      }
   }

   public static void register(IEventBus var0) {
      var0.addListener((RegisterEvent event) -> event.register(Registries.LOOT_CONDITION_TYPE, CONDITION_ID, () -> CONDITION));
   }

   private ExtraItemSources() {
   }

   private record Condition() implements LootItemCondition {
      public LootItemConditionType getType() {
         return ExtraItemSources.CONDITION;
      }

      public boolean test(LootContext var1) {
         return ExtraItemSources.enabled(var1.getLevel());
      }
   }

   private record Trade(ItemCost wants, ItemStack gives, int maxUses, int xp, float reputationDiscount) {
      private static final Codec<ExtraItemSources.Trade> CODEC = RecordCodecBuilder.create(
         var0 -> var0.group(
               ItemCost.CODEC.fieldOf("wants").forGetter(ExtraItemSources.Trade::wants),
               ItemStack.CODEC.fieldOf("gives").forGetter(ExtraItemSources.Trade::gives),
               Codec.intRange(1, Integer.MAX_VALUE).fieldOf("max_uses").forGetter(ExtraItemSources.Trade::maxUses),
               Codec.intRange(0, Integer.MAX_VALUE).fieldOf("xp").forGetter(ExtraItemSources.Trade::xp),
               Codec.FLOAT.fieldOf("reputation_discount").forGetter(ExtraItemSources.Trade::reputationDiscount)
            )
            .apply(var0, ExtraItemSources.Trade::new)
      );

      private MerchantOffer createOffer() {
         return new MerchantOffer(this.wants, this.gives, this.maxUses, this.xp, this.reputationDiscount);
      }
   }

   private record TradeSet(int amount, List<ResourceLocation> trades) {
      private static final Codec<ExtraItemSources.TradeSet> CODEC = RecordCodecBuilder.create(
         var0 -> var0.group(
               Codec.intRange(0, Integer.MAX_VALUE).fieldOf("amount").forGetter(ExtraItemSources.TradeSet::amount),
               ResourceLocation.CODEC.listOf().fieldOf("trades").forGetter(ExtraItemSources.TradeSet::trades)
            )
            .apply(var0, ExtraItemSources.TradeSet::new)
      );
   }
}
