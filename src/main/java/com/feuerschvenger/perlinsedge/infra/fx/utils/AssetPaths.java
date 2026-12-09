package com.feuerschvenger.perlinsedge.infra.fx.utils;

import com.feuerschvenger.perlinsedge.domain.entities.items.ItemType;
import com.feuerschvenger.perlinsedge.domain.world.model.MapType;
import com.feuerschvenger.perlinsedge.domain.world.model.ResourceType;
import com.feuerschvenger.perlinsedge.domain.world.model.TileType;

import java.util.EnumMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * Classpath locations of the art and the rules that map game types to them.
 * The layout is the one the pixel art tool writes: tiles, resources by biome, items, entities and gui.
 */
public final class AssetPaths {

    private static final String BASE = "/assets/";

    /** The biome folder that holds art shared by every map type. */
    public static final String SHARED_FOLDER = "shared";

    /** The biome folder used when a map type has no art of its own for a resource. */
    public static final String DEFAULT_FOLDER = "default";

    /** The sheet with the player frames. */
    public static final String PLAYER_SHEET = BASE + "entities/player.png";

    /** The folder of the sheets and strips of the creatures and the player. */
    private static final String ENTITIES = BASE + "entities/";

    /** The strip with the slime frames. */
    public static final String SLIME_STRIP = ENTITIES + "slime-1.png";

    /** The strip with the frames of the arrow, one for each direction it can point in. */
    public static final String ARROW_STRIP = ENTITIES + "arrow.png";

    /** The full heart icon. */
    public static final String HEART_FULL = BASE + "gui/heart-full.png";

    /** The half heart icon. */
    public static final String HEART_HALF = BASE + "gui/heart-half.png";

    /** The empty heart icon. */
    public static final String HEART_EMPTY = BASE + "gui/heart-empty.png";

    /** The folder of the in-game captures the menus show. */
    public static final String CAPTURES = BASE + "gui/captures/";

    /** The art of the one translucent sheet every water tile is covered with. */
    public static final String WATER_SHEET = "sheet";

    /** The art of the stony ground of the rocky zones. */
    public static final String ROCKY_GROUND_ART = "rocky-ground";

    /** The grassy land types, which look wrong on a map whose ground is sand or snow. */
    private static final List<TileType> GRASSY = List.of(
            TileType.GRASS, TileType.FOREST, TileType.SAVANNA, TileType.ROCKY_GROUND, TileType.SWAMP);

    /** The tile art a map type draws in place of the shared art of a tile type. */
    private static final Map<MapType, Map<TileType, String>> BIOME_TILE_ART = Map.of(
            MapType.DESERT, overrides("dune"),
            MapType.TUNDRA, overrides("snow"));

    /** The art of every tile type on a map that has no art of its own for it, one entry for each type. */
    private static final Map<TileType, String> TILE_ART = tileArtTable();

    /** Not instantiable: the class only holds paths and rules. */
    private AssetPaths() {}

    /** Builds the table of the shared art, and fails at once when a tile type has none. */
    private static Map<TileType, String> tileArtTable() {
        final Map<TileType, String> table = new EnumMap<>(TileType.class);
        table.put(TileType.GRASS, "grass");
        table.put(TileType.FOREST, "forest");
        table.put(TileType.SAVANNA, "savanna");
        table.put(TileType.ROCKY_GROUND, ROCKY_GROUND_ART);
        table.put(TileType.SAND, "sand");
        table.put(TileType.BEACH, "sand");
        table.put(TileType.SHALLOW_WATER, "bed");
        table.put(TileType.RIVER, "bed");
        table.put(TileType.COAST, "bed");
        table.put(TileType.DEEP_WATER, "bed-deep");
        table.put(TileType.MOUNTAIN, "mountain");
        table.put(TileType.SNOW, "snow");
        table.put(TileType.ICE, "ice");
        table.put(TileType.SWAMP, "swamp");
        for (TileType type : TileType.values()) {
            if (!table.containsKey(type)) {
                throw new IllegalStateException("No tile art for " + type);
            }
        }
        return Map.copyOf(table);
    }

    /** Maps every grassy land type to one art, for a biome whose ground is not grass. */
    private static Map<TileType, String> overrides(String art) {
        final Map<TileType, String> map = new EnumMap<>(TileType.class);
        for (TileType type : GRASSY) {
            map.put(type, art);
        }
        return Map.copyOf(map);
    }

    /**
     * Returns the classpath location of a file of the entities folder.
     *
     * @param file the file name, for example {@code rabbit.png}
     * @return the location
     */
    public static String entitySheet(String file) {
        return ENTITIES + file;
    }

