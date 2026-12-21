package dev.cubism.client;

import java.io.BufferedReader;
import java.io.BufferedWriter;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Properties;
import net.neoforged.fml.loading.FMLEnvironment;
import net.neoforged.fml.loading.FMLPaths;

public final class ClientConfig {
   private static final String SHOW_STORAGE_LINE = "showStorageLine";
   private static final String EDGE_CAMERA_TILT = "edgeCameraTilt";
   private static final Path FILE = FMLPaths.CONFIGDIR.get().resolve("cubism-client.properties");
   private static final Properties PROPERTIES = read();
   public static final boolean traceLook = Boolean.parseBoolean(PROPERTIES.getProperty("traceLook", "false"));
   public static final boolean debugCommands = !FMLEnvironment.production || Boolean.parseBoolean(PROPERTIES.getProperty("debugCommands", "false"));
   public static final boolean traceLoads = Boolean.parseBoolean(PROPERTIES.getProperty("traceLoads", "false"));
   public static int voxyHide = 1;
   public static int voxyOnly = -1;
   public static final boolean showStorageLine = Boolean.parseBoolean(PROPERTIES.getProperty("showStorageLine", "false"));
   private static boolean edgeCameraTilt = Boolean.parseBoolean(PROPERTIES.getProperty("edgeCameraTilt", "true"));

   private ClientConfig() {
   }

   public static boolean edgeCameraTilt() {
      return edgeCameraTilt;
   }

   public static void setEdgeCameraTilt(boolean var0) {
      edgeCameraTilt = var0;
      PROPERTIES.setProperty("edgeCameraTilt", Boolean.toString(var0));
      store(PROPERTIES);
   }

   private static Properties read() {
      Properties properties = new Properties();
      if (Files.exists(FILE)) {
         try (BufferedReader reader = Files.newBufferedReader(FILE)) {
            properties.load(reader);
         } catch (IOException exception) {
            return properties;
         }
      }

      if (properties.getProperty(SHOW_STORAGE_LINE) == null) {
         properties.setProperty(SHOW_STORAGE_LINE, "false");
         store(properties);
      }

      return properties;
   }

   private static void store(Properties properties) {
      try (BufferedWriter writer = Files.newBufferedWriter(FILE)) {
         properties.store(writer, "Cubism client options. showStorageLine: show the storage position on the F3 screen. edgeCameraTilt: true or false.");
      } catch (IOException ignored) {
      }
   }

}
