package dev.cubism.client.render;

import dev.cubism.cube.MarsTerrain;
import dev.cubism.cube.SeamLayout;
import dev.cubism.worldgen.LunarSurface;
import dev.cubism.worldgen.MoonDust;
import net.minecraft.client.Minecraft;
import net.minecraft.client.color.block.BlockColor;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.BlockAndTintGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;

public final class MoonDustTint implements BlockColor {
   private final boolean martian;

   public MoonDustTint(boolean var1) {
      this.martian = var1;
   }

   public int itemColor() {
      return this.martian ? -5610683 : -1;
   }

   public int getColor(BlockState var1, BlockAndTintGetter var2, BlockPos var3, int var4) {
      if (var3 == null) {
         return this.itemColor();
      }

      Minecraft var5 = Minecraft.getInstance();
      Object var6 = var2 instanceof Level var7 ? var7 : (var5 == null ? null : var5.level);
      SeamLayout var8 = var6 == null ? SeamLayout.clientOverworld() : SeamLayout.of((Level)var6);
      if (var8 != null) {
         SeamLayout var9 = var8.gridAt(var3.getX(), var3.getZ());
         if (var9.inRegion(var3.getX(), var3.getZ())) {
            if (this.martian && MarsTerrain.isMars(var9)) {
               int var10 = var9.faceIndexAt(var3.getX());
               return 0xFF000000 | MarsTerrain.color(var10, var3.getX() - var9.offsetX(var10), var3.getZ(), var9.radius);
            }

            if (!this.martian && MoonDust.MOON.equals(var9.gridId())) {
               return LunarSurface.dustTint(LunarSurface.light(var9, var3.getX(), var3.getZ()));
            }
         }
      }

      return this.itemColor();
   }
}
