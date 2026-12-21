package dev.cubism.mixin.navigation;

import dev.cubism.cube.SeamLayout;
import java.util.Locale;
import java.util.Map;
import java.util.function.Supplier;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.ComponentContents;
import net.minecraft.network.chat.contents.TranslatableContents;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

@Mixin(CommandSourceStack.class)
public abstract class CommandSourceStackMixin {
   private static final Map<String, Integer> POSITION_AT = Map.of(
      "commands.teleport.success.location.single",
      1,
      "commands.teleport.success.location.multiple",
      1,
      "commands.spawnpoint.success.single",
      0,
      "commands.spawnpoint.success.multiple",
      0,
      "commands.setworldspawn.success",
      0,
      "commands.setblock.success",
      0
   );

   @Shadow
   public abstract ServerLevel getLevel();

   @ModifyVariable(method = "sendSuccess", at = @At("HEAD"), argsOnly = true)
   private Supplier<Component> cubism$cubeCoordinates(Supplier<Component> var1) {
      SeamLayout var2 = SeamLayout.of(this.getLevel());
      return var2 == null
         ? var1
         : () -> {
            Component var2x = (Component)var1.get();
            ComponentContents var4;
            if ((var4 = var2x.getContents()) instanceof TranslatableContents) {
               TranslatableContents var3 = (TranslatableContents)var4;
               if (POSITION_AT.containsKey(var3.getKey())) {
                  int var5 = POSITION_AT.get(var3.getKey());
                  Object[] var6 = (Object[])var3.getArgs().clone();
                  boolean var8 = var6[var5] instanceof Integer;
                  Vec3 var7;
                  if (var8) {
                     int[] var9 = new int[3];
                     int var10 = (Integer)var6[var5];
                     int var11 = (Integer)var6[var5 + 2];
                     if (!var2.inRegion(var10, var11)) {
                        return var2x;
                     }

                     var2.toCube(var2.faceIndexAt(var10), var10, (Integer)var6[var5 + 1], var11, var9);
                     var7 = new Vec3(var9[0], var9[1] - var2.centerY, var9[2]);
                  } else {
                     Vec3 var12 = new Vec3(
                        Double.parseDouble((String)var6[var5]), Double.parseDouble((String)var6[var5 + 1]), Double.parseDouble((String)var6[var5 + 2])
                     );
                     var7 = var2.storageToCube(var12);
                     if (var7 == null) {
                        return var2x;
                     }
                  }

                  for (int var13 = 0; var13 < 3; var13++) {
                     double var14 = var13 == 0 ? var7.x : (var13 == 1 ? var7.y : var7.z);
                     var6[var5 + var13] = var8 ? (int)var14 : String.format(Locale.ROOT, "%f", var14);
                  }

                  return Component.translatable(var3.getKey(), var6).withStyle(var2x.getStyle());
               }
            }

            return var2x;
         };
   }
}
