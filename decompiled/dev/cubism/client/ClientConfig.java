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

   // $VF: Could not inline inconsistent finally blocks
   // Please report this to the Vineflower issue tracker, at https://github.com/Vineflower/vineflower/issues with a copy of the class file (if you have the rights to distribute it!)
   private static Properties read() {
      Properties var0 = new Properties();
      if (Files.exists(FILE)) {
         try {
            Throwable var1 = null;
            Object var2 = null;

            try {
               BufferedReader var3 = Files.newBufferedReader(FILE);

               try {
                  var0.load(var3);
               } finally {
                  if (var3 != null) {
                     var3.close();
                  }
               }
            } catch (Throwable var11) {
               if (var1 == null) {
                  var1 = var11;
               } else if (var1 != var11) {
                  var1.addSuppressed(var11);
               }

               throw var1;
            }
         } catch (IOException var12) {
            return var0;
         }
      }

      if (var0.getProperty("showStorageLine") == null) {
         var0.setProperty("showStorageLine", "false");
         store(var0);
      }

      return var0;
   }

   // $VF: Could not inline inconsistent finally blocks
   // Please report this to the Vineflower issue tracker, at https://github.com/Vineflower/vineflower/issues with a copy of the class file (if you have the rights to distribute it!)
   private static void store(Properties var0) {
      try {
         Throwable var1 = null;
         Object var2 = null;

         try {
            BufferedWriter var3 = Files.newBufferedWriter(FILE);

            try {
               var0.store(var3, "Cubism client options. showStorageLine: show the storage position on the F3 screen. edgeCameraTilt: true or false.");
            } finally {
               if (var3 != null) {
                  var3.close();
               }
            }
         } catch (Throwable var11) {
            if (var1 == null) {
               var1 = var11;
            } else if (var1 != var11) {
               var1.addSuppressed(var11);
            }

            throw var1;
         }
      } catch (IOException var12) {
      }
   }
}
