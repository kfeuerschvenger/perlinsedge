package com.feuerschvenger.perlinsedge.infra.fx.utils;

import com.feuerschvenger.perlinsedge.config.AppConfig.PlayerConfig.SpriteSheetConfig;
import com.feuerschvenger.perlinsedge.domain.entities.creatures.Facing;
import com.feuerschvenger.perlinsedge.domain.entities.creatures.Species;
import com.feuerschvenger.perlinsedge.domain.entities.items.ItemType;
import com.feuerschvenger.perlinsedge.domain.world.model.MapType;
import com.feuerschvenger.perlinsedge.domain.world.model.ResourceType;
import com.feuerschvenger.perlinsedge.domain.world.model.Tile;
import com.feuerschvenger.perlinsedge.domain.world.model.TileType;
import javafx.scene.image.Image;
import javafx.scene.image.WritableImage;
import lombok.extern.slf4j.Slf4j;

import java.io.InputStream;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.HashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;

/**
 * Loads the pixel art once and hands it out by game type.
 * Art is looked up by name under {@link AssetPaths}, and a variant number that is missing ends the list, so adding a
 * file needs no code change. Anything without art answers null and the caller draws its stand-in shape. Every missing
 * asset is logged once at load, never per frame.
 */
@Slf4j
public final class SpriteManager {
    private static final int MAX_VARIANTS = 99;

    /** Bit position of the alpha channel in a packed ARGB value. */
    private static final int ALPHA_SHIFT = 24;

    private static final List<String> RESOURCE_FOLDERS = List.of(
            AssetPaths.DEFAULT_FOLDER, "dense_forest", "swamp", "desert", "tundra", "mediterranean",
            AssetPaths.SHARED_FOLDER);

    /**
     * Metadata container for sprites including image data and vertical offset.
     */
    public static final class SpriteMetadata {
        private final Image image;
        private final double verticalOffset;
        private final int dropArtPixels;
        private final int contactArtPixels;
        private final String kind;

        /** Creates metadata for a sprite with no contact shadow, drop or kind. */
        public SpriteMetadata(Image image, double verticalOffset) {
            this(image, verticalOffset, 0, 0, null);
        }

        /**
         * Creates the metadata of a resource sprite.
         *
         * @param image            the sprite
         * @param verticalOffset   the offset of an item icon, zero for a resource
         * @param dropArtPixels    how far the sprite is drawn below the default anchor, see {@link ResourceAnchor}
         * @param contactArtPixels how far below the tile centre the lowest painted pixel lies, where the shadow is centred
         * @param kind             the art kind of the sprite, for example palm, or null for an item icon
         */
        public SpriteMetadata(Image image, double verticalOffset, int dropArtPixels, int contactArtPixels, String kind) {
            this.image = image;
            this.verticalOffset = verticalOffset;
            this.dropArtPixels = dropArtPixels;
            this.contactArtPixels = contactArtPixels;
            this.kind = kind;
        }

        /** @return the art kind of the sprite, for example palm, or null for an item icon */
        public String getKind() {
            return kind;
        }

        /** Returns the image of the sprite. */
        public Image getImage() {
            return image;
        }

        /** Returns how far the sprite is shifted down when drawn. */
        public double getVerticalOffset() {
            return verticalOffset;
        }

        /** @return how far the sprite is drawn below the default anchor, in art pixels */
        public int getDropArtPixels() {
            return dropArtPixels;
        }

        /** @return how far below the tile centre the lowest painted pixel lies, in art pixels */
        public int getContactArtPixels() {
            return contactArtPixels;
        }
    }

    // Singleton instance holder
    private static class InstanceHolder {
        private static final SpriteManager INSTANCE = new SpriteManager();
    }

