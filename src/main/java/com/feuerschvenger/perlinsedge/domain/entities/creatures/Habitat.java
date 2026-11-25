package com.feuerschvenger.perlinsedge.domain.entities.creatures;

import com.feuerschvenger.perlinsedge.domain.world.model.Tile;
import com.feuerschvenger.perlinsedge.domain.world.model.TileMap;
import com.feuerschvenger.perlinsedge.domain.world.model.TileType;

import java.util.EnumSet;
import java.util.Set;
import java.util.function.Predicate;

/**
 * Where a species may live: the mask of tiles it spawns on and walks on, which is wider than what the player can walk
 * on for the species that live on water. Every habitat refuses a tile that holds a resource or a solid building, so no
 * creature stands inside a tree or a wall. Asking a habitat reads the map and allocates nothing.
 */
public enum Habitat {
    /** Every free tile the player can walk on, a bridge excepted: the monsters, which do not care about the terrain. */
    ANYWHERE {
        /**
         * Accepts a free, walkable tile.
         *
         * @param map the map to read
         * @param x   tile column
         * @param y   tile row
         * @return true when the tile is walkable and holds no resource, building or floor
         */
        @Override
        public boolean accepts(TileMap map, int x, int y) {
            final var tile = map.getTile(x, y);
            return tile != null && !isBlocked(tile) && tile.isWalkable();
        }
    },
    /** Walkable land except the beach and the ice: the rabbit. */
    OPEN_LAND {
        /**
         * Accepts a free, walkable tile that is not beach or ice.
         *
         * @param map the map to read
         * @param x   tile column
         * @param y   tile row
         * @return true when the tile belongs to open land
         */
        @Override
        public boolean accepts(TileMap map, int x, int y) {
            final var tile = map.getTile(x, y);
            return tile != null && !isBlocked(tile) && tile.isWalkable()
                    && !OPEN_LAND_EXCLUDED.contains(tile.getType());
        }
    },
    /** Ground with grass, trees, snow, swamp or stone under it: the boar. */
    WOODLAND {
        /**
         * Accepts a free, walkable tile of a woodland terrain.
         *
         * @param map the map to read
         * @param x   tile column
         * @param y   tile row
         * @return true when the tile belongs to the woodland
         */
        @Override
        public boolean accepts(TileMap map, int x, int y) {
            final var tile = map.getTile(x, y);
            return tile != null && !isBlocked(tile) && tile.isWalkable()
                    && WOODLAND_TERRAIN.contains(tile.getType());
        }
    },
    /**
     * Shallow water, rivers and coast within {@link #DUCK_SHORE_TILES} tiles of land, plus the land that touches
     * water: the duck, which swims where the player cannot follow on foot.
     */
    WATERSIDE {
        /**
         * Accepts water near land and land that touches water, when nothing stands on the tile.
         *
         * @param map the map to read
         * @param x   tile column
         * @param y   tile row
         * @return true when the tile belongs to the waterside
         */
        @Override
        public boolean accepts(TileMap map, int x, int y) {
            final var tile = map.getTile(x, y);
            if (tile == null || isBlocked(tile)) {
                return false;
            }
            if (DUCK_WATER.contains(tile.getType())) {
                return anyWithin(map, x, y, DUCK_SHORE_TILES, TileType::isLand);
            }
            return tile.getType().isLand() && tile.isWalkable()
                    && anyWithin(map, x, y, ADJACENT_TILES, TileType::isWater);
        }

        /**
         * A duck flees onto the water, where the player cannot follow on foot.
         *
         * @param map the map to read
         * @param x   tile column
         * @param y   tile row
         * @return the higher preference for a water tile, the lower one for land
         */
        @Override
        public int fleePreference(TileMap map, int x, int y) {
            final var tile = map.getTile(x, y);
            return tile != null && tile.getType().isWater() ? PREFERRED_FLEE_TILE : NO_FLEE_PREFERENCE;
        }
    },
    /**
     * Swamp, and land and shallow water within one tile of water: the frog, which is always near water.
     */
    WETLAND {
        /**
         * Accepts swamp, and land and shallow water next to water, when nothing stands on the tile.
         *
         * @param map the map to read
         * @param x   tile column
         * @param y   tile row
         * @return true when the tile belongs to the wetland
         */
        @Override
        public boolean accepts(TileMap map, int x, int y) {
            final var tile = map.getTile(x, y);
            if (tile == null || isBlocked(tile)) {
                return false;
            }
            final var type = tile.getType();
            if (type == TileType.SWAMP) {
                return true;
            }
            final boolean standable = type == TileType.SHALLOW_WATER || (type.isLand() && tile.isWalkable());
            return standable && anyWithin(map, x, y, ADJACENT_TILES, TileType::isWater);
        }
    };

