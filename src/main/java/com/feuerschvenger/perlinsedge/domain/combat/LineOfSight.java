package com.feuerschvenger.perlinsedge.domain.combat;

import com.feuerschvenger.perlinsedge.domain.world.model.Tile;
import com.feuerschvenger.perlinsedge.domain.world.model.TileMap;

/**
 * Whether a straight line between two tiles is open to a projectile. The walk visits every tile the segment between the
 * two tile centres touches, and both tiles it grazes when it passes exactly through a corner, so a shot never slips
 * between two blocking tiles that touch diagonally. It fails on the first tile that blocks projectiles, see
 * {@link Tile#blocksProjectiles()}, and the two end tiles are not asked, since the shooter and the target stand on
 * them. The walk is the same from either end, and it allocates nothing.
 *
 * <p>It is a gate for deciding whether to shoot, not the flight of the shot: a projectile resolves its own path, so a
 * creature that steps into the line still takes the arrow.</p>
 */
public final class LineOfSight {

    /** Doubles a count of finished tiles, so the walk compares tile edges with whole numbers, not halves. */
    private static final int DOUBLE = 2;

    /** Not instantiable: the class only holds the walk. */
    private LineOfSight() {
    }

    /**
     * Tells whether the line between two tile centres is free of tiles that block projectiles.
     *
     * @param map the map the tiles are read from
     * @param x0  column of the first tile
     * @param y0  row of the first tile
     * @param x1  column of the second tile
     * @param y1  row of the second tile
     * @return true when no tile between the two end tiles blocks projectiles; a tile outside the map blocks
     */
    public static boolean clear(TileMap map, int x0, int y0, int x1, int y1) {
        final int tilesX = Math.abs(x1 - x0);
        final int tilesY = Math.abs(y1 - y0);
        final var stepX = Integer.signum(x1 - x0);
        final var stepY = Integer.signum(y1 - y0);
        var x = x0;
        var y = y0;
        var doneX = 0;
        var doneY = 0;
        while (doneX < tilesX || doneY < tilesY) {
            // Compares how far along each axis the segment has gone at the next tile edge: equal means a corner
            final int decision = (1 + DOUBLE * doneX) * tilesY - (1 + DOUBLE * doneY) * tilesX;
            if (decision == 0) {
                if (blocks(map, x + stepX, y, x1, y1) || blocks(map, x, y + stepY, x1, y1)) {
                    return false;
                }
                x += stepX;
                y += stepY;
                doneX++;
                doneY++;
            } else if (decision < 0) {
                x += stepX;
                doneX++;
            } else {
                y += stepY;
                doneY++;
            }
            if (blocks(map, x, y, x1, y1)) {
                return false;
            }
        }
        return true;
    }

    /** Tells whether a tile blocks the line, which the end tile of the line never does. */
    private static boolean blocks(TileMap map, int x, int y, int endX, int endY) {
        if (x == endX && y == endY) {
            return false;
        }
        return stopsShots(map, x, y);
    }

    /**
     * Tells whether a tile stops projectiles, which a tile outside the map does.
     *
     * @param map the map the tile is read from
     * @param x   column of the tile
     * @param y   row of the tile
     * @return true when the tile is outside the map or blocks projectiles
     */
    static boolean stopsShots(TileMap map, int x, int y) {
        final var tile = map.getTile(x, y);
        return tile == null || tile.blocksProjectiles();
    }
}
