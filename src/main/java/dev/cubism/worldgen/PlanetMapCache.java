package dev.cubism.worldgen;

import com.google.gson.JsonElement;
import com.mojang.serialization.JsonOps;
import dev.cubism.cube.CelestialWorlds;
import dev.cubism.cube.PlanetDefinition;
import dev.cubism.cube.SeamLayout;
import java.io.DataInputStream;
import java.io.DataOutputStream;
import java.io.IOException;
import java.nio.file.AtomicMoveNotSupportedException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.Objects;
import java.util.stream.Collectors;
import java.util.stream.Stream;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.storage.LevelResource;
import net.neoforged.fml.ModList;
import org.jspecify.annotations.Nullable;
import org.slf4j.LoggerFactory;

record PlanetMapCache(Path file, String identity) {
   private static final int FORMAT = 1;

   // $VF: Could not inline inconsistent finally blocks
   // Please report this to the Vineflower issue tracker, at https://github.com/Vineflower/vineflower/issues with a copy of the class file (if you have the rights to distribute it!)
   static @Nullable PlanetMapCache forWorld(ServerLevel var0, SeamLayout var1) {
      MinecraftServer var2 = var0.getServer();
      Path var3 = var2.getWorldPath(LevelResource.DATAPACK_DIR);
      if (Files.isDirectory(var3)) {
         try {
            Throwable var4 = null;
            Object var5 = null;

            try {
               label133: {
                  Stream var6 = Files.list(var3);

                  try {
                     if (!var6.findAny().isPresent()) {
                        break label133;
                     }
                  } finally {
                     if (var6 != null) {
                        var6.close();
                     }
                  }

                  return null;
               }
            } catch (Throwable var18) {
               if (var4 == null) {
                  var4 = var18;
               } else if (var4 != var18) {
                  var4.addSuppressed(var18);
               }

               throw var4;
            }
         } catch (IOException var19) {
            return null;
         }
      }

      String var20 = ModList.get()
         .getMods()
         .stream()
         .map(var0x -> var0x.getModId() + "=" + var0x.getVersion().toString())
         .sorted()
         .collect(Collectors.joining(","));
      String var21 = String.join(",", var2.getPackRepository().getSelectedIds());
      CelestialWorlds.Definition var22 = var1.celestialDefinition();
      CubeSettings var7 = CubeSettings.of(var0.getChunkSource().getGenerator());
      String var8 = var7 == null ? "" : ((JsonElement)CubeSettings.CODEC.encodeStart(JsonOps.INSTANCE, var7).getOrThrow()).toString();
      if (var22 != null && var22.custom() != null) {
         var8 = var8 + ((JsonElement)PlanetDefinition.CODEC.encodeStart(JsonOps.INSTANCE, var22.custom()).getOrThrow()).toString();
      }

      String var9 = var2.getServerVersion()
         + "|"
         + var20
         + "|"
         + var21
         + "|"
         + var0.getSeed()
         + "|"
         + var1.gridId()
         + "|"
         + var1.offsetX(0)
         + "|"
         + var1.radius
         + "|"
         + var1.edgeRounding()
         + "|"
         + var8;
      Path var10 = var2.getWorldPath(LevelResource.ROOT).resolve("cubism-planet-maps").resolve(var1.offsetX(0) + ".bin");
      return new PlanetMapCache(var10, var9);
   }

   // $VF: Could not inline inconsistent finally blocks
   // Please report this to the Vineflower issue tracker, at https://github.com/Vineflower/vineflower/issues with a copy of the class file (if you have the rights to distribute it!)
   byte @Nullable [] read() {
      if (!Files.isRegularFile(this.file)) {
         return null;
      }

      try {
         Throwable var1 = null;
         Object var2 = null;

         try {
            DataInputStream var3 = new DataInputStream(Files.newInputStream(this.file));

            byte[] var10000;
            try {
               if (var3.readInt() != 1 || !Objects.equals(var3.readUTF(), this.identity)) {
                  return null;
               }

               byte[] var4 = var3.readNBytes(PlanetMap.MAP_BYTES);
               var10000 = var4.length == PlanetMap.MAP_BYTES && var3.read() == -1 ? var4 : null;
            } finally {
               if (var3 != null) {
                  var3.close();
               }
            }

            return var10000;
         } catch (Throwable var12) {
            if (var1 == null) {
               var1 = var12;
            } else if (var1 != var12) {
               var1.addSuppressed(var12);
            }

            throw var1;
         }
      } catch (IOException var13) {
         return null;
      }
   }

   // $VF: Could not inline inconsistent finally blocks
   // Please report this to the Vineflower issue tracker, at https://github.com/Vineflower/vineflower/issues with a copy of the class file (if you have the rights to distribute it!)
   void save(byte[] var1) {
      Path var2 = null;

      try {
         Files.createDirectories(this.file.getParent());
         var2 = Files.createTempFile(this.file.getParent(), "planet-", ".tmp");
         Throwable var3 = null;
         Object var4 = null;

         try {
            DataOutputStream var5 = new DataOutputStream(Files.newOutputStream(var2));

            try {
               var5.writeInt(1);
               var5.writeUTF(this.identity);
               var5.write(var1);
            } finally {
               if (var5 != null) {
                  var5.close();
               }
            }
         } catch (Throwable var30) {
            if (var3 == null) {
               var3 = var30;
            } else if (var3 != var30) {
               var3.addSuppressed(var30);
            }

            throw var3;
         }

         try {
            Files.move(var2, this.file, StandardCopyOption.ATOMIC_MOVE, StandardCopyOption.REPLACE_EXISTING);
         } catch (AtomicMoveNotSupportedException var28) {
            Files.move(var2, this.file, StandardCopyOption.REPLACE_EXISTING);
         }
      } catch (IOException var31) {
         LoggerFactory.getLogger("cubism").debug("Could not cache orbital map {}", this.file, var31);
      } finally {
         if (var2 != null) {
            try {
               Files.deleteIfExists(var2);
            } catch (IOException var27) {
            }
         }
      }
   }
}
