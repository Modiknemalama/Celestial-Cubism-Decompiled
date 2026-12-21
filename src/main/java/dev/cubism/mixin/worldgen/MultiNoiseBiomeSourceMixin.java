package dev.cubism.mixin.worldgen;

import dev.cubism.worldgen.CubeClimate;
import net.minecraft.core.Holder;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.biome.MultiNoiseBiomeSource;
import net.minecraft.world.level.biome.Climate.ParameterList;
import net.minecraft.world.level.biome.Climate.Sampler;
import org.jspecify.annotations.Nullable;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(MultiNoiseBiomeSource.class)
public abstract class MultiNoiseBiomeSourceMixin implements CubeClimate.Source {
   @Unique
   private volatile @Nullable CubeClimate cubism$climate;

   @Shadow
   protected abstract ParameterList<Holder<Biome>> parameters();

   @Override
   public @Nullable CubeClimate cubism$climate() {
      return this.cubism$climate;
   }

   @Override
   public void cubism$setClimate(@Nullable CubeClimate var1) {
      this.cubism$climate = var1;
   }

   @Override
   public ParameterList<Holder<Biome>> cubism$parameters() {
      return this.parameters();
   }

   @Inject(method = "getNoiseBiome(IIILnet/minecraft/world/level/biome/Climate$Sampler;)Lnet/minecraft/core/Holder;", at = @At("HEAD"), cancellable = true)
   private void cubism$faceBiome(int var1, int var2, int var3, Sampler var4, CallbackInfoReturnable<Holder<Biome>> var5) {
      CubeClimate var6 = this.cubism$climate;
      if (var6 != null) {
         var5.setReturnValue(var6.atStorage(var1, var2, var3, var4.sample(var1, var2, var3)));
      }
   }
}
