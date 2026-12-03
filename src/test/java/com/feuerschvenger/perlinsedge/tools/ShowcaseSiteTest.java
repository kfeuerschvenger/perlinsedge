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

    /** The width and the height of the test map, in tiles. */
    private static final int MAP_SIZE = 100;

    /** How far from the site the ground has to be free, in tiles. */
    private static final int RADIUS = 2;

    /** The middle of the map, where the scenes ask for their site. */
    private static final SpawnPoint MIDDLE = new SpawnPoint(50, 50);

    /** Open ground at the wanted point is the site itself. */
    @Test
    void openGroundAtTheWantedPointIsTheSiteItself() {
        final var map = Maps.filled(MAP_SIZE, MAP_SIZE, TileType.GRASS);

        assertEquals(MIDDLE, ShowcaseSite.find(map, MIDDLE, RADIUS));
    }

    /** A site on water moves to the nearest square of land. */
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

    /** A square with fewer resources beats a nearer one with more. */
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

    /** The site stays away from the edge of the map. */
    @Test
    void theSiteStaysAwayFromTheEdgeOfTheMap() {
        final var map = Maps.filled(MAP_SIZE, MAP_SIZE, TileType.GRASS);

        final var site = ShowcaseSite.find(map, new SpawnPoint(1, 1), RADIUS);

        assertEquals(new SpawnPoint(ShowcaseSite.EDGE_MARGIN, ShowcaseSite.EDGE_MARGIN), site);
    }

    /** A map with no land within reach keeps the wanted point. */
    @Test
    void aMapWithNoLandWithinReachLeavesTheWantedPoint() {
        final var map = Maps.filled(MAP_SIZE, MAP_SIZE, TileType.DEEP_WATER);

        assertEquals(MIDDLE, ShowcaseSite.find(map, MIDDLE, RADIUS));
    }

    /** The same map always gives the same site. */
    @Test
    void theSameMapAlwaysGivesTheSameSite() {
        final var map = Maps.filled(MAP_SIZE, MAP_SIZE, TileType.GRASS);
        Maps.paint(map, 45, 45, 10, TileType.DEEP_WATER);

        assertEquals(ShowcaseSite.find(map, MIDDLE, RADIUS), ShowcaseSite.find(map, MIDDLE, RADIUS));
    }
}
