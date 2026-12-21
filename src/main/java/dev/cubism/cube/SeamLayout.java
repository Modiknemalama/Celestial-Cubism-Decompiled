package dev.cubism.cube;

import com.mojang.math.OctahedralGroup;
import dev.cubism.CubismMod;
import dev.cubism.end.EndPlanet;
import dev.cubism.worldgen.CubeSettings;
import dev.cubism.worldgen.FlatLayers;
import dev.cubism.worldgen.GridWorldgen;
import dev.cubism.worldgen.structure.SeamFold;
import it.unimi.dsi.fastutil.longs.LongSet;
import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.Supplier;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Vec3i;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.GameRules;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.dimension.DimensionType;
import net.minecraft.world.level.levelgen.NoiseBasedChunkGenerator;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

public final class SeamLayout {
   private static final int COMPANION_OPEN_HEIGHT = 96;
   public static final Direction[] FACES = new Direction[]{Direction.UP, Direction.EAST, Direction.DOWN, Direction.WEST, Direction.SOUTH, Direction.NORTH};
   public static final int SPACE = FACES.length;
   public static final int SPACE_X = -10000000;
   public static final int SPACE_HALF = 8000000;
   private static final double SPACE_LEAVE_HEIGHT = 24.0;
   private static final double SPACE_RETURN_HEIGHT = 8.0;
   private static final double STRIP_LEAVE_MARGIN = 8.0;
   private static final double STRIP_RETURN_MARGIN = 16.0;
   private static volatile @Nullable SeamLayout clientOverworld;
   private static volatile @Nullable SeamLayout clientNether;
   private static volatile Map<ResourceKey<Level>, SeamLayout> clientCompanions = Map.of();
   private static final Map<ResourceKey<Level>, SeamLayout> SERVER_LEVELS = new ConcurrentHashMap<>();
   private static final ThreadLocal<SeamLayout.Scope> SCOPE = new ThreadLocal<>();
   private static final int NETHER_DEPTH_SPAN = 128;
   private static final int NETHER_CAVE_HEIGHT = 128;
   private static final int NETHER_SCALE = 2;
   private static final int NETHER_LAVA_LEVEL = 32;
   private static final int MIN_NETHER_RADIUS = 16;
   public final int radius;
   public final int centerY;
   public final int surfaceY;
   public final int openHeight;
   public final boolean nether;
   private final CelestialWorlds.@Nullable Definition celestialWorld;
   private final int firstFaceX;
   private final @Nullable SeamLayout homeGrid;
   private volatile SeamLayout.@Nullable TimedPose recentPose;
   private volatile @Nullable Level solarLevel;
   private volatile MoonOrbit.Clock moonClock = MoonOrbit.Clock.DEFAULT;
   private final BlockPos spaceOrigin;
   private final int spaceHalf;
   private final List<SeamLayout> grids;
   private final int firstEmbeddedX;
   public final SeamFold fold;
   public final CubeGravity gravity;
   public final int innerBedrockRadius;
   public final int deepslateDepth;
   public final int coreDepth;
   public final int spacing;
   private int overworldRadius;
   private int land;
   private @Nullable FlatLayers flat;
   private final int[][] rotations = new int[FACES.length + 1][];
   private final int[][][] motions = new int[FACES.length + 1][FACES.length + 1][];
   private final @Nullable OctahedralGroup[][] blockRotations = new OctahedralGroup[FACES.length + 1][FACES.length + 1];
   private static final int PORTAL_EDGE_MARGIN = 8;
   private static final int WEDGE_FLOOR_MARGIN = 16;
   private static final OctahedralGroup[] BLOCK_GROUPS = OctahedralGroup.values();
   private static final int[][] BLOCK_GROUP_MOTIONS = blockGroupMotions();
   private static final double HORIZON_SLACK = 64.0;
   private static final int UNDERGROUND = 32;
   private static final int CROSSING_LEAD = 96;
   private static final int SPACE_VIEW_CHUNKS = 6;

   public SeamLayout(int var1) {
      this(var1, 64, 128);
   }

   public SeamLayout(int var1, int var2, int var3) {
      this(var1, var2, var3, CelestialWorlds.COMPANIONS);
   }

   public SeamLayout(int var1, int var2, int var3, List<CelestialWorlds.Definition> var4) {
      this(CubePlanetMath.getRadiusBlocks(var1), 64, 256, CubePlanetMath.getInnerBedrockRadius(var1, var3), var2, false, null, null, 0, var4);
   }

   public static SeamLayout of(CubeSettings var0) {
      return of(var0, CelestialWorlds.COMPANIONS);
   }

   public static SeamLayout of(CubeSettings var0, List<CelestialWorlds.Definition> var1) {
      int[] var2 = var0.layerDepths();
      SeamLayout var3 = new SeamLayout(var0.diameterChunks(), var2[0], var2[1], var1);
      var3.land = var0.flat().isPresent() ? 0 : var0.land();
      var3.flat = var0.flat().orElse(null);
      return var3;
   }

