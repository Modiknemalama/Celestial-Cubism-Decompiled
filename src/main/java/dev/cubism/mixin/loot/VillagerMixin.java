package dev.cubism.mixin.loot;

import dev.cubism.loot.ExtraItemSources;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.npc.Villager;
import net.minecraft.world.entity.npc.VillagerData;
import net.minecraft.world.entity.npc.VillagerProfession;
import net.minecraft.world.level.Level;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(Villager.class)
public abstract class VillagerMixin {
   @Inject(method = "updateTrades", at = @At("TAIL"))
   private void cubism$addExtraItemTrades(CallbackInfo var1) {
      Villager var2 = (Villager)(Object)this;
      Level var4;
      if ((var4 = var2.level()) instanceof ServerLevel) {
         ServerLevel var3 = (ServerLevel)var4;
         VillagerData var5 = var2.getVillagerData();
         if (ExtraItemSources.enabled(var3)) {
            ResourceLocation var6 = BuiltInRegistries.VILLAGER_PROFESSION.getKey(var5.getProfession());
            if (var6 != null) {
               ExtraItemSources.addTradeSet(var3, var2.getOffers(), var2.getRandom(), var6.getPath() + "/level_" + var5.getLevel());
            }
         }

         if (var5.getLevel() == 2 && var5.getProfession() == VillagerProfession.ARMORER) {
            ExtraItemSources.addTradeSet(var3, var2.getOffers(), var2.getRandom(), "armorer/heavy_upgrade_smithing_template");
         }
      }
   }
}
