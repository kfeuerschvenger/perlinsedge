package com.feuerschvenger.perlinsedge.domain.entities.creatures;

import com.feuerschvenger.perlinsedge.domain.world.model.Tile;
import com.feuerschvenger.perlinsedge.domain.world.model.TileMap;
import com.feuerschvenger.perlinsedge.domain.world.model.TileType;

import java.util.Map;

/**
 * Builds a small map from rows of characters, so a test shows its terrain at a glance: the character at column x of
 * row y is the tile (x, y). The legend is D deep water, s shallow water, r river, c coast, g grass, f forest, n
 * savanna, o snow, k rocky ground, w swamp, a sand, b beach, i ice and m mountain.
 */
public final class TerrainGrid {
    private static final Map<Character, TileType> LEGEND = Map.ofEntries(
            Map.entry('D', TileType.DEEP_WATER), Map.entry('s', TileType.SHALLOW_WATER),
            Map.entry('r', TileType.RIVER), Map.entry('c', TileType.COAST), Map.entry('g', TileType.GRASS),
            Map.entry('f', TileType.FOREST), Map.entry('n', TileType.SAVANNA), Map.entry('o', TileType.SNOW),
            Map.entry('k', TileType.ROCKY_GROUND), Map.entry('w', TileType.SWAMP), Map.entry('a', TileType.SAND),
            Map.entry('b', TileType.BEACH), Map.entry('i', TileType.ICE), Map.entry('m', TileType.MOUNTAIN));

    private TerrainGrid() {
        // Static helpers only
    }

    /**
     * Builds the map the rows describe.
     *
     * @param rows one string per row, all of the same length
     * @return the map, as wide as a row and as high as there are rows
     */
    public static TileMap of(String... rows) {
        final TileMap map = new TileMap(rows[0].length(), rows.length);
        for (int y = 0; y < rows.length; y++) {
            for (int x = 0; x < rows[y].length(); x++) {
                final TileType type = LEGEND.get(rows[y].charAt(x));
                if (type == null) {
                    throw new IllegalArgumentException("no terrain for the character " + rows[y].charAt(x));
                }
                map.setTile(x, y, new Tile(x, y, type));
            }
        }
        return map;
    }

    /**
     * Builds a map of one terrain.
     *
     * @param width  columns
     * @param height rows
     * @param type   the terrain of every tile
     * @return the map
     */
    public static TileMap filled(int width, int height, TileType type) {
        final TileMap map = new TileMap(width, height);
        for (int x = 0; x < width; x++) {
            for (int y = 0; y < height; y++) {
                map.setTile(x, y, new Tile(x, y, type));
            }
        }
        return map;
    }
}