   private SeamLayout(
      int var1,
      int var2,
      int var3,
      int var4,
      int var5,
      boolean var6,
      CelestialWorlds.@Nullable Definition var7,
      @Nullable SeamLayout var8,
      int var9,
      List<CelestialWorlds.Definition> var10
   ) {
      this.nether = var6;
      this.celestialWorld = var7;
      this.radius = var1;
      this.overworldRadius = var1;
      this.surfaceY = var2;
      this.centerY = var2 - var1;
      this.firstFaceX = var9;
      this.homeGrid = var8;
      if (var8 != null && var7 != null && var9 != 0) {
         this.spaceOrigin = new BlockPos(var9 + 65536, this.centerY, 4194304);
         this.spaceHalf = var7.radius() + 384;
      } else {
         this.spaceOrigin = new BlockPos(-10000000, this.centerY, 0);
         this.spaceHalf = 8000000;
      }

      this.openHeight = var3;
      this.innerBedrockRadius = var4;
      this.coreDepth = var1 - var4;
      this.deepslateDepth = Math.clamp(var5, 1, this.coreDepth - 1);
      this.spacing = (Math.floorDiv(this.radius + var3, 16) + 1) * 32;

      for (int var11 = 0; var11 < FACES.length; var11++) {
         this.rotations[var11] = rotation(FACES[var11]);
      }

      this.rotations[SPACE] = rotation(Direction.UP);

      for (int var13 = 0; var13 < this.motions.length; var13++) {
         for (int var12 = 0; var12 < this.motions.length; var12++) {
            this.motions[var13][var12] = this.computeMotion(var13, var12);
         }
      }

      this.fold = new SeamFold(this);
      this.gravity = var7 == null
         ? new CubeGravity(this, SolarSystem.forLayout(this, var10))
         : new CubeGravity(this, SolarSystem.fromCompanion(var7, Objects.requireNonNull(var8)));
      this.grids = !var6 && var7 == null ? var10.stream().map(var1x -> embedded(var1x, this)).toList() : List.of();
      this.firstEmbeddedX = this.grids.stream().mapToInt(var0 -> var0.firstFaceX - var0.spacing / 2).min().orElse(Integer.MAX_VALUE);
   }

   public static SeamLayout companion(CelestialWorlds.Definition var0, SeamLayout var1) {
      return new SeamLayout(var0.radius(), 64, 96, 1, 64, false, var0, var1, 0, List.of());
   }

   private static SeamLayout embedded(CelestialWorlds.Definition var0, SeamLayout var1) {
      int var2 = var0.storageX();
      int var3 = var1.offsetX(FACES.length - 1) + var1.spacing / 2;
      if (var3 >= var2 - 65536) {
         var2 += 8388608;
      }

      return new SeamLayout(var0.radius(), 64, 96, 1, 64, false, var0, var1, var2, List.of());
   }

   public CelestialWorlds.@Nullable Definition celestialDefinition() {
      return this.celestialWorld;
   }

   public SeamLayout orbitParent(ResourceLocation var1) {
      return var1.equals(this.gridId()) ? this : this.grids.stream().filter(var1x -> var1x.gridId().equals(var1)).findFirst().orElseThrow();
   }

   public PlanetDefinition.@Nullable Atmosphere atmosphere() {
      if (this.nether) {
         return null;
      } else if (this.celestialWorld != null && this.celestialWorld.custom() != null) {
         return this.celestialWorld.custom().atmosphere().orElse(null);
      } else {
         return this.celestialWorld != null && !this.celestialWorld.atmosphere() ? null : PlanetDefinition.Atmosphere.EARTH;
      }
   }

   public @Nullable PlanetTerrain planetTerrain() {
      return this.celestialWorld != null && this.celestialWorld.custom() != null ? this.celestialWorld.custom().terrain().orElse(null) : null;
   }

   public List<SeamLayout> grids() {
      return this.grids;
   }

   public SeamLayout gridAt(int var1, int var2) {
      if (var1 < this.firstEmbeddedX) {
         return this;
      }

      for (int var3 = 0; var3 < this.grids.size(); var3++) {
         SeamLayout var4 = this.grids.get(var3);
         if (var4.inRegion(var1, var2) || var4.inSpace(var1, var2)) {
            return var4;
         }
      }

      return this;
   }

   public ResourceLocation gridId() {
      return this.celestialWorld == null ? Level.OVERWORLD.location() : this.celestialWorld.id();
   }

   public CelestialPose pose(double var1) {
      if (this.hasSpace() && CelestialWorlds.EXTENSION != null) {
         MoonOrbit.Clock var3 = this.moonClock();
         double var4 = this.solarTicks(var1);
         double var6 = this.solarRate();
         SeamLayout.TimedPose var8 = this.recentPose;
         if (var8 != null && var8.ticks() == var1 && var8.solarTicks() == var4 && var8.solarRate() == var6 && var8.clock() == var3) {
            return var8.pose();
         }

         CelestialPose var9 = this.celestialWorld != null && this.homeGrid != null
            ? this.celestialWorld.pose(this.homeGrid, var1, var3)
            : CelestialWorlds.EXTENSION.homePose(this, var1, var4, var6);
         this.recentPose = new SeamLayout.TimedPose(var1, var4, var6, var3, var9);
         return var9;
      } else {
         return CelestialPose.IDENTITY;
      }
   }

   public double solarTicks(double var1) {
      Level var3 = this.systemRoot().solarLevel;
      return var3 == null ? var1 : var3.getDayTime() + (var1 - var3.getGameTime()) * this.solarRate();
   }

   private double solarRate() {
      return this.systemRoot().solarLevel instanceof ServerLevel var2 && !var2.getGameRules().getBoolean(GameRules.RULE_DAYLIGHT) ? 0.0 : 1.0;
   }

   public void bindSolarLevel(Level var1) {
      if (var1.dimension() == Level.OVERWORLD) {
         this.systemRoot().solarLevel = var1;
      }
   }

   public MoonOrbit.Clock moonClock() {
      return this.systemRoot().moonClock;
   }

   public void setMoonClock(MoonOrbit.Clock var1) {
      this.systemRoot().moonClock = var1;
   }

   public SeamLayout systemRoot() {
      return this.homeGrid == null ? this : this.homeGrid;
   }

   public Vec3 spaceStorage(Vec3 var1) {
      return var1.add(this.offsetX(SPACE) + 0.5, this.offsetY(SPACE) + 0.5, this.offsetZ(SPACE) + 0.5);
   }

