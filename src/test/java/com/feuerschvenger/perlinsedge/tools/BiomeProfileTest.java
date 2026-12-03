package com.feuerschvenger.perlinsedge.tools;

import com.feuerschvenger.perlinsedge.domain.world.model.MapType;
import com.feuerschvenger.perlinsedge.domain.world.model.TileMap;
import com.feuerschvenger.perlinsedge.domain.world.model.TileType;
import com.feuerschvenger.perlinsedge.tools.BiomeProfile.Target;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class BiomeProfileTest {

    private static final int SIZE = 10;
    private static final double DELTA = 1e-9;

    private static Composition of(TileMap map) {
        return Maps.measure(map);
    }

    @Test
    void aShareAtTheIdealIsFullyCloseAndFadesToNothingAtTheIdealAwayFromIt() {
        final var target = new Target(Feature.WATER, 0.5, 1);

        assertEquals(1.0, target.closeness(0.5), DELTA);
        assertEquals(0.5, target.closeness(0.25), DELTA);
        assertEquals(0.0, target.closeness(0.0), DELTA);
        assertEquals(0.0, target.closeness(1.0), DELTA);
    }

    @Test
    void aSmallIdealStillToleratesTheMinimumDistance() {
        final var target = new Target(Feature.TREE, 0.0, 1);

        assertEquals(0.5, target.closeness(BiomeProfile.MIN_TOLERANCE / 2), DELTA);
        assertEquals(0.0, target.closeness(BiomeProfile.MIN_TOLERANCE), DELTA);
    }

    @Test
    void aViewCloserToTheIdealScoresHigher() {
        final var profile = BiomeProfile.of(new Target(Feature.WATER, 0.3, 1));
        final var some = Maps.filled(SIZE, SIZE, TileType.GRASS);
        Maps.paint(some, 0, 0, 5, TileType.DEEP_WATER);
        final var none = Maps.filled(SIZE, SIZE, TileType.GRASS);

        assertTrue(profile.score(of(some)) > profile.score(of(none)));
    }

    @Test
    void theHeavierTargetDecidesBetweenTwoViews() {
        final var profile = BiomeProfile.of(new Target(Feature.WATER, 0.25, 5), new Target(Feature.SAND, 0.25, 1));
        final var water = Maps.filled(SIZE, SIZE, TileType.GRASS);
        Maps.paint(water, 0, 0, 5, TileType.DEEP_WATER);
        final var sand = Maps.filled(SIZE, SIZE, TileType.GRASS);
        Maps.paint(sand, 0, 0, 5, TileType.SAND);

        assertTrue(profile.score(of(water)) > profile.score(of(sand)));
    }

    @Test
    void aUniformViewIsMarkedDown() {
        final var profile = BiomeProfile.of(new Target(Feature.GRASS, 1.0, 1));
        final var uniform = Maps.filled(SIZE, SIZE, TileType.GRASS);
        final var mixed = Maps.filled(SIZE, SIZE, TileType.GRASS);
        Maps.paint(mixed, 0, 0, 2, TileType.SAND);

        assertEquals(1.0 - BiomeProfile.UNIFORM_PENALTY, profile.score(of(uniform)), DELTA);
        assertTrue(profile.score(of(mixed)) > profile.score(of(uniform)) - DELTA);
    }

    @Test
    void aViewOverTheEdgeIsMarkedDownInProportionToTheOverhang() {
        final var profile = BiomeProfile.of(new Target(Feature.GRASS, 0.5, 1));
        final var map = Maps.filled(SIZE, SIZE, TileType.GRASS);
        Maps.paint(map, 0, 0, 5, TileType.SAND);
        final var tiles = Maps.tilesOf(map);

        final var inside = profile.score(new Composition(map, tiles, tiles.size()));
        final var hanging = profile.score(new Composition(map, tiles, tiles.size() * 2));

        assertEquals(BiomeProfile.OUTSIDE_PENALTY * 0.5, inside - hanging, DELTA);
    }

    @Test
    void aProfileWithNoTargetIsRefused() {
        assertThrows(IllegalArgumentException.class, () -> new BiomeProfile(List.of()));
    }

    @Test
    void aTargetNeedsAShareAndAPositiveWeight() {
        assertThrows(IllegalArgumentException.class, () -> new Target(Feature.WATER, -0.1, 1));
        assertThrows(IllegalArgumentException.class, () -> new Target(Feature.WATER, 1.1, 1));
        assertThrows(IllegalArgumentException.class, () -> new Target(Feature.WATER, 0.5, 0));
    }

    @ParameterizedTest
    @EnumSource(MapType.class)
    void everyMapTypeHasAProfile(MapType type) {
        assertFalse(BiomeProfiles.of(type).targets().isEmpty());
    }

    @Test
    void theSignatureOfEachTypeIsInItsProfile() {
        assertTrue(hasFeature(MapType.ISLANDS, Feature.WATER));
        assertTrue(hasFeature(MapType.RIVERS, Feature.RIVER));
        assertTrue(hasFeature(MapType.SWAMP, Feature.SWAMP));
        assertTrue(hasFeature(MapType.MOUNTAINOUS, Feature.MOUNTAIN));
        assertTrue(hasFeature(MapType.DESERT, Feature.SAND));
        assertTrue(hasFeature(MapType.TUNDRA, Feature.SNOW));
        assertTrue(hasFeature(MapType.DENSE_FOREST, Feature.TREE));
    }

    private static boolean hasFeature(MapType type, Feature feature) {
        return BiomeProfiles.of(type).targets().stream().anyMatch(target -> target.feature() == feature);
    }
}
