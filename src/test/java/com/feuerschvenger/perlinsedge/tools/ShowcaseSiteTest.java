package com.feuerschvenger.perlinsedge.tools;

import com.feuerschvenger.perlinsedge.domain.world.model.ResourceType;
import com.feuerschvenger.perlinsedge.domain.world.model.SpawnPoint;
import com.feuerschvenger.perlinsedge.domain.world.model.TileType;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** The ground a showcase scene is built on. */
class ShowcaseSiteTest {

    private static final int MAP_SIZE = 100;
    private static final int RADIUS = 2;
    private static final SpawnPoint MIDDLE = new SpawnPoint(50, 50);

    @Test
    void openGroundAtTheWantedPointIsTheSiteItself() {
        final var map = Maps.filled(MAP_SIZE, MAP_SIZE, TileType.GRASS);

        assertEquals(MIDDLE, ShowcaseSite.find(map, MIDDLE, RADIUS));
    }

    @Test
    void theSiteMovesOffWaterToTheNearestSquareOfLand() {
        final var map = Maps.filled(MAP_SIZE, MAP_SIZE, TileType.GRASS);
        Maps.paint(map, 45, 45, 10, TileType.DEEP_WATER);

        final var site = ShowcaseSite.find(map, MIDDLE, RADIUS);

        for (var dy = -RADIUS; dy <= RADIUS; dy++) {
            for (var dx = -RADIUS; dx <= RADIUS; dx++) {
                assertFalse(map.getTile(site.x() + dx, site.y() + dy).getType().isWater(), "site " + site);
            }
        }
    }

    @Test
    void aSquareWithFewerResourcesBeatsANearerOneWithMore() {
        final var map = Maps.filled(MAP_SIZE, MAP_SIZE, TileType.GRASS);
        for (var x = 48; x <= 52; x++) {
            for (var y = 48; y <= 52; y++) {
                Maps.place(map, x, y, ResourceType.TREE);
            }
        }

        final var site = ShowcaseSite.find(map, MIDDLE, RADIUS);

        assertTrue(Math.abs(site.x() - MIDDLE.x()) > RADIUS || Math.abs(site.y() - MIDDLE.y()) > RADIUS,
                "the site " + site + " is clear of the grove");
        assertFalse(map.getTile(site.x(), site.y()).hasResource());
    }

    @Test
    void theSiteStaysAwayFromTheEdgeOfTheMap() {
        final var map = Maps.filled(MAP_SIZE, MAP_SIZE, TileType.GRASS);

        final var site = ShowcaseSite.find(map, new SpawnPoint(1, 1), RADIUS);

        assertEquals(new SpawnPoint(ShowcaseSite.EDGE_MARGIN, ShowcaseSite.EDGE_MARGIN), site);
    }

    @Test
    void aMapWithNoLandWithinReachLeavesTheWantedPoint() {
        final var map = Maps.filled(MAP_SIZE, MAP_SIZE, TileType.DEEP_WATER);

        assertEquals(MIDDLE, ShowcaseSite.find(map, MIDDLE, RADIUS));
    }

    @Test
    void theSameMapAlwaysGivesTheSameSite() {
        final var map = Maps.filled(MAP_SIZE, MAP_SIZE, TileType.GRASS);
        Maps.paint(map, 45, 45, 10, TileType.DEEP_WATER);

        assertEquals(ShowcaseSite.find(map, MIDDLE, RADIUS), ShowcaseSite.find(map, MIDDLE, RADIUS));
    }
}