   public boolean hasAtmosphere() {
      return this.atmosphere() != null;
   }

   public boolean isCompanion() {
      return this.celestialWorld != null;
   }

   public static SeamLayout nether(SeamLayout var0) {
      int var1 = Math.max(16, var0.radius / 2 - 32);
      SeamLayout var2 = new SeamLayout(var1, 0, 128, Math.max(1, var1 - 128), 64, true, null, null, 0, List.of());
      var2.overworldRadius = var0.radius;
      return var2;
   }

   public int storageY(int var1) {
      int var2 = this.surfaceY - var1;
      return var2 <= 0 ? var1 : this.surfaceY - Math.round(CubePlanetMath.crustDepth(var2, this.deepslateDepth, this.coreDepth));
   }

   public int overworldRadius() {
      return this.overworldRadius;
   }

   public BlockPos portalExit(SeamLayout var1, double var2, double var4, double var6) {
      int var8 = var1.faceIndexAt(Mth.floor(var2));
      double var9 = this.nether ? 0.5 : 2.0;
      double var11 = (this.nether ? this.radius + 32 : this.radius) - 8;
      double var13 = Math.clamp((var2 - var1.offsetX(var8) - 0.5) * var9, -var11, var11);
      double var15 = Math.clamp((var6 - 0.5) * var9, -var11, var11);
      return BlockPos.containing(this.offsetX(var8) + 0.5 + var13, var4, 0.5 + var15);
   }

   public static @Nullable SeamLayout active() {
      SeamLayout.Scope var0 = SCOPE.get();
      return var0 != null ? var0.layout() : null;
   }

   public static <T> T withActive(@Nullable SeamLayout var0, Supplier<T> var1) {
      SeamLayout.Scope var2 = SCOPE.get();
      SCOPE.set(new SeamLayout.Scope(var0));

      try {
         return (T)var1.get();
      } finally {
         SCOPE.set(var2);
      }
   }

   public static @Nullable SeamLayout of(ChunkGenerator var0) {
      if (var0 instanceof NoiseBasedChunkGenerator var1) {
         SeamLayout var2 = ((CubeSettings.Holder)var1).cubism$layout();
         return var2 != null ? var2 : (isSeam(var1) ? active() : null);
      } else {
         return null;
      }
   }

   public static boolean isSeam(NoiseBasedChunkGenerator var0) {
      return var0.generatorSettings().is(CubismMod.SEAM_SETTINGS) || isNether(var0) || CelestialWorlds.forGenerator(var0) != null;
   }

   public static boolean isNether(NoiseBasedChunkGenerator var0) {
      return var0.generatorSettings().is(CubismMod.NETHER_SEAM_SETTINGS);
   }

   public static @Nullable SeamLayout of(ServerLevel var0) {
      return of(var0.getChunkSource().getGenerator());
   }

   public static @Nullable SeamLayout ofServerLevel(ResourceKey<Level> var0) {
      return SERVER_LEVELS.get(var0);
   }

   public static void registerServerLevel(ServerLevel var0) {
      SeamLayout var1 = of(var0);
      if (var1 != null) {
         SERVER_LEVELS.put(var0.dimension(), var1);
         var1.bindSolarLevel(var0);
         GridWorldgen.register(var0, var1);
      }
   }

   public static void clearServerLevels() {
      SERVER_LEVELS.clear();
      GridWorldgen.clear();
   }

   public static void setClient(@Nullable SeamLayout var0, @Nullable SeamLayout var1, Map<ResourceKey<Level>, SeamLayout> var2) {
      clientOverworld = var0;
      clientNether = var1;
      clientCompanions = Map.copyOf(var2);
   }

   public static @Nullable SeamLayout clientOverworld() {
      return clientOverworld;
   }

   public static @Nullable SeamLayout of(Level var0) {
      if (var0 instanceof ServerLevel var1) {
         return of(var1);
      } else {
         if (!var0.isClientSide()) {
            return null;
         }

         ResourceKey var2 = var0.dimension();
         return var2 == Level.OVERWORLD ? clientOverworld : (var2 == Level.NETHER ? clientNether : clientCompanions.get(var2));
      }
   }

   public static @Nullable SeamLayout of(Entity var0) {
      return at(var0.level(), var0.getBlockX(), var0.getBlockZ());
   }

   public static @Nullable SeamLayout at(Level var0, BlockPos var1) {
      return at(var0, var1.getX(), var1.getZ());
   }

   public static @Nullable SeamLayout at(Level var0, int var1, int var2) {
      SeamLayout var3 = of(var0);
      return var3 == null ? null : var3.gridAt(var1, var2);
   }

   public static int[] rotation(Direction var0) {
      return switch (var0) {
         case DOWN -> new int[]{-1, 0, 0, 0, -1, 0, 0, 0, 1};
         case UP -> new int[]{1, 0, 0, 0, 1, 0, 0, 0, 1};
         case NORTH -> new int[]{1, 0, 0, 0, 0, 1, 0, -1, 0};
         case SOUTH -> new int[]{1, 0, 0, 0, 0, -1, 0, 1, 0};
         case WEST -> new int[]{0, -1, 0, 1, 0, 0, 0, 0, 1};
         case EAST -> new int[]{0, 1, 0, -1, 0, 0, 0, 0, 1};
         default -> throw new MatchException(null, null);
      };
   }

   public int[] rotation(int var1) {
      return this.rotations[var1];
   }

   public int offsetX(int var1) {
      return var1 == SPACE ? this.spaceOrigin.getX() : this.firstFaceX + var1 * this.spacing;
   }