    private final Map<MapType, Map<ResourceType, List<SpriteMetadata>>> resourceSprites = new EnumMap<>(MapType.class);
    private final Map<String, List<List<Image>>> entitySprites = new HashMap<>();
    private final Map<Species, List<List<Image>>> creatureFrames = new EnumMap<>(Species.class);
    private final Map<String, List<Image>> tileSprites = new HashMap<>();
    private final Map<ItemType, SpriteMetadata> itemSprites = new EnumMap<>(ItemType.class);
    private final Map<String, Image> decalSprites = new HashMap<>();
    private final Map<String, Image> waterSprites = new HashMap<>();
    private final Map<String, Image> faceStrips = new HashMap<>();
    private final TilePalette tilePalette;
    private List<Image> shimmerLines = List.of();
    private List<Image> slimeFrames = List.of();
    /** The frames of the arrow, one for each direction, or empty when its art is missing. */
    private List<Image> arrowFrames = List.of();

    /** Loads every sprite the game uses, once. */
    private SpriteManager() {
        loadTileSprites();
        loadDecalSprites();
        loadWaterSprites();
        tilePalette = TilePalette.of(tileSprites, waterSprites.get(AssetPaths.WATER_SHEET));
        loadResourceSprites();
        loadEntitySprites();
        loadCreatureSheets();
        loadArrowFrames();
        loadItemSprites();
    }

    /**
     * Retrieves the singleton instance of SpriteManager.
     *
     * @return The single instance of SpriteManager
     */
    public static SpriteManager getInstance() {
        return InstanceHolder.INSTANCE;
    }

    // ==================================================================
    //  LOADING
    // ==================================================================

    /** Loads the block variants and the face strip of every tile art, skipping the arts that have no files. */
    private void loadTileSprites() {
        for (String art : AssetPaths.allTileArts()) {
            List<Image> variants = loadTileVariants(art);
            if (variants.isEmpty()) {
                log.info("No tile art {}, the procedural tile is drawn", art);
            } else {
                tileSprites.put(art, variants);
            }
            final var strip = loadImage(AssetPaths.faceStrip(art));
            if (strip != null) {
                faceStrips.put(art, strip);
            }
        }
    }

    /** Loads the ground decal sprites and logs the names that have no art. */
    private void loadDecalSprites() {
        List<String> missing = new ArrayList<>();
        for (String name : GroundDecals.ALL) {
            final var image = loadImage(AssetPaths.decal(name));
            if (image == null) {
                missing.add(name);
            } else {
                decalSprites.put(name, image);
            }
        }
        if (!missing.isEmpty()) {
            log.info("No decal art for {}, those decals are skipped", missing);
        }
    }

    /** Loads the translucent water sheets and the shimmer lines, leaving the shimmer empty when a line is missing. */
    private void loadWaterSprites() {
        Set<String> arts = new LinkedHashSet<>();
        for (TileType type : TileType.values()) {
            String art = AssetPaths.waterArt(type);
            if (art != null) {
                arts.add(art);
            }
        }
        for (String art : arts) {
            final var image = loadImage(AssetPaths.waterTop(art));
            if (image == null) {
                log.info("No water art {}, those tiles are drawn without water", art);
            } else {
                waterSprites.put(art, image);
            }
        }
        List<Image> lines = new ArrayList<>();
        for (var line = 0; line < WaterShimmer.MAX_LINES; line++) {
            final var image = loadImage(AssetPaths.shimmer(line));
            if (image == null) {
                log.info("No shimmer art for line {}, the water is drawn without highlights", line);
                return;
            }
            lines.add(image);
        }
        shimmerLines = List.copyOf(lines);
    }

    /** Loads the numbered variants of a tile art until a number is missing. */
    private List<Image> loadTileVariants(String art) {
        List<Image> variants = new ArrayList<>();
        for (var variant = 1; variant <= MAX_VARIANTS; variant++) {
            final var image = loadImage(AssetPaths.tile(art, variant));
            if (image == null) {
                break;
            }
            variants.add(image);
        }
        return variants;
    }

