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
    /** Every tile the player can walk on: the monsters, which do not care about the terrain. */
    ANYWHERE {
        @Override
        public boolean accepts(TileMap map, int x, int y) {
            final Tile tile = map.getTile(x, y);
            return tile != null && tile.isWalkable();
        }
    },
    /** Walkable land except the beach and the ice: the rabbit. */
    OPEN_LAND {
        @Override
        public boolean accepts(TileMap map, int x, int y) {
            final Tile tile = map.getTile(x, y);
            return tile != null && tile.isWalkable() && !OPEN_LAND_EXCLUDED.contains(tile.getType());
        }
    },
    /** Ground with grass, trees, snow, swamp or stone under it: the boar. */
    WOODLAND {
        @Override
        public boolean accepts(TileMap map, int x, int y) {
            final Tile tile = map.getTile(x, y);
            return tile != null && tile.isWalkable() && WOODLAND_TERRAIN.contains(tile.getType());
        }
    },
    /**
     * Shallow water, rivers and coast within {@link #DUCK_SHORE_TILES} tiles of land, plus the land that touches
     * water: the duck, which swims where the player cannot follow on foot.
     */
    WATERSIDE {
        @Override
        public boolean accepts(TileMap map, int x, int y) {
            final Tile tile = map.getTile(x, y);
            if (tile == null || isBlocked(tile)) {
                return false;
            }
            if (DUCK_WATER.contains(tile.getType())) {
                return anyWithin(map, x, y, DUCK_SHORE_TILES, TileType::isLand);
            }
            return tile.getType().isLand() && tile.isWalkable()
                    && anyWithin(map, x, y, ADJACENT_TILES, TileType::isWater);
        }
    },
    /**
     * Swamp, and land and shallow water within one tile of water: the frog, which is always near water.
     */
    WETLAND {
        @Override
        public boolean accepts(TileMap map, int x, int y) {
            final Tile tile = map.getTile(x, y);
            if (tile == null || isBlocked(tile)) {
                return false;
            }
            final TileType type = tile.getType();
            if (type == TileType.SWAMP) {
                return true;
            }
            final boolean standable = type == TileType.SHALLOW_WATER || (type.isLand() && tile.isWalkable());
            return standable && anyWithin(map, x, y, ADJACENT_TILES, TileType::isWater);
        }
    };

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
     * Tells whether a resource or a solid building takes the tile, which no habitat accepts.
     *
     * @param tile the tile to look at
     * @return true when something stands on the tile that a creature cannot share
     */
    private static boolean isBlocked(Tile tile) {
        return tile.hasResource() || (tile.hasBuilding() && tile.getBuilding().isSolid());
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
                final Tile tile = map.getTile(tx, ty);
                if (tile != null && kind.test(tile.getType())) {
                    return true;
                }
            }
        }
        return false;
    }
}