   public int offsetY(int var1) {
      return var1 == SPACE ? this.spaceOrigin.getY() : this.centerY;
   }

   public int offsetZ(int var1) {
      return var1 == SPACE ? this.spaceOrigin.getZ() : 0;
   }

   public int spaceHalf() {
      return this.spaceHalf;
   }

   public boolean hasSpace() {
      return !this.nether;
   }

   public boolean inSpace(int var1, int var2) {
      return this.hasSpace() && Math.abs(var1 - this.spaceOrigin.getX()) < this.spaceHalf && Math.abs(var2 - this.spaceOrigin.getZ()) < this.spaceHalf;
   }

   public int regionOrFace(int var1, int var2) {
      int var3 = this.regionAt(var1, var2);
      return var3 >= 0 ? var3 : this.faceIndexAt(var1);
   }

   public int regionOfX(int var1) {
      return this.hasSpace() && Math.abs(var1 - this.spaceOrigin.getX()) < this.spaceHalf ? SPACE : this.faceIndexAt(var1);
   }

   public int regionAt(int var1, int var2) {
      return this.inRegion(var1, var2) ? this.faceIndexAt(var1) : (this.inSpace(var1, var2) ? SPACE : -1);
   }

   public int faceIndexAt(int var1) {
      int var2 = Math.floorDiv(var1 - this.firstFaceX + this.spacing / 2, this.spacing);
      return Math.clamp(var2, 0, FACES.length - 1);
   }

   public SeamFold.@Nullable Fold foldOfColumn(int var1, int var2) {
      if (!this.inRegion(var1, var2)) {
         return null;
      }

      int var3 = this.faceIndexAt(var1);
      int var4 = var1 - this.offsetX(var3);
      boolean var5 = Math.abs(var4) > this.radius;
      boolean var6 = Math.abs(var2) > this.radius;
      if (var5 == var6) {
         return null;
      }

      int var7 = var5 ? (var4 > 0 ? 0 : 1) : (var2 > 0 ? 2 : 3);
      return this.fold.get(var3, var7);
   }

   public boolean emptyChunk(ChunkPos var1) {
      return this.inSpace(var1.getMiddleBlockX(), var1.getMiddleBlockZ())
         ? true
         : !this.inRegion(var1.getMinBlockX(), var1.getMinBlockZ())
            && !this.inRegion(var1.getMaxBlockX(), var1.getMinBlockZ())
            && !this.inRegion(var1.getMinBlockX(), var1.getMaxBlockZ())
            && !this.inRegion(var1.getMaxBlockX(), var1.getMaxBlockZ());
   }

   public int generationFloor(ChunkPos var1) {
      if (!this.nether && this.inRegion(var1.getMiddleBlockX(), var1.getMiddleBlockZ())) {
         int var2 = this.offsetX(this.faceIndexAt(var1.getMiddleBlockX()));
         int var3 = Math.max(
            distanceFromZero(var1.getMinBlockX() - var2, var1.getMaxBlockX() - var2), distanceFromZero(var1.getMinBlockZ(), var1.getMaxBlockZ())
         );
         return Math.floorDiv(this.centerY + var3 - 16, 16) * 16;
      } else {
         return Integer.MIN_VALUE;
      }
   }

   private static int distanceFromZero(int var0, int var1) {
      return var0 > 0 ? var0 : (var1 < 0 ? -var1 : 0);
   }

   public boolean inRegion(int var1, int var2) {
      int var3 = this.spacing / 2;
      int var4 = this.firstFaceX - var3;
      return var1 >= var4 && var1 < var4 + FACES.length * this.spacing && var2 > -var3 && var2 < var3;
   }

   public void toCube(int var1, int var2, int var3, int var4, int[] var5) {
      int[] var6 = this.rotations[var1];
      int var7 = var2 - this.offsetX(var1);
      int var8 = var3 - this.offsetY(var1);
      int var9 = var4 - this.offsetZ(var1);
      var5[0] = var6[0] * var7 + var6[1] * var8 + var6[2] * var9;
      var5[1] = var6[3] * var7 + var6[4] * var8 + var6[5] * var9 + this.centerY;
      var5[2] = var6[6] * var7 + var6[7] * var8 + var6[8] * var9;
   }

   public void toStorage(int var1, int var2, int var3, int var4, int[] var5) {
      int[] var6 = this.rotations[var1];
      int var7 = var3 - this.centerY;
      var5[0] = var6[0] * var2 + var6[3] * var7 + var6[6] * var4 + this.offsetX(var1);
      var5[1] = var6[1] * var2 + var6[4] * var7 + var6[7] * var4 + this.offsetY(var1);
      var5[2] = var6[2] * var2 + var6[5] * var7 + var6[8] * var4 + this.offsetZ(var1);
   }

   public Vec3 storageToCube(int var1, double var2, double var4, double var6) {
      int[] var8 = this.rotations[var1];
      double var9 = var2 - this.offsetX(var1) - 0.5;
      double var11 = var4 - this.offsetY(var1) - 0.5;
      double var13 = var6 - this.offsetZ(var1) - 0.5;
      return new Vec3(
         var8[0] * var9 + var8[1] * var11 + var8[2] * var13 + 0.5,
         var8[3] * var9 + var8[4] * var11 + var8[5] * var13 + 0.5,
         var8[6] * var9 + var8[7] * var11 + var8[8] * var13 + 0.5
      );
   }

   public @Nullable Vec3 storageToCube(Vec3 var1) {
      int var2 = this.regionAt(Mth.floor(var1.x), Mth.floor(var1.z));
      return var2 < 0 ? null : this.storageToCube(var2, var1.x, var1.y, var1.z);
   }

