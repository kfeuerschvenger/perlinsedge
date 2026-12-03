package com.feuerschvenger.perlinsedge.tools;

import com.feuerschvenger.perlinsedge.domain.world.model.Resource;
import com.feuerschvenger.perlinsedge.domain.world.model.ResourceType;
import com.feuerschvenger.perlinsedge.domain.world.model.Tile;
import com.feuerschvenger.perlinsedge.domain.world.model.TileMap;
import com.feuerschvenger.perlinsedge.domain.world.model.TileType;

import java.util.ArrayList;
import java.util.List;

/** Builds the small maps the tests of the framing look at. */
final class Maps {

    /** The seed of the resources placed on the test maps, which only the art looks at. */
    private static final long VISUAL_SEED = 1;

    /** Not instantiable: the class only builds maps. */
    private Maps() {
    }

    /**
     * Builds a map covered with one kind of ground.
     *
     * @param width  the width in tiles
     * @param height the height in tiles
     * @param ground the ground of every tile
     * @return the map
     */
    static TileMap filled(int width, int height, TileType ground) {
        final var map = new TileMap(width, height);
        for (var x = 0; x < width; x++) {
            for (var y = 0; y < height; y++) {
                map.setTile(x, y, new Tile(x, y, ground));
            }
        }
        return map;
    }

    /**
     * Lists every tile of a map, column by column.
     *
     * @param map the map
     * @return the tiles
     */
    static List<Tile> tilesOf(TileMap map) {
        final var tiles = new ArrayList<Tile>();
        for (var x = 0; x < map.getWidth(); x++) {
            for (var y = 0; y < map.getHeight(); y++) {
                tiles.add(map.getTile(x, y));
            }
        }
        return tiles;
    }

    /**
     * Measures a whole map as a window that lies entirely on it.
     *
     * @param map the map
     * @return what the map is made of
     */
    static Composition measure(TileMap map) {
        final var tiles = tilesOf(map);
        return new Composition(map, tiles, tiles.size());
    }

    /**
     * Paints a block of tiles of a map with a kind of ground.
     *
     * @param map    the map
     * @param fromX  the first column of the block
     * @param fromY  the first row of the block
     * @param size   the width and height of the block
     * @param ground the ground to paint
     */
    static void paint(TileMap map, int fromX, int fromY, int size, TileType ground) {
        for (var x = fromX; x < fromX + size; x++) {
            for (var y = fromY; y < fromY + size; y++) {
                map.getTile(x, y).setType(ground);
            }
        }
    }

    /**
     * Puts a resource on a tile.
     *
     * @param map  the map
     * @param x    the column of the tile
     * @param y    the row of the tile
     * @param type the resource to put there
     */
    static void place(TileMap map, int x, int y, ResourceType type) {
        map.getTile(x, y).setWorldResource(new Resource(type, VISUAL_SEED));
    }
}
