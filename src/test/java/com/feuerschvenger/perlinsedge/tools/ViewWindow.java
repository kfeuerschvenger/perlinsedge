package com.feuerschvenger.perlinsedge.tools;

import com.feuerschvenger.perlinsedge.config.AppConfig;
import com.feuerschvenger.perlinsedge.domain.world.model.Tile;
import com.feuerschvenger.perlinsedge.domain.world.model.TileMap;

import java.util.ArrayList;
import java.util.List;

/**
 * The part of a map a camera shows, as the tiles around a centre tile. On screen the tiles form a diamond grid, so the
 * window is measured along the two diagonals of the map: a tile at the offset {@code (dx, dy)} from the centre is
 * inside when {@code |dx - dy|} is at most {@code halfAcross} and {@code |dx + dy|} is at most {@code halfDown}.
 *
 * @param halfAcross how far the window reaches to each side of the centre, in tile diagonals
 * @param halfDown   how far the window reaches above and below the centre, in tile diagonals
 */
record ViewWindow(int halfAcross, int halfDown) {

    /** The divisor that turns a size in pixels into the distance from the middle to one edge. */
    private static final double HALF = 2.0;

    /** Checks that the window reaches at least the centre tile. */
    ViewWindow {
        if (halfAcross < 0 || halfDown < 0) {
            throw new IllegalArgumentException("A window cannot be negative: " + halfAcross + "x" + halfDown);
        }
    }

    /**
     * Measures the window a capture shows.
     *
     * @param spec the capture, which gives the size of the view in pixels and the zoom
     * @return the window the camera of the capture covers
     */
    static ViewWindow of(CaptureSpec spec) {
        final var graphics = AppConfig.getInstance().graphics();
        final var across = spec.width() / HALF / (graphics.getTileHalfWidth() * spec.zoom());
        final var down = spec.height() / HALF / (graphics.getTileHalfHeight() * spec.zoom());
        return new ViewWindow((int) Math.ceil(across), (int) Math.ceil(down));
    }

    /**
     * Counts the tiles of the window, on a map large enough to hold all of them.
     *
     * @return the number of tiles inside the window
     */
    int tileCount() {
        var count = 0;
        for (var across = -halfAcross; across <= halfAcross; across++) {
            for (var down = -halfDown; down <= halfDown; down++) {
                if (isTileOffset(across, down)) {
                    count++;
                }
            }
        }
        return count;
    }

    /**
     * Lists the tiles of the map that are inside the window around a centre. The tiles beyond the edge of the map are
     * left out, so a window that hangs over the edge lists fewer than {@link #tileCount()}.
     *
     * @param map     the map
     * @param centerX the column of the centre tile
     * @param centerY the row of the centre tile
     * @return the tiles inside the window, in a fixed order
     */
    List<Tile> tilesAround(TileMap map, int centerX, int centerY) {
        final var tiles = new ArrayList<Tile>();
        for (var across = -halfAcross; across <= halfAcross; across++) {
            for (var down = -halfDown; down <= halfDown; down++) {
                if (isTileOffset(across, down)) {
                    final var x = Math.addExact(centerX, Math.addExact(down, across) / 2);
                    final var y = Math.addExact(centerY, Math.subtractExact(down, across) / 2);
                    if (map.isValidCoordinate(x, y)) {
                        tiles.add(map.getTile(x, y));
                    }
                }
            }
        }
        return tiles;
    }

    /** Tells whether a pair of diagonal offsets is a whole tile, which it is when they have the same parity. */
    private static boolean isTileOffset(int across, int down) {
        return (across + down) % 2 == 0;
    }
}