   public Vec3 cubeToStorage(double var1, double var3, double var5) {
      double var7 = var1 - 0.5;
      double var9 = var3 - 0.5;
      double var11 = var5 - 0.5;
      int var13 = dominantFace(var7, var9, var11);
      if (this.hasSpace()
         && (
            Math.max(Math.abs(var7), Math.max(Math.abs(var9), Math.abs(var11))) > this.stratosphereTop() + 24.0
               || !this.storable(var13, new Vec3(var7, var9, var11), 8.0)
         )) {
         var13 = SPACE;
      }

      int[] var14 = this.rotations[var13];
      return new Vec3(
         var14[0] * var7 + var14[3] * var9 + var14[6] * var11 + this.offsetX(var13) + 0.5,
         var14[1] * var7 + var14[4] * var9 + var14[7] * var11 + this.offsetY(var13) + 0.5,
         var14[2] * var7 + var14[5] * var9 + var14[8] * var11 + this.offsetZ(var13) + 0.5
      );
   }

   public Vec3 ownerStorage(Vec3 var1) {
      if (this.regionAt(Mth.floor(var1.x), Mth.floor(var1.z)) != SPACE) {
         return var1;
      }

      Vec3 var2 = this.cubeOffset(SPACE, var1.x, var1.y, var1.z);
      double var3 = Math.min(this.stratosphereTop(), this.spacing / 2.0 - 1.0);
      double var5 = this.radius - 32;
      double var7 = Mth.clamp(var2.x, -var5, var5);
      double var9 = Mth.clamp(var2.y, -var5, var5);
      double var11 = Mth.clamp(var2.z, -var5, var5);
      double var13 = var2.x - var7;
      double var15 = var2.y - var9;
      double var17 = var2.z - var11;
      double var19 = Math.max(Math.abs(var13), Math.max(Math.abs(var15), Math.abs(var17)));
      double var21 = var19 > var3 - var5 ? (var3 - var5) / var19 : 1.0;
      double var23 = var7 + var13 * var21;
      double var25 = var9 + var15 * var21;
      double var27 = var11 + var17 * var21;
      int var29 = dominantFace(var23, var25, var27);
      int[] var30 = this.rotations[var29];
      return new Vec3(
         var30[0] * var23 + var30[3] * var25 + var30[6] * var27 + this.offsetX(var29) + 0.5,
         var30[1] * var23 + var30[4] * var25 + var30[7] * var27 + this.offsetY(var29) + 0.5,
         var30[2] * var23 + var30[5] * var25 + var30[8] * var27 + 0.5
      );
   }

   public int ownerFace(int var1, int var2, int var3) {
      int var4 = var1;
      int var5 = var2 - this.centerY;
      int var6 = var3;
      return dominantFace(var4, var5, var6);
   }

   private static int dominantFace(double var0, double var2, double var4) {
      double var6 = Math.abs(var0);
      double var8 = Math.abs(var2);
      double var10 = Math.abs(var4);
      if (var8 >= var6 && var8 >= var10) {
         return var2 >= 0.0 ? 0 : 2;
      } else if (var6 >= var10) {
         return var0 > 0.0 ? 1 : 3;
      } else {
         return var4 > 0.0 ? 4 : 5;
      }
   }

   public int[] motion(int var1, int var2) {
      return this.motions[var1][var2];
   }

   private static int[][] blockGroupMotions() {
      int[][] var0 = new int[BLOCK_GROUPS.length][];
      OctahedralGroup[] var4 = BLOCK_GROUPS;
      int var3 = BLOCK_GROUPS.length;

      for (int var2 = 0; var2 < var3; var2++) {
         OctahedralGroup var1 = var4[var2];
         Vec3i var5 = var1.rotate(Direction.EAST).getNormal();
         Vec3i var6 = var1.rotate(Direction.UP).getNormal();
         Vec3i var7 = var1.rotate(Direction.SOUTH).getNormal();
         var0[var1.ordinal()] = new int[]{var5.getX(), var6.getX(), var7.getX(), var5.getY(), var6.getY(), var7.getY(), var5.getZ(), var6.getZ(), var7.getZ()};
      }

      return var0;
   }

   public OctahedralGroup blockRotation(int var1, int var2) {
      OctahedralGroup var3 = this.blockRotations[var1][var2];
      if (var3 != null) {
         return var3;
      }

      int[] var4 = this.motion(var1, var2);
      OctahedralGroup[] var8 = BLOCK_GROUPS;
      int var7 = BLOCK_GROUPS.length;

      for (int var6 = 0; var6 < var7; var6++) {
         OctahedralGroup var5 = var8[var6];
         if (Arrays.equals(BLOCK_GROUP_MOTIONS[var5.ordinal()], 0, 9, var4, 0, 9)) {
            this.blockRotations[var1][var2] = var5;
            return var5;
         }
      }

      throw new IllegalStateException("The face motion is not a block rotation");
   }

   public int[] motionBetween(int var1, int var2) {
      return this.motions[this.faceIndexAt(var1)][this.faceIndexAt(var2)];
   }

   public boolean sharesSeam(int var1, int var2) {
      return var2 != var1 && this.motions[var1][var2][4] != -1;
   }

   public double pastWedge(int var1, double var2, double var4, double var6) {
      return Math.max(Math.abs(var2 - this.offsetX(var1) - 0.5), Math.abs(var6 - 0.5)) - (var4 - this.centerY - 0.5);
   }

