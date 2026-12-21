package dev.cubism.mixin.worldgen;

import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import dev.cubism.core.CoreCavern;
import dev.cubism.cube.SeamLayout;
import dev.cubism.worldgen.structure.FeatureTransaction;
import net.minecraft.core.BlockPos;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.levelgen.feature.ConfiguredFeature;
import net.minecraft.world.level.levelgen.feature.Feature;
import net.minecraft.world.level.levelgen.feature.SnowAndFreezeFeature;
import org.spongepowered.asm.mixin.Mixin;

@Mixin(ConfiguredFeature.class)
public abstract class FeaturePlacerMixin {
   @WrapMethod(method = "place")
   private boolean cubism$wholeOrNothing(WorldGenLevel var1, ChunkGenerator var2, RandomSource var3, BlockPos var4, Operation<Boolean> var5) {
      Feature var6 = ((ConfiguredFeature)(Object)this).feature();
      SeamLayout var7 = SeamLayout.at(var1.getLevel(), var4);
      if (var7 != null && var7.flat() != null && !(var6 instanceof SnowAndFreezeFeature) && !(var6 instanceof CoreCavern)) {
         return false;
      } else {
         return var7 != null && !(var6 instanceof SnowAndFreezeFeature)
            ? FeatureTransaction.place(var7, var4, () -> (Boolean)var5.call(new Object[]{var1, var2, var3, var4}), var1)
            : (Boolean)var5.call(new Object[]{var1, var2, var3, var4});
      }
   }
}
