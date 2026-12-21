package dev.cubism.mixin.navigation;

import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import dev.cubism.cube.SeamLayout;
import dev.cubism.cube.SeamPaths;
import net.minecraft.core.Holder;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.saveddata.maps.MapDecorationType;
import net.minecraft.world.level.saveddata.maps.MapItemSavedData;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;

@Mixin(MapItemSavedData.class)
public abstract class MapItemSavedDataMixin {
   @Shadow
   @Final
   public int centerX;
   @Shadow
   @Final
   public int centerZ;
   @Shadow
   @Final
   public ResourceKey<Level> dimension;

   @WrapMethod(method = "addDecoration")
   private void cubism$placeOnFacePlane(
      Holder<MapDecorationType> var1,
      @Nullable LevelAccessor var2,
      String var3,
      double var4,
      double var6,
      double var8,
      @Nullable Component var10,
      Operation<Void> var11
   ) {
      SeamLayout var12 = SeamLayout.ofServerLevel(this.dimension);
      if (var12 == null) {
         var11.call(new Object[]{var1, var2, var3, var4, var6, var8, var10});
      } else {
         Vec3 var13 = new Vec3(this.centerX, 0.0, this.centerZ);
         Vec3 var14 = new Vec3(var4, 0.0, var6);
         Player var15 = null;
         if (var2 != null) {
            for (Player var16 : var2.players()) {
               if (var16.getX() == var4 && var16.getZ() == var6) {
                  var15 = var16;
                  break;
               }
            }
         }

         Vec3 var18 = var15 == null ? SeamPaths.aim(var12, var13, var14) : SeamPaths.aimOnMap(var12, var13, var15.position());
         var11.call(new Object[]{var1, var2, var3, var18.x, var18.z, (double)SeamPaths.aimYaw(var12, var13, var14, (float)var8), var10});
      }
   }
}