   private int[] computeMotion(int var1, int var2) {
      int[] var3 = this.rotations[var2];
      int[] var4 = this.rotations[var1];
      int[] var5 = new int[12];

      for (int var6 = 0; var6 < 3; var6++) {
         for (int var7 = 0; var7 < 3; var7++) {
            int var8 = 0;

            for (int var9 = 0; var9 < 3; var9++) {
               var8 += var3[var9 * 3 + var6] * var4[var9 * 3 + var7];
            }

            var5[var6 * 3 + var7] = var8;
         }
      }

      int[] var12 = new int[]{this.offsetX(var1), this.offsetY(var1), this.offsetZ(var1)};
      int[] var13 = new int[]{this.offsetX(var2), this.offsetY(var2), this.offsetZ(var2)};

      for (int var14 = 0; var14 < 3; var14++) {
         int var15 = var13[var14];
         int var10 = 0;

         for (int var11 = 0; var11 < 3; var11++) {
            var15 -= var5[var14 * 3 + var11] * var12[var11];
            var10 += var5[var14 * 3 + var11];
         }

         var5[9 + var14] = var10 < 0 ? var15 + 1 : var15;
      }

      return var5;
   }

   public int crossingFace(double var1, double var3, double var5, double var7) {
      int var9 = Mth.floor(var1);
      int var10 = Mth.floor(var5);
      if (!this.inRegion(var9, var10)) {
         return -1;
      }

      int var11 = this.faceIndexAt(var9);
      if (this.pastWedge(var11, var1, var3, var5) <= var7) {
         return -1;
      }

      double var12 = var1 - this.offsetX(var11) - 0.5;
      double var14 = var3 - this.centerY - 0.5;
      double var16 = var5 - 0.5;
      int[] var18 = this.rotations[var11];
      int var19 = dominantFace(
         var18[0] * var12 + var18[1] * var14 + var18[2] * var16,
         var18[3] * var12 + var18[4] * var14 + var18[5] * var16,
         var18[6] * var12 + var18[7] * var14 + var18[8] * var16
      );
      return var19 == var11 ? -1 : var19;
   }

   public Vec3 cubeOffset(int var1, double var2, double var4, double var6) {
      int[] var8 = this.rotations[var1];
      double var9 = var2 - this.offsetX(var1) - 0.5;
      double var11 = var4 - this.offsetY(var1) - 0.5;
      double var13 = var6 - this.offsetZ(var1) - 0.5;
      return new Vec3(
         var8[0] * var9 + var8[1] * var11 + var8[2] * var13,
         var8[3] * var9 + var8[4] * var11 + var8[5] * var13,
         var8[6] * var9 + var8[7] * var11 + var8[8] * var13
      );
   }

   public double stratosphereTop() {
      return 320 - this.centerY - 0.5;
   }

   public boolean faceCanBeSeen(int var1, Vec3 var2) {
      double var3 = Math.max(Math.abs(var2.x), Math.max(Math.abs(var2.y), Math.abs(var2.z)));
      if (var3 <= this.radius) {
         return true;
      }

      Vec3 var5 = this.faceDown(var1);
      double[] var6 = new double[]{-var5.x, -var5.y, -var5.z};
      double[] var7 = new double[]{var2.x, var2.y, var2.z};
      int var8 = Math.abs(var6[0]) > 0.5 ? 0 : (Math.abs(var6[1]) > 0.5 ? 1 : 2);
      int var9 = (var8 + 1) % 3;
      int var10 = (var8 + 2) % 3;
      double var11 = var6[var8] > 0.0 ? 1.0 : -1.0;
      double var13 = this.radius - 32 - 64.0;
      double var15 = 32.0;

      for (int var17 = 0; var17 < 10; var17++) {
         double[] var18 = new double[3];
         var18[var8] = var11;
         if (var17 < 9) {
            var18[var9] = var17 % 3 - 1;
            var18[var10] = var17 / 3 - 1;
         } else {
            double var19 = Math.max(var11 * var7[var8], 1.0E-9);
            var18[var9] = Math.clamp(var7[var9] / var19, -1.0, 1.0);
            var18[var10] = Math.clamp(var7[var10] / var19, -1.0, 1.0);
         }

         double var23 = Math.sqrt(var18[0] * var18[0] + var18[1] * var18[1] + var18[2] * var18[2]);
         double var21 = var13 * (Math.abs(var18[0]) + Math.abs(var18[1]) + Math.abs(var18[2])) / var23 + var15;
         if ((var18[0] * var7[0] + var18[1] * var7[1] + var18[2] * var7[2]) / var23 > var21) {
            return true;
         }
      }

      return false;
   }

   public Vec3 faceDown(int var1) {
      int[] var2 = this.rotations[var1];
      return new Vec3(-var2[1], -var2[4], -var2[7]);
   }

   public int spaceHandoff(int var1, double var2, double var4, double var6, int var8, double var9) {
      if (var1 >= 0 && this.hasSpace()) {
         Vec3 var11 = this.cubeOffset(var1, var2, var4, var6);
         double var12 = Math.max(Math.abs(var11.x), Math.max(Math.abs(var11.y), Math.abs(var11.z)));
         if (var1 == SPACE) {
            if (var12 >= this.stratosphereTop() + 8.0) {
               return -1;
            }

            int var14 = var8 >= 0 ? var8 : dominantFace(var11.x, var11.y, var11.z);
            return this.storable(var14, var11, 16.0) ? var14 : -1;
         } else {
            return !(var12 > this.stratosphereTop() + 24.0 + var9) && this.storable(var1, var11, 8.0 - var9) ? -1 : SPACE;
         }
      } else {
         return -1;
      }
   }

   public int crossingTarget(int var1, int var2, double var3, double var5, double var7) {
      return this.hasSpace() && !this.storable(var2, this.cubeOffset(var1, var3, var5, var7), 8.0) ? SPACE : var2;
   }

   public double sideSpaceLevel() {
      return this.spacing / 2.0 - 8.0;
   }

