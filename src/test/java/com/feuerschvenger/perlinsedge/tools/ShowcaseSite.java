package com.feuerschvenger.perlinsedge.tools;

import com.feuerschvenger.perlinsedge.domain.world.model.SpawnPoint;
import com.feuerschvenger.perlinsedge.domain.world.model.Tile;
import com.feuerschvenger.perlinsedge.domain.world.model.TileMap;

/**
 * Finds the ground a scene is built on: the square of land closest to a point that holds the fewest resources, so a
 * scene clears as little of the landscape as it can. The search reads the map only and visits tiles in a fixed order,
 * so a map always gives the same site.
 */
final class ShowcaseSite {

    /** How far from the wanted point, in tiles along each axis, a site is looked for. */
    static final int SEARCH_REACH = 24;

    /** How far from the edge of the map a site is, in tiles, so the whole view of the camera is on the map. */
    static final int EDGE_MARGIN = 24;

    /** What a resource inside the square costs, in tiles of distance, so a clear square wins over a near one. */
    private static final int RESOURCE_COST = 6;

    /** Not instantiable: the class only holds the search. */
    private ShowcaseSite() {
    }

    /**
     * Finds the centre of the best square of land around a point.
     *
     * @param map    the map
     * @param around the point the site should be near
     * @param radius how many tiles the square reaches from its centre in each direction
     * @return the centre of the square, or the point itself when no square of land lies within reach
     */
    static SpawnPoint find(TileMap map, SpawnPoint around, int radius) {
        var best = around;
        var bestCost = Integer.MAX_VALUE;
        for (var y = around.y() - SEARCH_REACH; y <= around.y() + SEARCH_REACH; y++) {
            for (var x = around.x() - SEARCH_REACH; x <= around.x() + SEARCH_REACH; x++) {
                final var cost = costOf(map, x, y, radius, around);
                if (cost < bestCost) {
                    bestCost = cost;
                    best = new SpawnPoint(x, y);
                }
            }
        }
        return best;
    }

    /**
     * Prices a square: its distance from the wanted point plus its resources, or the maximum when it is not all land
     * or lies too near the edge of the map.
     */
    private static int costOf(TileMap map, int centerX, int centerY, int radius, SpawnPoint around) {
        if (centerX < EDGE_MARGIN || centerY < EDGE_MARGIN || centerX >= map.getWidth() - EDGE_MARGIN
                || centerY >= map.getHeight() - EDGE_MARGIN) {
            return Integer.MAX_VALUE;
        }
        var resources = 0;
        for (var y = centerY - radius; y <= centerY + radius; y++) {
            for (var x = centerX - radius; x <= centerX + radius; x++) {
                if (!map.isValidCoordinate(x, y) || !isGround(map.getTile(x, y))) {
                    return Integer.MAX_VALUE;
                }
                if (map.getTile(x, y).hasResource()) {
                    resources++;
                }
            }
        }
        return Math.abs(centerX - around.x()) + Math.abs(centerY - around.y()) + resources * RESOURCE_COST;
    }

    /** Tells whether a tile is ground a scene can stand on: walkable land that holds no structure. */
    private static boolean isGround(Tile tile) {
        return tile.getType().isLand() && tile.getType().isWalkable() && !tile.hasBuilding() && !tile.hasFloor();
    }
}
