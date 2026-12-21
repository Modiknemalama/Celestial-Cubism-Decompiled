package dev.cubism.mixin.mob;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import dev.cubism.cube.SeamLayout;
import dev.cubism.seam.SeamInteraction;
import java.util.List;
import java.util.function.Predicate;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal;
import net.minecraft.world.entity.ai.goal.target.TargetGoal;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(NearestAttackableTargetGoal.class)
public abstract class TargetSearchMixin extends TargetGoal {
   private TargetSearchMixin(Mob var1) {
      super(var1, false);
   }

   @WrapOperation(
      method = "findTarget",
      at = @At(
         value = "INVOKE",
         target = "Lnet/minecraft/world/level/Level;getEntitiesOfClass(Ljava/lang/Class;Lnet/minecraft/world/phys/AABB;Ljava/util/function/Predicate;)Ljava/util/List;"
      )
   )
   private <T> List<T> cubism$searchAcrossSeams(Level var1, Class<T> var2, AABB var3, Predicate<? super T> var4, Operation<List<T>> var5) {
      SeamLayout var6 = SeamLayout.of(var1);
      return var6 == null
         ? (List)var5.call(new Object[]{var1, var2, var3, var4})
         : SeamInteraction.acrossSeams(var6, this.mob.getX(), this.mob.getZ(), var3, var4x -> (List<T>)var5.call(new Object[]{var1, var2, var4x, var4}));
   }
}