   private boolean storable(int var1, Vec3 var2, double var3) {
      int[] var5 = this.rotations[var1];
      double var6 = var5[0] * var2.x + var5[3] * var2.y + var5[6] * var2.z;
      double var8 = var5[2] * var2.x + var5[5] * var2.y + var5[8] * var2.z;
      return Math.max(Math.abs(var6), Math.abs(var8)) < this.spacing / 2.0 - var3;
   }

   public static int indexOf(Direction var0) {
      for (int var1 = 0; var1 < FACES.length; var1++) {
         if (FACES[var1] == var0) {
            return var1;
         }
      }

      throw new IllegalArgumentException(var0.toString());
   }

   public int hingeDepth(int var1) {
      int var2 = this.surfaceY - var1;
      if (this.nether) {
         return var2;
      } else {
         return var2 > 32 ? var2 : 0;
      }
   }

   public boolean splitsAtEdge(BoundingBox var1, boolean var2) {
      int var3 = this.offsetX(this.faceIndexAt((var1.minX() + var1.maxX()) / 2));
      int var4 = this.hingeDepth((var1.minY() + var1.maxY()) / 2);
      int var5 = this.radius - var4;
      int var6 = var1.minX() - var3;
      int var7 = var1.maxX() - var3;
      boolean var8 = var7 > var5 || var6 < -var5;
      boolean var9 = var1.maxZ() > var5 || var1.minZ() < -var5;
      if (var8 && var9) {
         return true;
      }

      if (var4 != 0) {
         return false;
      }

      boolean var10 = var7 > var5 && var6 <= var5 || var6 < -var5 && var7 >= -var5;
      boolean var11 = var1.maxZ() > var5 && var1.minZ() <= var5 || var1.minZ() < -var5 && var1.maxZ() >= -var5;
      return (var10 || var11) && var2;
   }

   public boolean drawsBlock(int var1, int var2, int var3) {
      return this.insideWedge(var1, var2, var3) || this.inSpace(var1, var3);
   }

   public boolean insideWedge(int var1, int var2, int var3) {
      int var4 = this.wedgeFloor(var1, var3);
      return var4 != Integer.MAX_VALUE && var2 >= var4;
   }

   public int wedgeFloor(int var1, int var2) {
      if (!this.inRegion(var1, var2)) {
         return Integer.MAX_VALUE;
      }

      int var3 = this.faceIndexAt(var1);
      return this.wedgeFloor(var3, var1 - this.offsetX(var3), var2);
   }

   public int wedgeFloor(int var1, int var2, int var3) {
      int var4 = Math.abs(var2);
      int var5 = Math.abs(var3);

      return this.centerY + switch (FACES[var1].getAxis()) {
         case X -> Math.max(var4 + 1, var5);
         case Y -> Math.max(FACES[var1] == Direction.DOWN ? 1 : 0, Math.max(var4, var5));
         case Z -> Math.max(var4, var5) + 1;
         default -> throw new MatchException(null, null);
      };
   }

   public boolean ownerStorage(int var1, int var2, int var3, int[] var4) {
      if (!this.inRegion(var1, var3)) {
         return false;
      }

      this.toCube(this.faceIndexAt(var1), var1, var2, var3, var4);
      this.toStorage(this.ownerFace(var4[0], var4[1], var4[2]), var4[0], var4[1], var4[2], var4);
      return true;
   }

   public boolean spaceOwnerStorage(int var1, int var2, int var3, int[] var4) {
      if (!this.inSpace(var1, var3)) {
         return false;
      }

      this.toCube(SPACE, var1, var2, var3, var4);
      int var5 = this.ownerFace(var4[0], var4[1], var4[2]);
      this.toStorage(var5, var4[0], var4[1], var4[2], var4);
      return this.inRegion(var4[0], var4[2]) && this.faceIndexAt(var4[0]) == var5;
   }

   public @Nullable FlatLayers flat() {
      return this.flat;
   }

   public double polarScale() {
      return this.celestialWorld != null && this.celestialWorld.custom() != null ? this.celestialWorld.custom().polarScale() : 1.0;
   }

   public double terrainDistance(double var1, double var3, double var5) {
      return CubePlanetMath.roundedCubeDistance(var1, var3 / this.polarScale(), var5, this.radius, this.edgeRounding());
   }

   public double depthAt(int var1, int var2, int var3) {
      int[] var4 = new int[3];
      this.toCube(this.faceIndexAt(var1), var1, var2, var3, var4);
      return -this.terrainDistance(var4[0], var4[1] - this.centerY, var4[2]);
   }

   public int land() {
      return this.land;
   }

   public int edgeRounding() {
      return this.nether ? 2 : (this.celestialWorld == null ? CubePlanetMath.edgeRounding() : this.celestialWorld.rounding());
   }

   public boolean belowCubeSurface(int var1, int var2, int var3) {
      int[] var4 = new int[3];
      this.toCube(this.faceIndexAt(var1), var1, var2, var3, var4);
      return this.terrainDistance(var4[0], var4[1] - this.centerY, var4[2]) < 0.0;
   }

   public int seaLevelAt(int var1, int var2, int var3) {
      int var4 = this.edgeRounding();
      double var5 = this.radius - var4;
      double var7 = Math.max(Math.abs(var1 - this.offsetX(this.faceIndexAt(var1))) - var5, 0.0);
      double var9 = Math.max(Math.abs(var2) - var5, 0.0);
      double var11 = var4 + var3 - this.surfaceY;
      double var13 = var11 * var11 - var7 * var7 - var9 * var9;
      return var13 < 0.0 ? DimensionType.MIN_Y * 2 : (int)Math.ceil(this.centerY + var5 + Math.sqrt(var13));
   }