    /**
     * Returns the art name of a tile type.
     *
     * @param type the tile type
     * @return the name, for example grass; water types answer the sunk sand block under their water, fogged more for deep water
     */
    public static String tileArt(TileType type) {
        return TILE_ART.get(type);
    }

    /**
     * Returns the art name of a tile type on a map type.
     * Some biomes draw their grassy land in the ground of the biome: sand dunes in the desert and snow in the tundra.
     * The overrides are data in {@link #BIOME_TILE_ART}, so a biome needs no code to change what a type looks like.
     *
     * @param mapType the map type, or null for the art every map shares
     * @param type    the tile type
     * @return the art name
     */
    public static String tileArt(MapType mapType, TileType type) {
        final Map<TileType, String> overrides = mapType == null ? null : BIOME_TILE_ART.get(mapType);
        final String override = overrides == null ? null : overrides.get(type);
        return override != null ? override : tileArt(type);
    }

    /**
     * Returns every tile art name a map type or the shared rules can draw, for the loader.
     *
     * @return the distinct names
     */
    public static Set<String> allTileArts() {
        final Set<String> arts = new LinkedHashSet<>();
        for (TileType type : TileType.values()) {
            arts.add(tileArt(type));
        }
        for (Map<TileType, String> overrides : BIOME_TILE_ART.values()) {
            arts.addAll(overrides.values());
        }
        return arts;
    }

    /**
     * Returns the name of the translucent water layer drawn over the sand bed of a water tile.
     * Every water type shares one sheet, the depth shows in the bed.
     *
     * @param type the tile type
     * @return {@link #WATER_SHEET}, or null when the type is not water
     */
    public static String waterArt(TileType type) {
        return type.isWater() ? WATER_SHEET : null;
    }

    /**
     * Returns the path of the face strip of a tile art, the part of its side faces below the face of the tile sprite.
     *
     * @param art the art name from {@link #tileArt}
     * @return the classpath location
     */
    public static String faceStrip(String art) {
        return BASE + "faces/" + art + ".png";
    }

    /**
     * Returns the path of a translucent water layer.
     *
     * @param art the water art name from {@link #waterArt}
     * @return the classpath location
     */
    public static String waterTop(String art) {
        return BASE + "water/" + art + ".png";
    }

    /**
     * Returns the path of one shimmer line sprite.
     *
     * @param line the zero-based line index, below {@link WaterShimmer#MAX_LINES}
     * @return the classpath location
     */
    public static String shimmer(int line) {
        return BASE + "water/shimmer-" + (line + 1) + ".png";
    }

    /**
     * Returns the path of one variant of a tile art.
     *
     * @param art     the art name from {@link #tileArt}
     * @param variant the one-based variant number
     * @return the classpath location
     */
    public static String tile(String art, int variant) {
        return BASE + "tiles/" + art + "-" + variant + ".png";
    }

    /**
     * Returns the path of a decal sprite.
     *
     * @param name the decal name, for example tuft-1
     * @return the classpath location
     */
    public static String decal(String name) {
        return BASE + "decals/" + name + ".png";
    }

    /**
     * Returns the path of an item icon.
     *
     * @param type the item type
     * @return the classpath location
     */
    public static String item(ItemType type) {
        return BASE + "items/" + type.getSpritePath() + ".png";
    }

    /**
     * Returns the folder with the resource art of a map type.
     *
     * @param mapType the map type
     * @return the folder name under resources
     */
    public static String biomeFolder(MapType mapType) {
        return switch (mapType) {
            case DENSE_FOREST -> "dense_forest";
            case SWAMP -> "swamp";
            case DESERT -> "desert";
            case TUNDRA -> "tundra";
            case MEDITERRANEAN -> "mediterranean";
            case ISLANDS, RIVERS, MOUNTAINOUS -> DEFAULT_FOLDER;
        };
    }

    /**
     * Returns the art kinds that draw a resource type.
     * Every harvestable tree, bush, fern and cactus is a TREE resource.
     *
     * @param type the resource type
     * @return the kinds, the file name without its variant number
     */
    public static List<String> resourceKinds(ResourceType type) {
        return switch (type) {
            case TREE -> List.of("tree", "deadtree", "willow", "olive", "cypress", "palm", "pine", "cactus", "bush",
                    "shrub", "fern", "reed");
            case STONE -> List.of("rock");
            case CRYSTALS -> List.of("crystal");
            case IRON_ORE -> List.of("iron");
        };
    }

    /**
     * Returns the path of one variant of a resource art.
     *
     * @param folder  the biome folder
     * @param kind    the art kind from {@link #resourceKinds}
     * @param variant the one-based variant number
     * @return the classpath location
     */
    public static String resource(String folder, String kind, int variant) {
        return BASE + "resources/" + folder + "/" + kind + "-" + variant + ".png";
    }
}
