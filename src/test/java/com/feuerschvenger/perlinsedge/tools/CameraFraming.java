package com.feuerschvenger.perlinsedge.tools;

import com.feuerschvenger.perlinsedge.domain.world.model.SpawnPoint;
import com.feuerschvenger.perlinsedge.domain.world.model.TileMap;

/**
 * Chooses where a capture looks: the centre tile whose view of the map scores best for a {@link BiomeProfile}. The
 * candidates are the points of a coarse grid, visited row by row, and the first of equal scores wins, so a map always
 * gives the same centre.
 */
final class CameraFraming {

    /** The distance in tiles between two candidate centres. */
    static final int GRID_STEP = 4;

    /** The profile that says what a good view holds. */
    private final BiomeProfile profile;

    /** The part of the map one view covers. */
    private final ViewWindow window;

    /**
     * Creates a framing.
     *
     * @param profile what a good view holds
     * @param window  the part of the map a view covers
     */
    CameraFraming(BiomeProfile profile, ViewWindow window) {
        this.profile = profile;
        this.window = window;
    }

    /**
     * Finds the centre with the best view.
     *
     * @param map the map to look at
     * @return the tile to put in the middle of the view
     */
    SpawnPoint bestCenter(TileMap map) {
        var best = new SpawnPoint(map.getWidth() / 2, map.getHeight() / 2);
        var bestScore = Double.NEGATIVE_INFINITY;
        for (var y = 0; y < map.getHeight(); y += GRID_STEP) {
            for (var x = 0; x < map.getWidth(); x += GRID_STEP) {
                final var score = scoreAt(map, x, y);
                if (score > bestScore) {
                    bestScore = score;
                    best = new SpawnPoint(x, y);
                }
            }
        }
        return best;
    }

    /** Scores the view centred on a tile. */
    private double scoreAt(TileMap map, int x, int y) {
        return profile.score(new Composition(map, window.tilesAround(map, x, y), window.tileCount()));
    }
}
