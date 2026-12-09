package com.feuerschvenger.perlinsedge.infra.fx.graphics;

import com.feuerschvenger.perlinsedge.domain.world.model.TileType;
import com.feuerschvenger.perlinsedge.infra.fx.utils.TileDepths;

/**
 * The visibility test the tile passes share, so a tile skipped by one pass is skipped by all of them.
 */
final class ScreenCulling {

    /** Art pixels the deepest bed lies below the land tops, so its block still reaches into view from above. */
    private static final int MAX_SINK_ART_PIXELS = TileDepths.sinkPixels(TileType.DEEP_WATER);
    /** Tile heights a tile block reaches below its top vertex, which keeps it on screen past the top edge. */
    private static final int TILE_HEIGHTS_BELOW = 2;
    /** Tile heights a tile block is kept above the bottom edge before it counts as off screen. */
    private static final int TILE_HEIGHTS_ABOVE = 3;

    /** Not instantiable: the class only holds the shared test. */
    private ScreenCulling() {}

    /**
     * Checks whether the bounding box of a tile is within the visible canvas.
     * The top test allows for the sunk beds of water, which are drawn lower than the land top the coordinates refer to.
     *
     * @param screenX    X-coordinate of the tile top vertex
     * @param screenY    Y-coordinate of the tile top vertex
     * @param tileWidth  zoomed tile width
     * @param tileHeight zoomed tile height
     * @param canvasWidth  canvas width
     * @param canvasHeight canvas height
     * @param artScale   screen pixels per art pixel
     * @return true when any part of the tile may be on screen
     */
    static boolean isTileVisible(double screenX, double screenY, double tileWidth, double tileHeight,
                                 double canvasWidth, double canvasHeight, double artScale) {
        return screenX + tileWidth > 0 &&
                screenX - tileWidth < canvasWidth &&
                screenY + tileHeight * TILE_HEIGHTS_BELOW + MAX_SINK_ART_PIXELS * artScale > 0 &&
                screenY - tileHeight * TILE_HEIGHTS_ABOVE < canvasHeight;
    }

    /**
     * Checks whether a creature may be on screen: its tile top vertex lies within the canvas widened by one tile on
     * every side. A sprite stands on the tile centre and the tallest one, the skeleton at 24 art pixels, reaches one
     * tile height above the top vertex of its tile, so one tile of margin keeps every creature that shows and skips the
     * ones that cannot.
     *
     * @param screenX      X-coordinate of the tile top vertex the creature stands on
     * @param screenY      Y-coordinate of the tile top vertex the creature stands on
     * @param tileWidth    zoomed tile width
     * @param tileHeight   zoomed tile height
     * @param canvasWidth  canvas width
     * @param canvasHeight canvas height
     * @return true when the creature is within the view and the margin around it
     */
    static boolean isCreatureVisible(double screenX, double screenY, double tileWidth, double tileHeight,
                                     double canvasWidth, double canvasHeight) {
        return screenX + tileWidth >= 0 && screenX - tileWidth <= canvasWidth
                && screenY + tileHeight >= 0 && screenY - tileHeight <= canvasHeight;
    }
}
