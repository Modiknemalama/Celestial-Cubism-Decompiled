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

   static @Nullable PlanetMapCache forWorld(ServerLevel level, SeamLayout layout) {
      MinecraftServer server = level.getServer();
      Path datapacks = server.getWorldPath(LevelResource.DATAPACK_DIR);
      if (Files.isDirectory(datapacks)) {
         try (Stream<Path> entries = Files.list(datapacks)) {
            if (entries.findAny().isPresent()) {
               return null;
            }
         } catch (IOException exception) {
            return null;
         }
      }

      String mods = ModList.get()
         .getMods()
         .stream()
         .map(mod -> mod.getModId() + "=" + mod.getVersion())
         .sorted()
         .collect(Collectors.joining(","));
      String packs = String.join(",", server.getPackRepository().getSelectedIds());
      CelestialWorlds.Definition definition = layout.celestialDefinition();
      CubeSettings settings = CubeSettings.of(level.getChunkSource().getGenerator());
      String encodedSettings = settings == null
         ? ""
         : ((JsonElement)CubeSettings.CODEC.encodeStart(JsonOps.INSTANCE, settings).getOrThrow()).toString();
      if (definition != null && definition.custom() != null) {
         encodedSettings += PlanetDefinition.CODEC.encodeStart(JsonOps.INSTANCE, definition.custom()).getOrThrow().toString();
      }

      String identity = server.getServerVersion()
         + "|" + mods
         + "|" + packs
         + "|" + level.getSeed()
         + "|" + layout.gridId()
         + "|" + layout.offsetX(0)
         + "|" + layout.radius
         + "|" + layout.edgeRounding()
         + "|" + encodedSettings;
      Path file = server.getWorldPath(LevelResource.ROOT)
         .resolve("cubism-planet-maps")
         .resolve(layout.offsetX(0) + ".bin");
      return new PlanetMapCache(file, identity);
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

   byte @Nullable [] read() {
      if (!Files.isRegularFile(this.file)) {
         return null;
      }

      try (DataInputStream input = new DataInputStream(Files.newInputStream(this.file))) {
         if (input.readInt() != FORMAT || !Objects.equals(input.readUTF(), this.identity)) {
            return null;
         }

         byte[] data = input.readNBytes(PlanetMap.MAP_BYTES);
         return data.length == PlanetMap.MAP_BYTES && input.read() == -1 ? data : null;
      } catch (IOException exception) {
         return null;
      }
   }
   void save(byte[] data) {
      Path temporary = null;
      try {
         Files.createDirectories(this.file.getParent());
         temporary = Files.createTempFile(this.file.getParent(), "planet-", ".tmp");
         try (DataOutputStream output = new DataOutputStream(Files.newOutputStream(temporary))) {
            output.writeInt(FORMAT);
            output.writeUTF(this.identity);
            output.write(data);
         }

         try {
            Files.move(temporary, this.file, StandardCopyOption.ATOMIC_MOVE, StandardCopyOption.REPLACE_EXISTING);
         } catch (AtomicMoveNotSupportedException exception) {
            Files.move(temporary, this.file, StandardCopyOption.REPLACE_EXISTING);
         }
      } catch (IOException exception) {
         LoggerFactory.getLogger("cubism").debug("Could not cache orbital map {}", this.file, exception);
      } finally {
         if (temporary != null) {
            try {
               Files.deleteIfExists(temporary);
            } catch (IOException ignored) {
            }
         }
      }
   }

}
