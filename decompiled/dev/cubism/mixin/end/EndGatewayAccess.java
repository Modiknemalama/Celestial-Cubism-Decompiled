package dev.cubism.mixin.end;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.entity.TheEndGatewayBlockEntity;
import net.minecraft.world.level.levelgen.feature.configurations.EndGatewayConfiguration;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;
import org.spongepowered.asm.mixin.gen.Invoker;

@Mixin(TheEndGatewayBlockEntity.class)
public interface EndGatewayAccess {
   @Accessor("exitPortal")
   BlockPos cubism$exit();

   @Invoker("findOrCreateValidTeleportPos")
   static BlockPos cubism$outerIsland(ServerLevel var0, BlockPos var1) {
      throw new AssertionError();
   }

   @Invoker("spawnGatewayPortal")
   static void cubism$spawnGateway(ServerLevel var0, BlockPos var1, EndGatewayConfiguration var2) {
      throw new AssertionError();
   }
}
