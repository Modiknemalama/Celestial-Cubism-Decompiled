package dev.cubism.client.mixin.player;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;
import dev.cubism.cube.SeamLayout;
import dev.cubism.network.CubeNetworking;
import dev.cubism.seam.ItemAim;
import dev.cubism.seam.SeamInteraction;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.multiplayer.ClientPacketListener;
import net.minecraft.client.multiplayer.MultiPlayerGameMode;
import net.minecraft.client.multiplayer.prediction.PredictiveAction;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.network.PacketDistributor;
import net.neoforged.neoforge.network.registration.NetworkRegistry;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(MultiPlayerGameMode.class)
public abstract class MultiPlayerGameModeMixin {
   @Shadow
   @Final
   private ClientPacketListener connection;

   @ModifyExpressionValue(
      method = "interactAt",
      at = @At(value = "INVOKE", target = "Lnet/minecraft/world/phys/EntityHitResult;getLocation()Lnet/minecraft/world/phys/Vec3;")
   )
   private Vec3 cubism$hitInEntityRegion(Vec3 var1, @Local(argsOnly = true) Entity var2) {
      SeamLayout var3 = SeamLayout.of(var2);
      return var3 == null ? var1 : SeamInteraction.intoRegionOf(var3, var1, var2.getX(), var2.getZ());
   }

   @WrapMethod(method = "useItemOn")
   private InteractionResult cubism$predictUseOnAcrossSeams(LocalPlayer var1, InteractionHand var2, BlockHitResult var3, Operation<InteractionResult> var4) {
      return SeamInteraction.predict(() -> (InteractionResult)var4.call(new Object[]{var1, var2, var3}));
   }

   @WrapMethod(method = "useItem")
   private InteractionResult cubism$predictUseAcrossSeams(Player var1, InteractionHand var2, Operation<InteractionResult> var3) {
      return SeamInteraction.predict(() -> (InteractionResult)var3.call(new Object[]{var1, var2}));
   }

   @WrapOperation(
      method = "useItem",
      at = @At(
         value = "INVOKE",
         target = "Lnet/minecraft/client/multiplayer/MultiPlayerGameMode;startPrediction(Lnet/minecraft/client/multiplayer/ClientLevel;Lnet/minecraft/client/multiplayer/prediction/PredictiveAction;)V"
      )
   )
   private void cubism$sendItemEye(MultiPlayerGameMode var1, ClientLevel var2, PredictiveAction var3, Operation<Void> var4, @Local(argsOnly = true) Player var5) {
      if (SeamLayout.of(var2) != null && NetworkRegistry.hasChannel(this.connection, CubeNetworking.ItemEyePayload.TYPE.id())) {
         var4.call(
            new Object[]{
               var1,
               var2,
               (PredictiveAction)var2x -> {
                  PacketDistributor.sendToServer(
                     new CubeNetworking.ItemEyePayload(var2x, ItemAim.eye(var5, var5.getEyePosition()).subtract(var5.position())), new CustomPacketPayload[0]
                  );
                  return var3.predict(var2x);
               }
            }
         );
      } else {
         var4.call(new Object[]{var1, var2, var3});
      }
   }
}
