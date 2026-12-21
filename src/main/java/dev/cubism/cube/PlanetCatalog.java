package dev.cubism.cube;

import com.google.gson.JsonParser;
import com.mojang.serialization.JsonOps;
import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Properties;
import java.util.Map.Entry;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.packs.resources.Resource;
import net.minecraft.world.level.storage.LevelResource;

public final class PlanetCatalog {
   private static final String DIRECTORY = "cubism/planets";
   private static volatile List<CelestialWorlds.Definition> serverPlanets = List.of();

   private PlanetCatalog() {
   }

   public static List<CelestialWorlds.Definition> serverPlanets() {
      return serverPlanets;
   }

   public static void clear() {
      serverPlanets = List.of();
   }

   // $VF: Could not inline inconsistent finally blocks
   // Please report this to the Vineflower issue tracker, at https://github.com/Vineflower/vineflower/issues with a copy of the class file (if you have the rights to distribute it!)
   public static void load(MinecraftServer var0) {
      clear();
      if (CelestialWorlds.EXTENSION != null) {
         Map<ResourceLocation, Resource> var1 = var0.getResourceManager().listResources("cubism/planets", var0x -> var0x.getPath().endsWith(".json"));
         if (var1.size() > 33) {
            throw new IllegalArgumentException("Cubism Extended supports up to 33 custom planets per world");
         }

         ArrayList<CelestialWorlds.Definition> var2 = new ArrayList<>();

         for (Entry<ResourceLocation, Resource> var3 : var1.entrySet().stream().sorted(Entry.comparingByKey()).toList()) {
            ResourceLocation var5 = (ResourceLocation)var3.getKey();
            ResourceLocation var6 = ResourceLocation.fromNamespaceAndPath(
               var5.getNamespace(), var5.getPath().substring("cubism/planets".length() + 1, var5.getPath().length() - 5)
            );

            try {
               Throwable var7 = null;
               Object var8 = null;

               try {
                  BufferedReader var9 = ((Resource)var3.getValue()).openAsReader();

                  try {
                     PlanetDefinition var10 = PlanetDefinition.CODEC.parse(JsonOps.INSTANCE, JsonParser.parseReader(var9)).getOrThrow();
                     var2.add(CelestialWorlds.Definition.custom(var6, var10));
                  } finally {
                     if (var9 != null) {
                        var9.close();
                     }
                  }
               } catch (Throwable var18) {
                  if (var7 == null) {
                     var7 = var18;
                  } else if (var7 != var18) {
                     var7.addSuppressed(var18);
                  }

                  throw var7;
               }
            } catch (IOException | RuntimeException var19) {
               throw new IllegalArgumentException("Invalid Cubism planet " + var6 + ": " + var19.getMessage(), var19);
            }
         }

         List<CelestialWorlds.Definition> var20 = validate(var2);
         rememberStorage(var0, var20);
         serverPlanets = var20;
      }
   }

