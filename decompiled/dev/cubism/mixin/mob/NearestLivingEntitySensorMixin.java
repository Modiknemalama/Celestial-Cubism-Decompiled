package dev.cubism.mixin.mob;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;
import dev.cubism.cube.SeamLayout;
import dev.cubism.seam.SeamInteraction;
import java.util.List;
import java.util.function.Predicate;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.sensing.NearestLivingEntitySensor;
import net.minecraft.world.phys.AABB;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(NearestLivingEntitySensor.class)
public abstract class NearestLivingEntitySensorMixin {
   @WrapOperation(
      method = "doTick",
      at = @At(
         value = "INVOKE",
         target = "Lnet/minecraft/server/level/ServerLevel;getEntitiesOfClass(Ljava/lang/Class;Lnet/minecraft/world/phys/AABB;Ljava/util/function/Predicate;)Ljava/util/List;"
      )
   )
   private <T> List<T> cubism$senseAcrossSeams(
      ServerLevel var1, Class<T> var2, AABB var3, Predicate<? super T> var4, Operation<List<T>> var5, @Local(argsOnly = true) LivingEntity var6
   ) {
      SeamLayout var7 = SeamLayout.of(var1);
      return var7 == null
         ? (List)var5.call(new Object[]{var1, var2, var3, var4})
         : SeamInteraction.acrossSeams(var7, var6.getX(), var6.getZ(), var3, var4x -> (List<T>)var5.call(new Object[]{var1, var2, var4x, var4}));
   }
}
