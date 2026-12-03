package com.feuerschvenger.perlinsedge.tools;

import com.feuerschvenger.perlinsedge.domain.world.model.MapType;
import com.feuerschvenger.perlinsedge.domain.world.model.TileType;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ViewWindowTest {

    private static final int MAP_SIZE = 20;

    @Test
    void theWindowHoldsTheTilesWhoseDiagonalOffsetsHaveTheSameParity() {
        // Offsets -1..1 across and down: the five of the same parity are the centre and its four neighbours
        assertEquals(5, new ViewWindow(1, 1).tileCount());
        assertEquals(1, new ViewWindow(0, 0).tileCount());
        assertEquals(13, new ViewWindow(2, 2).tileCount());
    }

    @Test
    void aWindowInTheMiddleOfAMapListsAllItsTiles() {
        final var map = Maps.filled(MAP_SIZE, MAP_SIZE, TileType.GRASS);
        final var window = new ViewWindow(2, 2);

        assertEquals(window.tileCount(), window.tilesAround(map, 10, 10).size());
    }

    @Test
    void aWindowOverTheEdgeOfTheMapListsOnlyTheTilesOnTheMap() {
        final var map = Maps.filled(MAP_SIZE, MAP_SIZE, TileType.GRASS);
        final var window = new ViewWindow(2, 2);

        final var tiles = window.tilesAround(map, 0, 0);

        assertTrue(tiles.size() < window.tileCount());
        assertTrue(tiles.stream().allMatch(tile -> tile.getX() >= 0 && tile.getY() >= 0));
        assertTrue(tiles.stream().anyMatch(tile -> tile.getX() == 0 && tile.getY() == 0));
    }

    @Test
    void theWindowOfACaptureCoversTheViewInTileDiagonals() {
        // 1152 px across at 32 px of half tile width is 18 diagonals each side, 720 px at 16 is 22.5, which rounds up
        final var spec = CaptureSpec.of(MapType.DESERT, 1).sized(1152, 720, 1);

        assertEquals(new ViewWindow(18, 23), ViewWindow.of(spec));
    }

    @Test
    void aNegativeWindowIsRefused() {
        assertThrows(IllegalArgumentException.class, () -> new ViewWindow(-1, 0));
        assertThrows(IllegalArgumentException.class, () -> new ViewWindow(0, -1));
    }
}