   public boolean inRoundedEdgeBand(int var1, int var2) {
      return this.nearEdge(var1, var2, this.edgeRounding());
   }

   public boolean nearEdge(int var1, int var2, int var3) {
      double var4 = this.radius - var3;
      return Math.abs(var1 - this.offsetX(this.faceIndexAt(var1))) > var4 || Math.abs(var2) > var4;
   }

   public void collectNeighborChunks(int var1, int var2, int var3, int var4, LongSet var5) {
      int var6 = this.regionAt(var1, var3);
      int var7 = var6 < 0 ? this.faceIndexAt(var1) : var6;
      int[] var8 = new int[3];
      this.toCube(var7, var1, var2, var3, var8);
      boolean var9 = var7 == SPACE;
      if (var7 != SPACE) {
         for (int var10 = 0; var10 < FACES.length; var10++) {
            if (this.sharesSeam(var7, var10) && this.edgeDistance(var10, var8) < 96) {
               var9 = true;
               break;
            }
         }
      }

      this.collectAround(var9 ? SPACE : var7, var8, var4, var5);
      if (this.gridId().equals(EndPlanet.ID) && this.cubeOffset(var7, var1, var2, var3).lengthSqr() < 36864.0) {
         int var19 = Math.floorDiv(this.offsetX(0), 16);

         for (int var11 = -6; var11 <= 6; var11++) {
            for (int var12 = -6; var12 <= 6; var12++) {
               int var13 = Math.max(0, Math.abs(var11 * 16 + 8) - 8);
               int var14 = Math.max(0, Math.abs(var12 * 16 + 8) - 8);
               int var15 = Math.abs(var11 * 16 + 8) + 8;
               int var16 = Math.abs(var12 * 16 + 8) + 8;
               byte var17 = 88;
               boolean var18 = var13 * var13 + var14 * var14 <= (var17 + 3) * (var17 + 3) && var15 * var15 + var16 * var16 >= (var17 - 3) * (var17 - 3);
               if (var18 || var13 <= 84 && var14 <= 56) {
                  var5.add(ChunkPos.asLong(var19 + var11, var12));
               }
            }
         }
      }

      if (var7 != SPACE) {
         if (this.hasSpace()) {
            this.collectSpace(var7, var8, Math.min(var4, 6), var5);
         }
      }
   }

   private int edgeDistance(int var1, int[] var2) {
      Direction var3 = FACES[var1];
      return this.radius - (var3.getStepX() * var2[0] + var3.getStepY() * (var2[1] - this.centerY) + var3.getStepZ() * var2[2]);
   }

   private void collectSpace(int var1, int[] var2, int var3, LongSet var4) {
      int var5 = var3 * 16;
      Vec3 var6 = new Vec3(var2[0], var2[1] - this.centerY, var2[2]);
      double var7 = Math.max(Math.abs(var6.x), Math.max(Math.abs(var6.y), Math.abs(var6.z)));
      if (!(var7 + var5 < this.stratosphereTop()) || !this.storable(var1, var6, var5 + 8.0)) {
         int var9 = var2[0] + this.offsetX(SPACE);
         int var10 = var2[2] + this.offsetZ(SPACE);

         for (int var11 = Math.floorDiv(var9 - var5, 16); var11 <= Math.floorDiv(var9 + var5, 16); var11++) {
            for (int var12 = Math.floorDiv(var10 - var5, 16); var12 <= Math.floorDiv(var10 + var5, 16); var12++) {
               long var13 = Math.max(0, Math.abs(var9 - (var11 * 16 + 8)) - 8);
               long var15 = Math.max(0, Math.abs(var10 - (var12 * 16 + 8)) - 8);
               if (var13 * var13 + var15 * var15 <= (long)var5 * var5) {
                  var4.add(ChunkPos.asLong(var11, var12));
               }
            }
         }
      }
   }

   private void collectAround(int var1, int[] var2, int var3, LongSet var4) {
      int[] var5 = new int[3];
      int var6 = var3 * 16;
      int var7 = this.surfaceY + this.openHeight;
      int var8 = this.spacing / 2;

      for (int var9 = 0; var9 < FACES.length; var9++) {
         if (var1 == SPACE || var9 != var1) {
            this.toStorage(var9, var2[0], var2[1], var2[2], var5);
            int var10 = this.offsetX(var9);
            int var11 = Math.floorDiv(Math.max(var5[0] - var6, var10 - var8), 16);
            int var12 = Math.floorDiv(Math.min(var5[0] + var6, var10 + var8 - 1), 16);
            int var13 = Math.floorDiv(Math.max(var5[2] - var6, -var8), 16);
            int var14 = Math.floorDiv(Math.min(var5[2] + var6, var8 - 1), 16);

            for (int var15 = var11; var15 <= var12; var15++) {
               for (int var16 = var13; var16 <= var14; var16++) {
                  int var17 = var15 * 16 + 8;
                  int var18 = var16 * 16 + 8;
                  long var19 = Math.max(0, Math.abs(var5[0] - var17) - 8);
                  long var21 = Math.max(0, Math.abs(var5[2] - var18) - 8);
                  int var23 = this.centerY + Math.max(Math.abs(var17 - var10), Math.abs(var18)) - 8;
                  long var24 = var5[1] - Math.clamp(var5[1], var23, var7);
                  if (var19 * var19 + var24 * var24 + var21 * var21 <= (long)var6 * var6) {
                     var4.add(ChunkPos.asLong(var15, var16));
                  }
               }
            }
         }
      }
   }

   private record Scope(@Nullable SeamLayout layout) {
   }

   private record TimedPose(double ticks, double solarTicks, double solarRate, MoonOrbit.Clock clock, CelestialPose pose) {
   }
}
