package dev.cubism.mixin.block;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import dev.cubism.cube.SeamLayout;
import dev.cubism.seam.SeamInteraction;
import java.util.List;
import java.util.function.Predicate;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.ContainerOpenersCounter;
import net.minecraft.world.level.entity.EntityTypeTest;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(ContainerOpenersCounter.class)
public abstract class ContainerOpenersMixin {
   @WrapOperation(
      method = "getPlayersWithContainerOpen",
      at = @At(
         value = "INVOKE",
         target = "Lnet/minecraft/world/level/Level;getEntities(Lnet/minecraft/world/level/entity/EntityTypeTest;Lnet/minecraft/world/phys/AABB;Ljava/util/function/Predicate;)Ljava/util/List;"
      )
   )
   private List<Player> cubism$playersOnOtherFaces(
      Level var1, EntityTypeTest<Entity, Player> var2, AABB var3, Predicate<? super Player> var4, Operation<List<Player>> var5
   ) {
      Vec3 var6 = var3.getCenter();
      SeamLayout var7 = SeamLayout.at(var1, Mth.floor(var6.x), Mth.floor(var6.z));
      return var7 == null
         ? (List)var5.call(new Object[]{var1, var2, var3, var4})
         : SeamInteraction.acrossSeams(var7, var6.x, var6.z, var3, var4x -> (List<Player>)var5.call(new Object[]{var1, var2, var4x, var4}));
   }
}