   public static List<CelestialWorlds.Definition> validate(List<CelestialWorlds.Definition> var0) {
      ArrayList<CelestialWorlds.Definition> var1 = new ArrayList<>(CelestialWorlds.COMPANIONS);
      HashMap<ResourceLocation, CelestialWorlds.Definition> var2 = new HashMap<>();
      var1.forEach(var1x -> var2.put(var1x.id(), var1x));
      HashSet<Integer> var3 = new HashSet<>();

      for (CelestialWorlds.Definition var4 : var0) {
         ResourceLocation var6 = var4.id();
         PlanetDefinition var7 = Objects.requireNonNull(var4.custom());
         if (!var6.equals(PlanetDefinition.Orbit.SUN) && !var6.equals(PlanetDefinition.Orbit.EARTH) && var2.putIfAbsent(var6, var4) == null) {
            if (!var3.add(var7.slot())) {
               throw new IllegalArgumentException("Duplicate planet storage_slot: " + var7.slot());
            }

            if (var7.rounding() < var7.radius()
               && !(var7.gravityRange() <= var7.radius() + 288)
               && var7.orbit().radius() > 0.0 != var7.orbit().earthOrbitScale() > 0.0) {
               var7.terrain().ifPresent(var2x -> {
                  for (PlanetTerrain.Crater var3x : var2x.craters()) {
                     int var5 = (int)Math.ceil(var3x.radius() * 1.22);
                     if (Math.max(Math.abs(var3x.x()), Math.abs(var3x.z())) + var5 > var7.radius() - var7.rounding()) {
                        throw new IllegalArgumentException("Crater crosses the rounded edge of planet " + var6);
                     }
                  }
               });
               var1.add(var4);
               continue;
            }

            throw new IllegalArgumentException("Invalid rounding, gravity range, or orbit radius for planet " + var6);
         }

         throw new IllegalArgumentException("Reserved or duplicate planet ID: " + var6);
      }

      for (CelestialWorlds.Definition var9 : var0) {
         HashSet var11 = new HashSet();
         CelestialWorlds.Definition var12 = var9;

         while (var12 != null && var12.custom() != null) {
            if (!var11.add(var12.id())) {
               throw new IllegalArgumentException("Planet orbit cycle involving " + var12.id());
            }

            ResourceLocation var8 = var12.custom().orbit().parent();
            if (var8.equals(PlanetDefinition.Orbit.SUN) || var8.equals(PlanetDefinition.Orbit.EARTH)) {
               break;
            }

            var12 = (CelestialWorlds.Definition)var2.get(var8);
            if (var12 == null) {
               throw new IllegalArgumentException("Unknown orbit parent " + var8 + " for " + var9.id());
            }
         }
      }

      return List.copyOf(var1);
   }

   // $VF: Could not inline inconsistent finally blocks
   // Please report this to the Vineflower issue tracker, at https://github.com/Vineflower/vineflower/issues with a copy of the class file (if you have the rights to distribute it!)
   private static void rememberStorage(MinecraftServer var0, List<CelestialWorlds.Definition> var1) {
      Path var2 = var0.getWorldPath(LevelResource.ROOT).resolve("cubism-planets.properties");
      Properties var3 = new Properties();

      try {
         if (Files.exists(var2)) {
            Throwable var4 = null;
            Object var5 = null;

            try {
               InputStream var6 = Files.newInputStream(var2);

               try {
                  var3.load(var6);
               } finally {
                  if (var6 != null) {
                     var6.close();
                  }
               }
            } catch (Throwable var46) {
               if (var4 == null) {
                  var4 = var46;
               } else if (var4 != var46) {
                  var4.addSuppressed(var46);
               }

               throw var4;
            }
         }

         boolean var48 = false;

         for (CelestialWorlds.Definition var49 : var1) {
            if (var49.custom() != null) {
               String var7 = "slot." + var49.custom().slot();
               String var8 = var49.id() + "," + var49.radius();
               String var9 = var3.getProperty(var7);
               if (var9 != null && !var9.equals(var8)) {
                  throw new IllegalArgumentException("Planet storage " + var7 + " is already reserved for " + var9);
               }

               for (String var10 : var3.stringPropertyNames()) {
                  if (!var7.equals(var10) && var3.getProperty(var10).startsWith(var49.id() + ",")) {
                     throw new IllegalArgumentException("Cannot move saved planet " + var49.id() + " to another storage_slot");
                  }
               }

               if (var9 == null) {
                  var3.setProperty(var7, var8);
                  var48 = true;
               }
            }
         }

         if (var48) {
            Path var50 = Files.createTempFile(var2.getParent(), "cubism-planets-", ".tmp");

            try {
               Throwable var52 = null;
               Object var53 = null;

               try {
                  OutputStream var54 = Files.newOutputStream(var50);

                  try {
                     var3.store(var54, "Reserved Cubism planet terrain storage");
                  } finally {
                     if (var54 != null) {
                        var54.close();
                     }
                  }
               } catch (Throwable var43) {
                  if (var52 == null) {
                     var52 = var43;
                  } else if (var52 != var43) {
                     var52.addSuppressed(var43);
                  }

                  throw var52;
               }

               Files.move(var50, var2, StandardCopyOption.ATOMIC_MOVE, StandardCopyOption.REPLACE_EXISTING);
            } finally {
               Files.deleteIfExists(var50);
            }
         }
      } catch (IOException var47) {
         throw new IllegalStateException("Unable to store Cubism planet layout for this world", var47);
      }
   }
}