    /**
     * Loads the resource art of every biome folder, then resolves for each map type the list its resources draw from:
     * the biome folder first, then the default folder, then the shared one.
     */
    private void loadResourceSprites() {
        Map<String, Map<ResourceType, List<SpriteMetadata>>> byFolder = new HashMap<>();
        for (String folder : RESOURCE_FOLDERS) {
            Map<ResourceType, List<SpriteMetadata>> perType = new EnumMap<>(ResourceType.class);
            for (ResourceType type : ResourceType.values()) {
                perType.put(type, loadResourceVariants(folder, type));
            }
            byFolder.put(folder, perType);
        }

        List<String> withoutArt = new ArrayList<>();
        for (MapType mapType : MapType.values()) {
            String biome = AssetPaths.biomeFolder(mapType);
            Map<ResourceType, List<SpriteMetadata>> resolved = new EnumMap<>(ResourceType.class);
            for (ResourceType type : ResourceType.values()) {
                List<SpriteMetadata> list = firstNotEmpty(
                        byFolder.get(biome).get(type),
                        byFolder.get(AssetPaths.DEFAULT_FOLDER).get(type),
                        byFolder.get(AssetPaths.SHARED_FOLDER).get(type));
                resolved.put(type, list);
                if (list.isEmpty()) {
                    withoutArt.add(mapType + "/" + type);
                }
            }
            resourceSprites.put(mapType, resolved);
        }
        if (!withoutArt.isEmpty()) {
            log.info("No resource art for {}, stand-in shapes are drawn", withoutArt);
        }
    }

    /** Returns the first list that holds a sprite, or an empty list when every candidate is empty. */
    @SafeVarargs
    private static List<SpriteMetadata> firstNotEmpty(List<SpriteMetadata>... candidates) {
        for (List<SpriteMetadata> candidate : candidates) {
            if (!candidate.isEmpty()) {
                return candidate;
            }
        }
        return List.of();
    }

    /** Loads every kind of a resource type from one biome folder, numbered variants of each until a number is missing. */
    private List<SpriteMetadata> loadResourceVariants(String folder, ResourceType type) {
        List<SpriteMetadata> variants = new ArrayList<>();
        for (String kind : AssetPaths.resourceKinds(type)) {
            for (var variant = 1; variant <= MAX_VARIANTS; variant++) {
                final var image = loadImage(AssetPaths.resource(folder, kind, variant));
                if (image == null) {
                    break;
                }
                variants.add(new SpriteMetadata(image, 0.0,
                        ResourceAnchor.dropArtPixels(kind, bottomPadding(image)), ResourceAnchor.contactArtPixels(kind), kind));
            }
        }
        return variants;
    }

    /** Counts the rows under the lowest painted pixel of an image, a pixel being painted as a {@link Silhouette} counts it. */
    private static int bottomPadding(Image image) {
        final var reader = image.getPixelReader();
        final int width = (int) image.getWidth();
        return ResourceAnchor.bottomPadding((int) image.getHeight(), (int row) -> {
            for (var x = 0; x < width; x++) {
                if ((reader.getArgb(x, row) >>> ALPHA_SHIFT) >= Silhouette.PAINTED_ALPHA) {
                    return false;
                }
            }
            return true;
        });
    }

    /** Loads the player sheet frames and the slime strip frames, each left empty when its art is missing. */
    private void loadEntitySprites() {
        final var sheet = loadImage(SpriteSheetConfig.PATH);
        if (sheet == null) {
            log.info("No player sheet at {}, the stand-in circle is drawn", SpriteSheetConfig.PATH);
        } else if (sheet.getWidth() < SpriteSheetConfig.START_X + SpriteSheetConfig.COLUMNS * SpriteSheetConfig.COLUMN_OFFSET
                || sheet.getHeight() < SpriteSheetConfig.rowY(SpriteSheetConfig.ROWS - 1) + SpriteSheetConfig.SPRITE_HEIGHT) {
            log.warn("Player sheet {} is {}x{}, too small for {} columns by {} rows, the stand-in circle is drawn",
                    SpriteSheetConfig.PATH, sheet.getWidth(), sheet.getHeight(), SpriteSheetConfig.COLUMNS,
                    SpriteSheetConfig.ROWS);
        } else {
            entitySprites.put("player", extractSpritesheetFrames(sheet));
        }

        final var strip = loadImage(AssetPaths.SLIME_STRIP);
        if (strip == null) {
            log.info("No slime strip at {}, the stand-in oval is drawn", AssetPaths.SLIME_STRIP);
            return;
        }
        int frameWidth = (int) (strip.getWidth() / SpriteLayout.SLIME_FRAMES);
        List<Image> frames = new ArrayList<>();
        for (var i = 0; i < SpriteLayout.SLIME_FRAMES; i++) {
            frames.add(new WritableImage(strip.getPixelReader(), i * frameWidth, 0, frameWidth, (int) strip.getHeight()));
        }
        slimeFrames = List.copyOf(frames);
    }

