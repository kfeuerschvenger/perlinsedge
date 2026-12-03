package com.feuerschvenger.perlinsedge.domain.combat;

import com.feuerschvenger.perlinsedge.domain.world.model.TileMap;

/**
 * Whether a straight stretch of flight between two points of tile space meets a tile that blocks projectiles. The walk
 * visits every tile the segment touches after the one it starts on, and both tiles it grazes when it passes through a
 * corner, which is the rule of {@link LineOfSight}, so a shot never slips between two blocking tiles that touch
 * diagonally and never clips the corner of one. A tile outside the map blocks. The walk allocates nothing.
 */
final class TileSweep {

    /** One half, to find the tile a point is on and the edges of that tile. */
    private static final double HALF = 0.5;
    /** The gap between the times two edges are crossed at, in shares of the segment, under which it is a corner. */
    private static final double CORNER_EPSILON = 1.0e-9;
    /** The share of the segment past which no further tile is entered. */
    private static final double SEGMENT_END = 1.0;

    /** Not instantiable: the class only holds the walk. */
    private TileSweep() {
    }

    /**
     * Tells whether the segment from one point to another enters a tile that blocks projectiles. The tile the segment
     * starts on is not asked, since the flight is already there.
     *
     * @param map   the map the tiles are read from
     * @param fromX the X position the segment starts at, in tile space
     * @param fromY the Y position the segment starts at, in tile space
     * @param toX   the X position the segment ends at, in tile space
     * @param toY   the Y position the segment ends at, in tile space
     * @return true when a tile the segment touches blocks projectiles
     */
    static boolean isBlocked(TileMap map, double fromX, double fromY, double toX, double toY) {
        final var lengthX = toX - fromX;
        final var lengthY = toY - fromY;
        final var stepX = (int) Math.signum(lengthX);
        final var stepY = (int) Math.signum(lengthY);
        // The share of the segment one whole tile takes along each axis, infinite along an axis it does not move on
        final var perTileX = 1.0 / Math.abs(lengthX);
        final var perTileY = 1.0 / Math.abs(lengthY);
        var tileX = tileOf(fromX);
        var tileY = tileOf(fromY);
        var edgeX = firstEdge(fromX, tileX, stepX, perTileX);
        var edgeY = firstEdge(fromY, tileY, stepY, perTileY);
        while (Math.min(edgeX, edgeY) <= SEGMENT_END) {
            final var gap = edgeX - edgeY;
            if (Math.abs(gap) <= CORNER_EPSILON) {
                if (cornerBlocked(map, tileX, tileY, stepX, stepY)) {
                    return true;
                }
                tileX += stepX;
                tileY += stepY;
                edgeX += perTileX;
                edgeY += perTileY;
            } else if (gap < 0) {
                tileX += stepX;
                edgeX += perTileX;
            } else {
                tileY += stepY;
                edgeY += perTileY;
            }
            if (LineOfSight.stopsShots(map, tileX, tileY)) {
                return true;
            }
        }
        return false;
    }

    /** Tells whether either of the two tiles beside a corner the segment passes through blocks projectiles. */
    private static boolean cornerBlocked(TileMap map, int tileX, int tileY, int stepX, int stepY) {
        return LineOfSight.stopsShots(map, tileX + stepX, tileY) || LineOfSight.stopsShots(map, tileX, tileY + stepY);
    }

    /** Gives the column or row of the tile a coordinate is on. */
    private static int tileOf(double coordinate) {
        return (int) Math.floor(coordinate + HALF);
    }

    /**
     * Gives the share of the segment at which it first crosses an edge of its tile along one axis.
     *
     * @param from    the coordinate the segment starts at
     * @param tile    the column or row of the tile the segment starts on
     * @param step    the way the segment moves along the axis: 1, -1, or 0 when it does not move
     * @param perTile the share of the segment that one whole tile takes along the axis
     * @return the share, infinite when the segment does not move along the axis
     */
    private static double firstEdge(double from, int tile, int step, double perTile) {
        if (step == 0) {
            return Double.POSITIVE_INFINITY;
        }
        return (tile + step * HALF - from) * step * perTile;
    }
}
