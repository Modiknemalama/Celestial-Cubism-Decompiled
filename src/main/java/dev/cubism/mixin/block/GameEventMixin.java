package dev.cubism.mixin.block;

import dev.cubism.cube.SeamLayout;
import dev.cubism.seam.SeamInteraction;
import net.minecraft.core.Holder;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.Mth;
import net.minecraft.world.level.gameevent.GameEvent;
import net.minecraft.world.level.gameevent.GameEventDispatcher;
import net.minecraft.world.level.gameevent.GameEvent.Context;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(ServerLevel.class)
public abstract class GameEventMixin {
   @Shadow
   @Final
   private GameEventDispatcher gameEventDispatcher;

   @Inject(
      method = "gameEvent(Lnet/minecraft/core/Holder;Lnet/minecraft/world/phys/Vec3;Lnet/minecraft/world/level/gameevent/GameEvent$Context;)V",
      at = @At("TAIL")
   )
   private void cubism$acrossSeams(Holder<GameEvent> var1, Vec3 var2, Context var3, CallbackInfo var4) {
      SeamLayout var5 = SeamLayout.at((ServerLevel)(Object)this, Mth.floor(var2.x), Mth.floor(var2.z));
      int var6 = var5 == null ? -1 : var5.regionAt(Mth.floor(var2.x), Mth.floor(var2.z));
      if (var6 >= 0 && var6 != SeamLayout.SPACE) {
         int var7 = ((GameEvent)var1.value()).notificationRadius() + 1;
         if (!(var5.pastWedge(var6, var2.x, var2.y, var2.z) < -var7)) {
            for (int var8 = 0; var8 < SeamLayout.FACES.length; var8++) {
               if (var5.sharesSeam(var6, var8)) {
                  Vec3 var9 = SeamInteraction.move(var5.motion(var6, var8), var2);
                  if (var5.pastWedge(var8, var9.x, var9.y, var9.z) <= var7) {
                     this.gameEventDispatcher.post(var1, var9, var3);
                  }
               }
            }
         }
      }
   }
}