    /**
     * Loads the frames of every creature sheet, leaving out a species whose art is missing or not a whole sheet. Such
     * a species is drawn as a circle in the colour its sheet gives it, see {@link CreatureSheet#fallbackColor()}.
     */
    private void loadCreatureSheets() {
        for (CreatureSheet sheet : CreatureSheet.values()) {
            final String path = AssetPaths.entitySheet(sheet.file());
            final var image = loadImage(path);
            if (image == null) {
                log.warn("No creature sheet at {}, the circle of {} is drawn", path, sheet.species());
                continue;
            }
            final var frames = CreatureFrames.slice(image, sheet.poses());
            if (frames.isEmpty()) {
                log.warn("Creature sheet {} is {}x{}, which does not fit {} poses, the stand-in circle is drawn",
                        path, image.getWidth(), image.getHeight(), sheet.poses());
            } else {
                creatureFrames.put(sheet.species(), frames);
            }
        }
    }

    /** Loads the strip of the arrow, leaving the frames empty when it is missing or not 8 cells of 16x16. */
    private void loadArrowFrames() {
        final var strip = loadImage(AssetPaths.ARROW_STRIP);
        if (strip == null) {
            log.warn("No arrow strip at {}, arrows are drawn as dots", AssetPaths.ARROW_STRIP);
            return;
        }
        arrowFrames = ProjectileFrames.slice(strip);
        if (arrowFrames.isEmpty()) {
            log.warn("Arrow strip {} is {}x{}, not {} frames of {}x{}, arrows are drawn as dots",
                    AssetPaths.ARROW_STRIP, strip.getWidth(), strip.getHeight(), ProjectileFrames.DIRECTIONS,
                    ProjectileFrames.CELL, ProjectileFrames.CELL);
        }
    }

    /** Loads the icon of every item type, keeping an entry without image for the types that have no art. */
    private void loadItemSprites() {
        List<String> missing = new ArrayList<>();
        for (ItemType type : ItemType.values()) {
            String path = AssetPaths.item(type);
            final var image = loadImage(path);
            itemSprites.put(type, new SpriteMetadata(image, 0.0));
            if (image == null) {
                missing.add(type.name());
            }
        }
        if (!missing.isEmpty()) {
            // Every item type has a drawn icon, so a missing file means the assets were not generated
            log.warn("{} item icons have no art, stand-in shapes are drawn", missing.size());
            log.debug("Items without art: {}", missing);
        }
    }

    // ==================================================================
    //  PUBLIC ACCESS METHODS
    // ==================================================================

    /**
     * Retrieves the tile sprite for a tile of a map type, choosing the variant from the patch of ground of the tile, so
     * neighbouring tiles share a variant and the variants form large patches.
     * The map type picks the biome art, for example dunes for grassy land in the desert.
     *
     * @param mapType the map type, or null for the art every map shares
     * @param tile    the tile
     * @return the sprite, or null when the type has no art
     */
    public Image getTileSprite(MapType mapType, Tile tile) {
        List<Image> variants = tileSprites.get(AssetPaths.tileArt(mapType, tile.getType()));
        if (variants == null) {
            return null;
        }
        return variants.get(SpriteVariants.forPatch(tile.getPatch(), variants.size()));
    }

