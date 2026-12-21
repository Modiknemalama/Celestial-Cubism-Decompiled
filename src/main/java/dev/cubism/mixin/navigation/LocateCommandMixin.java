package dev.cubism.mixin.navigation;

import com.mojang.datafixers.util.Pair;
import dev.cubism.cube.SeamLayout;
import dev.cubism.cube.SeamPaths;
import java.time.Duration;
import net.minecraft.ChatFormatting;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.network.chat.ClickEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.ComponentUtils;
import net.minecraft.network.chat.HoverEvent;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.network.chat.ClickEvent.Action;
import net.minecraft.server.commands.LocateCommand;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(LocateCommand.class)
public abstract class LocateCommandMixin {
   @Inject(
      method = "showLocateResult(Lnet/minecraft/commands/CommandSourceStack;Lnet/minecraft/core/BlockPos;Lcom/mojang/datafixers/util/Pair;Ljava/lang/String;ZLjava/lang/String;Ljava/time/Duration;)I",
      at = @At("HEAD"),
      cancellable = true
   )
   private static void cubism$showCubeCoordinates(
      CommandSourceStack var0,
      BlockPos var1,
      Pair<BlockPos, ? extends Holder<?>> var2,
      String var3,
      boolean var4,
      String var5,
      Duration var6,
      CallbackInfoReturnable<Integer> var7
   ) {
      SeamLayout var8 = SeamLayout.of(var0.getLevel());
      if (var8 != null) {
         BlockPos var9 = (BlockPos)var2.getFirst();
         Vec3 var10 = var0.getPosition();
         Vec3 var11 = new Vec3(var9.getX() + 0.5, var4 ? var9.getY() + 0.5 : var10.y, var9.getZ() + 0.5);
         Vec3 var12 = var8.storageToCube(var11);
         double var13 = SeamPaths.distance(var8, var10, var11);
         if (var12 != null && !(var13 < 0.0)) {
            int var15 = Mth.floor(var4 ? Math.hypot(var13, var11.y - var10.y) : var13);
            int var16 = Mth.floor(var12.x);
            int var17 = Mth.floor(var12.y);
            int var18 = Mth.floor(var12.z);
            Object[] var19 = new Object[]{var16, var17, var18};
            if (!var4) {
               var19[SeamLayout.FACES[var8.regionAt(Mth.floor(var11.x), Mth.floor(var11.z))].getAxis().ordinal()] = "~";
            }

            MutableComponent var20 = ComponentUtils.wrapInSquareBrackets(Component.translatable("chat.coordinates", var19))
               .withStyle(
                  var3x -> var3x.withColor(ChatFormatting.GREEN)
                     .withClickEvent(new ClickEvent(Action.SUGGEST_COMMAND, "/tp @s " + var16 + " " + var17 + " " + var18))
                     .withHoverEvent(new HoverEvent(net.minecraft.network.chat.HoverEvent.Action.SHOW_TEXT, Component.translatable("chat.coordinates.tooltip")))
               );
            var0.sendSuccess(() -> Component.translatable(var3, new Object[]{var5, var20, var15}), false);
            var7.setReturnValue(var15);
         }
      }
   }
}
