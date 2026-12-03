package com.feuerschvenger.perlinsedge.tools;

import com.feuerschvenger.perlinsedge.domain.world.model.ResourceType;
import com.feuerschvenger.perlinsedge.domain.world.model.TileType;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class FeatureTest {

    private static final int SIZE = 5;
    private static final int MIDDLE = 2;

    @ParameterizedTest
    @CsvSource({
            "WATER, DEEP_WATER", "WATER, RIVER", "RIVER, RIVER", "SAND, SAND", "SAND, BEACH", "SNOW, SNOW",
            "SNOW, ICE", "GRASS, GRASS", "GRASS, FOREST", "SAVANNA, SAVANNA", "SWAMP, SWAMP",
            "ROCKY_GROUND, ROCKY_GROUND", "MOUNTAIN, MOUNTAIN"
    })
    void aFeatureMatchesTheGroundItNames(Feature feature, TileType ground) {
        final var map = Maps.filled(SIZE, SIZE, ground);

        assertTrue(feature.matches(map, map.getTile(MIDDLE, MIDDLE)));
    }

    @ParameterizedTest
    @CsvSource({"WATER, GRASS", "RIVER, DEEP_WATER", "SAND, GRASS", "SNOW, SAND", "GRASS, SWAMP", "SAVANNA, GRASS",
            "SWAMP, GRASS", "ROCKY_GROUND, MOUNTAIN", "MOUNTAIN, ROCKY_GROUND"})
    void aFeatureDoesNotMatchOtherGround(Feature feature, TileType ground) {
        final var map = Maps.filled(SIZE, SIZE, ground);

        assertFalse(feature.matches(map, map.getTile(MIDDLE, MIDDLE)));
    }

    @Test
    void theShoreIsWhereWaterMeetsLandOnEitherSide() {
        final var map = Maps.filled(SIZE, SIZE, TileType.GRASS);
        Maps.paint(map, 0, 0, 2, TileType.DEEP_WATER);

        assertTrue(Feature.SHORE.matches(map, map.getTile(1, 1)), "water next to land");
        assertTrue(Feature.SHORE.matches(map, map.getTile(2, 1)), "land next to water");
        assertFalse(Feature.SHORE.matches(map, map.getTile(0, 0)), "water inside the water");
        assertFalse(Feature.SHORE.matches(map, map.getTile(4, 4)), "land inside the land");
    }

    @Test
    void treesAndOreAreFoundOnTheTilesThatCarryThem() {
        final var map = Maps.filled(SIZE, SIZE, TileType.GRASS);
        Maps.place(map, 0, 0, ResourceType.TREE);
        Maps.place(map, 1, 0, ResourceType.STONE);
        Maps.place(map, 2, 0, ResourceType.IRON_ORE);
        Maps.place(map, 3, 0, ResourceType.CRYSTALS);

        assertTrue(Feature.TREE.matches(map, map.getTile(0, 0)));
        assertFalse(Feature.TREE.matches(map, map.getTile(1, 0)));
        assertFalse(Feature.TREE.matches(map, map.getTile(4, 4)));
        assertTrue(Feature.ORE.matches(map, map.getTile(1, 0)));
        assertTrue(Feature.ORE.matches(map, map.getTile(2, 0)));
        assertTrue(Feature.ORE.matches(map, map.getTile(3, 0)));
        assertFalse(Feature.ORE.matches(map, map.getTile(0, 0)));
    }
}