    /**
     * Retrieves the colours the minimap draws tiles in, which are the average colours of the tile sprites.
     *
     * @return the palette, computed once when the art was loaded
     */
    public TilePalette getTilePalette() {
        return tilePalette;
    }

    /**
     * Retrieves a decal sprite.
     *
     * @param name the decal name, see {@link GroundDecals}
     * @return the sprite, or null when the name is null or has no art
     */
    public Image getDecalSprite(String name) {
        return name == null ? null : decalSprites.get(name);
    }

    /**
     * Retrieves the face strip of a tile art: the part of its side faces that a lower neighbour exposes below the
     * face of the tile sprite.
     *
     * @param art the tile art name, see {@link AssetPaths#tileArt}
     * @return the strip, or null when the name is null or has no strip
     */
    public Image getFaceStrip(String art) {
        return art == null ? null : faceStrips.get(art);
    }

    /**
     * Retrieves a translucent water layer.
     *
     * @param art the water art name, see {@link AssetPaths#waterArt}
     * @return the top diamond to draw over the bed, or null when the name is null or has no art
     */
    public Image getWaterSprite(String art) {
        return art == null ? null : waterSprites.get(art);
    }

    /**
     * Retrieves the sprite of one shimmer line.
     *
     * @param line the line index, below {@link WaterShimmer#MAX_LINES}
     * @return the sprite, or null when there is no shimmer art
     */
    public Image getShimmerSprite(int line) {
        return line >= 0 && line < shimmerLines.size() ? shimmerLines.get(line) : null;
    }

    /**
     * Retrieves a resource sprite.
     *
     * @param mapType Current map type
     * @param resourceType Resource type
     * @param x Tile column of the resource
     * @param y Tile row of the resource
     * @param worldSeed Seed of the world, which with the coordinates fixes the variant
     * @return Sprite metadata or null if not found
     */
    public SpriteMetadata getResourceSprite(MapType mapType, ResourceType resourceType, int x, int y, long worldSeed) {
        return getResourceSprite(mapType, resourceType, x, y, worldSeed, null);
    }

    /**
     * Retrieves a resource sprite of a preferred art kind, for example a palm for a tree near water in the desert.
     * The variant among the sprites of that kind is chosen like any other, from the coordinates and the world seed.
     *
     * @param mapType Current map type
     * @param resourceType Resource type
     * @param x Tile column of the resource
     * @param y Tile row of the resource
     * @param worldSeed Seed of the world, which with the coordinates fixes the variant
     * @param preferredKind the art kind to draw, or null for any kind of the resource; a kind the biome has no art for is ignored
     * @return Sprite metadata or null if not found
     */
    public SpriteMetadata getResourceSprite(MapType mapType, ResourceType resourceType, int x, int y, long worldSeed,
                                            String preferredKind) {
        Map<ResourceType, List<SpriteMetadata>> mapSprites = resourceSprites.get(mapType);
        if (mapSprites == null) {
            return null;
        }
        List<SpriteMetadata> variants = mapSprites.get(resourceType);
        if (variants == null || variants.isEmpty()) {
            return null;
        }
        final SpriteMetadata preferred = preferredKind == null ? null
                : pickOfKind(variants, preferredKind, worldSeed, x, y);
        return preferred != null ? preferred : variants.get(SpriteVariants.forResource(worldSeed, x, y, variants.size()));
    }

    /**
     * Picks a variant among the sprites of one art kind, chosen from the coordinates and the world seed.
     * The lists are a handful of sprites, so counting and picking inside them allocates nothing.
     *
     * @return the variant, or null when none of the sprites is of that kind
     */
    private static SpriteMetadata pickOfKind(List<SpriteMetadata> variants, String kind, long worldSeed, int x, int y) {
        var matching = 0;
        for (int i = 0, count = variants.size(); i < count; i++) {
            if (kind.equals(variants.get(i).getKind())) {
                matching++;
            }
        }
        if (matching == 0) {
            return null;
        }
        int pick = SpriteVariants.forResource(worldSeed, x, y, matching);
        for (int i = 0, count = variants.size(); i < count; i++) {
            if (kind.equals(variants.get(i).getKind())) {
                if (pick == 0) {
                    return variants.get(i);
                }
                pick--;
            }
        }
        return null;
    }

