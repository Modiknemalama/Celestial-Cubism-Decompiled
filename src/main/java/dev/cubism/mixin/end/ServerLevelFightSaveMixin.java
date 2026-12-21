package dev.cubism.mixin.end;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import dev.cubism.end.EndPlanet;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.dimension.end.EndDragonFight.Data;
import net.minecraft.world.level.storage.WorldData;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(ServerLevel.class)
public abstract class ServerLevelFightSaveMixin {
   @WrapOperation(
      method = "saveLevelData",
      at = @At(
         value = "INVOKE",
         target = "Lnet/minecraft/world/level/storage/WorldData;setEndDragonFightData(Lnet/minecraft/world/level/dimension/end/EndDragonFight$Data;)V"
      )
   )
   private void cubism$savePlanetFight(WorldData var1, Data var2, Operation<Void> var3) {
      ServerLevel var4 = (ServerLevel)(Object)this;
      if (EndPlanet.fightOrigin(var4) != null) {
         EndPlanet.saveFight(var4, var2);
      } else {
         var3.call(new Object[]{var1, var2});
      }
   }
}
