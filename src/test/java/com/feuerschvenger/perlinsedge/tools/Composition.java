package com.feuerschvenger.perlinsedge.tools;

import com.feuerschvenger.perlinsedge.domain.world.model.Tile;
import com.feuerschvenger.perlinsedge.domain.world.model.TileMap;
import com.feuerschvenger.perlinsedge.domain.world.model.TileType;

import java.util.EnumMap;
import java.util.List;
import java.util.Map;

/**
 * What a window of a map is made of: how many of its tiles show each {@link Feature}, how much of the window hangs over
 * the edge of the map and how much one kind of ground fills it.
 */
final class Composition {

    /** How many tiles of the window show each feature. */
    private final Map<Feature, Integer> featureCounts = new EnumMap<>(Feature.class);

    /** The number of tiles of the window that are on the map. */
    private final int onMap;

    /** The number of tiles the window has, on the map or not. */
    private final int windowSize;

    /** The number of tiles of the commonest kind of ground. */
    private final int dominantGround;

    /**
     * Measures the tiles of a window.
     *
     * @param map        the map the tiles are on
     * @param tiles      the tiles of the window that are on the map
     * @param windowSize how many tiles the window has in all, which is more than the list when it hangs over the edge
     */
    Composition(TileMap map, List<Tile> tiles, int windowSize) {
        this.onMap = tiles.size();
        this.windowSize = windowSize;
        final var ground = new EnumMap<TileType, Integer>(TileType.class);
        for (var tile : tiles) {
            ground.merge(tile.getType(), 1, Integer::sum);
            for (var feature : Feature.values()) {
                if (feature.matches(map, tile)) {
                    featureCounts.merge(feature, 1, Integer::sum);
                }
            }
        }
        this.dominantGround = ground.values().stream().mapToInt(Integer::intValue).max().orElse(0);
    }

    /**
     * Gives the part of the tiles on the map that show a feature.
     *
     * @param feature the feature
     * @return a share from 0 to 1, 0 when no tile of the window is on the map
     */
    double share(Feature feature) {
        return onMap == 0 ? 0 : (double) featureCounts.getOrDefault(feature, 0) / onMap;
    }

    /**
     * Gives the part of the window that is beyond the edge of the map.
     *
     * @return a share from 0 to 1
     */
    double outsideShare() {
        return windowSize == 0 ? 0 : (double) (windowSize - onMap) / windowSize;
    }

    /**
     * Gives the part of the tiles on the map that are of the commonest kind of ground, which is high when one ground
     * fills the window.
     *
     * @return a share from 0 to 1
     */
    double dominantShare() {
        return onMap == 0 ? 0 : (double) dominantGround / onMap;
    }
}