    /**
     * Retrieves an entity sprite frame.
     *
     * @param entityKey Entity identifier ("player")
     * @param row Animation row (walk a, idle, walk b)
     * @param col Sheet column, see {@link SpriteLayout#playerColumn}
     * @return Requested sprite frame, or null when the entity has no art
     */
    public Image getEntitySprite(String entityKey, int row, int col) {
        List<List<Image>> frames = entitySprites.get(entityKey);
        if (frames == null || row < 0 || row >= frames.size()) {
            return null;
        }
        List<Image> rowFrames = frames.get(row);
        return (col >= 0 && col < rowFrames.size()) ? rowFrames.get(col) : null;
    }

    /**
     * Retrieves the frame of a creature in a pose and facing.
     *
     * @param species the species
     * @param row     the pose row, see {@link CreatureSheet#row}
     * @param facing  the way the creature looks on screen
     * @return the frame, or null when the species has no sheet
     */
    public Image getCreatureFrame(Species species, int row, Facing facing) {
        final var frames = creatureFrames.get(species);
        if (frames == null || row < 0 || row >= frames.size()) {
            return null;
        }
        return frames.get(row).get(facing.ordinal());
    }

    /**
     * Retrieves the frame of an arrow that points one way.
     *
     * @param direction the index of the direction, see {@link ProjectileFrames#frameOf}
     * @return the frame, or empty when there is no arrow art for that direction
     */
    public Optional<Image> getArrowFrame(int direction) {
        return direction >= 0 && direction < arrowFrames.size()
                ? Optional.of(arrowFrames.get(direction))
                : Optional.empty();
    }

    /**
     * Retrieves one frame of the slime strip.
     *
     * @param frame the frame, see {@link SpriteLayout#slimeFrame}
     * @return the frame, or null when there is no slime art
     */
    public Image getSlimeFrame(int frame) {
        return (frame >= 0 && frame < slimeFrames.size()) ? slimeFrames.get(frame) : null;
    }

    /**
     * Retrieves sprite metadata for an item type.
     *
     * @param itemType The type of item
     * @return SpriteMetadata with image and offset, the image is null when the item has no art
     */
    public SpriteMetadata getItemSprite(ItemType itemType) {
        return itemSprites.getOrDefault(itemType, new SpriteMetadata(null, 0));
    }

    // ==================================================================
    //  SPRITE LOADING HELPERS
    // ==================================================================

    /** Cuts a spritesheet into its frames, one list per row. */
    private static List<List<Image>> extractSpritesheetFrames(Image sheet) {
        List<List<Image>> frames = new ArrayList<>();
        final var reader = sheet.getPixelReader();

        for (var row = 0; row < SpriteSheetConfig.ROWS; row++) {
            int y = SpriteSheetConfig.rowY(row);
            List<Image> rowFrames = new ArrayList<>();
            for (var col = 0; col < SpriteSheetConfig.COLUMNS; col++) {
                int x = SpriteSheetConfig.START_X + (col * SpriteSheetConfig.COLUMN_OFFSET);
                rowFrames.add(new WritableImage(reader, x, y, SpriteSheetConfig.SPRITE_WIDTH,
                        SpriteSheetConfig.SPRITE_HEIGHT));
            }
            frames.add(rowFrames);
        }
        return frames;
    }

    /**
     * Loads an image from the classpath.
     *
     * @return the image, or null when the resource does not exist or cannot be decoded
     */
    private Image loadImage(String path) {
        try (InputStream is = getClass().getResourceAsStream(path)) {
            if (is == null) {
                log.debug("Asset not found: {}", path);
                return null;
            }
            final var image = new Image(is);
            if (image.isError()) {
                log.warn("Asset could not be decoded: {}", path, image.getException());
                return null;
            }
            return image;
        } catch (Exception e) {
            log.warn("Error loading asset {}", path, e);
            return null;
        }
    }

}
