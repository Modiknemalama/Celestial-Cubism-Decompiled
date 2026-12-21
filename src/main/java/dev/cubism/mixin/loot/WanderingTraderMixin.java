package dev.cubism.mixin.loot;

import dev.cubism.loot.ExtraItemSources;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.npc.WanderingTrader;
import net.minecraft.world.level.Level;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(WanderingTrader.class)
public abstract class WanderingTraderMixin {
   @Inject(method = "updateTrades", at = @At("TAIL"))
   private void cubism$addExtraItemTrades(CallbackInfo var1) {
      WanderingTrader var2 = (WanderingTrader)(Object)this;
      Level var4;
      if ((var4 = var2.level()) instanceof ServerLevel) {
         ServerLevel var3 = (ServerLevel)var4;
         if (ExtraItemSources.enabled(var3)) {
            String[] var8;
            int var7 = (var8 = new String[]{"common", "uncommon", "echo_shard"}).length;

            for (int var6 = 0; var6 < var7; var6++) {
               String var5 = var8[var6];
               ExtraItemSources.addTradeSet(var3, var2.getOffers(), var2.getRandom(), "wandering_trader/" + var5);
            }
         }
      }
   }
}
