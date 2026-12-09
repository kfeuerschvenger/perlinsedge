package com.feuerschvenger.perlinsedge.tools;

import com.feuerschvenger.perlinsedge.domain.world.model.ResourceType;
import com.feuerschvenger.perlinsedge.domain.world.model.Tile;
import com.feuerschvenger.perlinsedge.domain.world.model.TileMap;
import com.feuerschvenger.perlinsedge.domain.world.model.TileType;

/**
 * Something a viewer can pick out of a map at a glance: a kind of ground, of water or of resource. A
 * {@link BiomeProfile} says how much of each feature a map type shows best.
 */
enum Feature {

    /** Any water: deep, shallow, river, coast. */
    WATER {
        @Override
        boolean matches(TileMap map, Tile tile) {
            return tile.getType().isWater();
        }
    },

    /** A river tile. */
    RIVER {
        @Override
        boolean matches(TileMap map, Tile tile) {
            return tile.getType() == TileType.RIVER;
        }
    },

    /** Land that touches water, or water that touches land: where the shore runs. */
    SHORE {
        @Override
        boolean matches(TileMap map, Tile tile) {
            final var water = tile.getType().isWater();
            for (var direction : DIRECTIONS) {
                final var x = tile.getX() + direction[0];
                final var y = tile.getY() + direction[1];
                if (map.isValidCoordinate(x, y) && map.getTile(x, y).getType().isWater() != water) {
                    return true;
                }
            }
            return false;
        }
    },

    /** Sand or beach. */
    SAND {
        @Override
        boolean matches(TileMap map, Tile tile) {
            return isAnyOf(tile, TileType.SAND, TileType.BEACH);
        }
    },

    /** Snow or ice. */
    SNOW {
        @Override
        boolean matches(TileMap map, Tile tile) {
            return isAnyOf(tile, TileType.SNOW, TileType.ICE);
        }
    },

    /** Grass or forest floor. */
    GRASS {
        @Override
        boolean matches(TileMap map, Tile tile) {
            return isAnyOf(tile, TileType.GRASS, TileType.FOREST);
        }
    },

    /** Dry savanna ground. */
    SAVANNA {
        @Override
        boolean matches(TileMap map, Tile tile) {
            return tile.getType() == TileType.SAVANNA;
        }
    },

    /** Swamp ground. */
    SWAMP {
        @Override
        boolean matches(TileMap map, Tile tile) {
            return tile.getType() == TileType.SWAMP;
        }
    },

    /** Bare rocky ground. */
    ROCKY_GROUND {
        @Override
        boolean matches(TileMap map, Tile tile) {
            return tile.getType() == TileType.ROCKY_GROUND;
        }
    },

    /** A wall of mountain. */
    MOUNTAIN {
        @Override
        boolean matches(TileMap map, Tile tile) {
            return tile.getType() == TileType.MOUNTAIN;
        }
    },

    /** A tile that carries a tree. */
    TREE {
        @Override
        boolean matches(TileMap map, Tile tile) {
            return hasResource(tile, ResourceType.TREE);
        }
    },

    /** A tile that carries stone, iron or crystals. */
    ORE {
        @Override
        boolean matches(TileMap map, Tile tile) {
            return hasResource(tile, ResourceType.STONE) || hasResource(tile, ResourceType.IRON_ORE)
                    || hasResource(tile, ResourceType.CRYSTALS);
        }
    };

    /** The four tiles next to a tile, as column and row offsets. */
    private static final int[][] DIRECTIONS = {{0, 1}, {1, 0}, {0, -1}, {-1, 0}};

    /**
     * Tells whether a tile shows this feature.
     *
     * @param map  the map the tile is on, for the features that depend on the tiles around
     * @param tile the tile
     * @return true when the tile shows the feature
     */
    abstract boolean matches(TileMap map, Tile tile);

    /** Tells whether the ground of a tile is one of the given types. */
    private static boolean isAnyOf(Tile tile, TileType first, TileType second) {
        return tile.getType() == first || tile.getType() == second;
    }

    /** Tells whether a tile carries a resource of a type. */
    private static boolean hasResource(Tile tile, ResourceType type) {
        return tile.hasResource() && tile.getWorldResource().getType() == type;
    }
}