    /** The flee preference of a tile the species has no wish for. */
    private static final int NO_FLEE_PREFERENCE = 0;
    /** The flee preference of a tile the species runs to before any other. */
    private static final int PREFERRED_FLEE_TILE = 1;
    /** The reach of a square that holds the tile and the eight around it. */
    private static final int ADJACENT_TILES = 1;
    /** How far from land a duck still swims, in tiles. */
    private static final int DUCK_SHORE_TILES = 2;
    private static final Set<TileType> OPEN_LAND_EXCLUDED = EnumSet.of(TileType.BEACH, TileType.ICE);
    private static final Set<TileType> WOODLAND_TERRAIN = EnumSet.of(TileType.GRASS, TileType.FOREST,
            TileType.SAVANNA, TileType.SNOW, TileType.SWAMP, TileType.ROCKY_GROUND);
    private static final Set<TileType> DUCK_WATER = EnumSet.of(TileType.SHALLOW_WATER, TileType.RIVER,
            TileType.COAST);

    /**
     * Tells whether a creature of this habitat may stand on a tile. A tile outside the map is never accepted.
     *
     * @param map the map to read
     * @param x   tile column
     * @param y   tile row
     * @return true when the tile belongs to the habitat
     */
    public abstract boolean accepts(TileMap map, int x, int y);

    /**
     * Tells whether a creature of this habitat that stands outside it may step on a tile. It may step on any tile of
     * its own habitat, and on any other tile a creature can walk on, a floor such as a bridge included, but never on a
     * resource or on a solid building. A tile outside the map is never accepted.
     *
     * @param map the map to read
     * @param x   tile column
     * @param y   tile row
     * @return true when a stranded creature may step on the tile
     */
    public final boolean acceptsWhenStranded(TileMap map, int x, int y) {
        if (accepts(map, x, y)) {
            return true;
        }
        final var tile = map.getTile(x, y);
        return tile != null && tile.isWalkable();
    }

    /**
     * Tells how much a fleeing creature of this habitat wants a tile: it picks the tiles of the highest preference
     * first and, among those, the one farthest from the threat. No habitat prefers a tile by default.
     *
     * @param map the map to read
     * @param x   tile column
     * @param y   tile row
     * @return 0 for a tile the creature has no wish for, a higher number for a tile worth running to
     */
    public int fleePreference(TileMap map, int x, int y) {
        return NO_FLEE_PREFERENCE;
    }

    /**
     * Tells whether a resource, a building or a floor takes the tile, which no habitat accepts.
     *
     * @param tile the tile to look at
     * @return true when something stands on the tile that a creature cannot share
     */
    private static boolean isBlocked(Tile tile) {
        return tile.hasResource() || tile.hasBuilding() || tile.hasFloor();
    }

    /**
     * Tells whether any tile of a square around a tile, the tile itself included, is of a kind. Tiles outside the map
     * are skipped.
     *
     * @param map    the map to read
     * @param x      tile column of the centre
     * @param y      tile row of the centre
     * @param radius how many tiles the square reaches in each direction
     * @param kind   the test for the terrain of a tile
     * @return true when one tile of the square passes the test
     */
    private static boolean anyWithin(TileMap map, int x, int y, int radius, Predicate<TileType> kind) {
        for (int ty = y - radius; ty <= y + radius; ty++) {
            for (int tx = x - radius; tx <= x + radius; tx++) {
                final var tile = map.getTile(tx, ty);
                if (tile != null && kind.test(tile.getType())) {
                    return true;
                }
            }
        }
        return false;
    }
}
