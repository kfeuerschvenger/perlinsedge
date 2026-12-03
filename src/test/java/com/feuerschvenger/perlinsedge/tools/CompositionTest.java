package com.feuerschvenger.perlinsedge.tools;

import com.feuerschvenger.perlinsedge.domain.world.model.TileMap;
import com.feuerschvenger.perlinsedge.domain.world.model.TileType;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;

class CompositionTest {

    private static final int SIZE = 4;
    private static final double DELTA = 1e-9;

    private static Composition wholeMap(TileMap map, int windowSize) {
        return new Composition(map, Maps.tilesOf(map), windowSize);
    }

    @Test
    void theSharesAreTheFractionOfTheTilesThatShowAFeature() {
        final var map = Maps.filled(SIZE, SIZE, TileType.GRASS);
        Maps.paint(map, 0, 0, 2, TileType.SAND);

        final var composition = wholeMap(map, SIZE * SIZE);

        assertEquals(0.25, composition.share(Feature.SAND), DELTA);
        assertEquals(0.75, composition.share(Feature.GRASS), DELTA);
        assertEquals(0, composition.share(Feature.WATER), DELTA);
        assertEquals(0, composition.outsideShare(), DELTA);
        assertEquals(0.75, composition.dominantShare(), DELTA);
    }

    @Test
    void theTilesBeyondTheEdgeAreCountedAsOutsideAndNotAsAnyFeature() {
        final var map = Maps.filled(SIZE, SIZE, TileType.GRASS);

        final var composition = wholeMap(map, SIZE * SIZE * 2);

        assertEquals(0.5, composition.outsideShare(), DELTA);
        assertEquals(1.0, composition.share(Feature.GRASS), DELTA);
    }

    @Test
    void aWindowWithNoTileOnTheMapHasNoShareAtAll() {
        final var map = Maps.filled(SIZE, SIZE, TileType.GRASS);

        final var composition = new Composition(map, List.of(), SIZE);

        assertEquals(0, composition.share(Feature.GRASS), DELTA);
        assertEquals(0, composition.dominantShare(), DELTA);
        assertEquals(1, composition.outsideShare(), DELTA);
    }

    @Test
    void anEmptyWindowIsNotOutsideTheMap() {
        final var composition = new Composition(Maps.filled(1, 1, TileType.GRASS), List.of(), 0);

        assertEquals(0, composition.outsideShare(), DELTA);
    }
}
