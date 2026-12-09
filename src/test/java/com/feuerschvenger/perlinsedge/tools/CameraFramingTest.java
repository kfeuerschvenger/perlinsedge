package com.feuerschvenger.perlinsedge.tools;

import com.feuerschvenger.perlinsedge.domain.world.model.SpawnPoint;
import com.feuerschvenger.perlinsedge.domain.world.model.TileType;
import com.feuerschvenger.perlinsedge.tools.BiomeProfile.Target;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class CameraFramingTest {

    private static final int MAP_SIZE = 80;
    private static final int LAKE_FROM = 56;
    private static final int LAKE_SIZE = 16;
    private static final ViewWindow SMALL_WINDOW = new ViewWindow(8, 8);

    private static BiomeProfile wantsWater() {
        return BiomeProfile.of(new Target(Feature.WATER, 0.5, 1));
    }

    @Test
    void theViewIsPlacedOnTheLakeWhenTheProfileWantsWater() {
        final var map = Maps.filled(MAP_SIZE, MAP_SIZE, TileType.GRASS);
        Maps.paint(map, LAKE_FROM, LAKE_FROM, LAKE_SIZE, TileType.DEEP_WATER);

        final var center = new CameraFraming(wantsWater(), SMALL_WINDOW).bestCenter(map);

        // Half water is the ideal, so the best views have the lake filling half of them, around its shore
        assertTrue(center.x() >= LAKE_FROM - LAKE_SIZE && center.y() >= LAKE_FROM - LAKE_SIZE, "centre " + center);
    }

    @Test
    void theViewLeavesTheLakeForTheSandWhenTheProfileWantsSand() {
        final var map = Maps.filled(MAP_SIZE, MAP_SIZE, TileType.GRASS);
        Maps.paint(map, LAKE_FROM, LAKE_FROM, LAKE_SIZE, TileType.DEEP_WATER);
        Maps.paint(map, 0, 0, LAKE_SIZE, TileType.SAND);
        final var profile = BiomeProfile.of(new Target(Feature.SAND, 0.5, 1));

        final var center = new CameraFraming(profile, SMALL_WINDOW).bestCenter(map);

        assertTrue(center.x() < LAKE_FROM && center.y() < LAKE_FROM, "centre " + center);
    }

    @Test
    void theSameMapAlwaysGivesTheSameCentre() {
        final var map = Maps.filled(MAP_SIZE, MAP_SIZE, TileType.GRASS);
        Maps.paint(map, LAKE_FROM, LAKE_FROM, LAKE_SIZE, TileType.DEEP_WATER);
        final var framing = new CameraFraming(wantsWater(), SMALL_WINDOW);

        assertEquals(framing.bestCenter(map), framing.bestCenter(map));
    }

    @Test
    void aMapWithNothingToPickTakesTheFirstCandidate() {
        final var map = Maps.filled(MAP_SIZE, MAP_SIZE, TileType.GRASS);
        final var profile = BiomeProfile.of(new Target(Feature.GRASS, 1.0, 1));
        final var window = new ViewWindow(0, 0);

        final var center = new CameraFraming(profile, window).bestCenter(map);

        assertEquals(new SpawnPoint(0, 0), center, "every view is the same, so the first one wins");
    }
}
