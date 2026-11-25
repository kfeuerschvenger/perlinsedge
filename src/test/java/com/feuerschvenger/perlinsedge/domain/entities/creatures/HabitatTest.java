package com.feuerschvenger.perlinsedge.domain.entities.creatures;

import com.feuerschvenger.perlinsedge.domain.entities.buildings.BuildingFactory;
import com.feuerschvenger.perlinsedge.domain.entities.buildings.BuildingType;
import com.feuerschvenger.perlinsedge.domain.world.model.Resource;
import com.feuerschvenger.perlinsedge.domain.world.model.ResourceType;
import com.feuerschvenger.perlinsedge.domain.world.model.TileMap;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** The tile masks of the habitats: terrain, nearness to water or land, and what stands on the tile. */
class HabitatTest {
    /** Land of every kind inside deep water, so no shallow water or river is near any of it. */
    private static final TileMap TERRAIN = TerrainGrid.of(
            "DDDDDDDDDD",
            "DgfnoDDDDD",
            "DkwaDDDDDD",
            "DbimDDDDDD",
            "DDDDDDDDDD");

    @Test
    void openLandIsWalkableLandExceptBeachAndIce() {
        for (int x = 1; x <= 4; x++) {
            assertTrue(Habitat.OPEN_LAND.accepts(TERRAIN, x, 1), "grass, forest, savanna, snow at " + x);
        }
        assertTrue(Habitat.OPEN_LAND.accepts(TERRAIN, 1, 2), "rocky ground");
        assertTrue(Habitat.OPEN_LAND.accepts(TERRAIN, 2, 2), "swamp");
        assertTrue(Habitat.OPEN_LAND.accepts(TERRAIN, 3, 2), "sand");
        assertFalse(Habitat.OPEN_LAND.accepts(TERRAIN, 1, 3), "beach");
        assertFalse(Habitat.OPEN_LAND.accepts(TERRAIN, 2, 3), "ice");
        assertFalse(Habitat.OPEN_LAND.accepts(TERRAIN, 3, 3), "mountain");
        assertFalse(Habitat.OPEN_LAND.accepts(TERRAIN, 0, 0), "deep water");
    }

    @Test
    void woodlandIsTheSixTerrainsOfTheBoarOnly() {
        assertTrue(Habitat.WOODLAND.accepts(TERRAIN, 1, 1), "grass");
        assertTrue(Habitat.WOODLAND.accepts(TERRAIN, 2, 1), "forest");
        assertTrue(Habitat.WOODLAND.accepts(TERRAIN, 3, 1), "savanna");
        assertTrue(Habitat.WOODLAND.accepts(TERRAIN, 4, 1), "snow");
        assertTrue(Habitat.WOODLAND.accepts(TERRAIN, 1, 2), "rocky ground");
        assertTrue(Habitat.WOODLAND.accepts(TERRAIN, 2, 2), "swamp");
        assertFalse(Habitat.WOODLAND.accepts(TERRAIN, 3, 2), "sand");
        assertFalse(Habitat.WOODLAND.accepts(TERRAIN, 1, 3), "beach");
        assertFalse(Habitat.WOODLAND.accepts(TERRAIN, 2, 3), "ice");
        assertFalse(Habitat.WOODLAND.accepts(TERRAIN, 3, 3), "mountain");
    }

    @Test
    void anywhereIsWhatThePlayerCanWalkOn() {
        assertTrue(Habitat.ANYWHERE.accepts(TERRAIN, 1, 3), "beach");
        assertTrue(Habitat.ANYWHERE.accepts(TERRAIN, 2, 3), "ice");
        assertFalse(Habitat.ANYWHERE.accepts(TERRAIN, 3, 3), "mountain");
        assertFalse(Habitat.ANYWHERE.accepts(TERRAIN, 0, 0), "deep water");
    }

    @Test
    void watersideIsWaterNearLandAndLandThatTouchesWater() {
        final TileMap map = TerrainGrid.of(
                "ggDDDDDDD",
                "ggsDDDDDD",
                "ggrcDDDDD",
                "ggDDDDDDD");

        assertTrue(Habitat.WATERSIDE.accepts(map, 2, 1), "shallow water next to land");
        assertTrue(Habitat.WATERSIDE.accepts(map, 2, 2), "river next to land");
        assertTrue(Habitat.WATERSIDE.accepts(map, 3, 2), "coast two tiles from land");
        assertFalse(Habitat.WATERSIDE.accepts(map, 3, 0), "deep water is never a duck's");
        assertTrue(Habitat.WATERSIDE.accepts(map, 1, 1), "land touching water");
        assertFalse(Habitat.WATERSIDE.accepts(map, 0, 1), "land two tiles from water");
    }

    @Test
    void watersideRefusesWaterFarFromLand() {
        final TileMap map = TerrainGrid.of(
                "gssssss",
                "gssssss",
                "gssssss");

        assertTrue(Habitat.WATERSIDE.accepts(map, 2, 1), "two tiles from land");
        assertFalse(Habitat.WATERSIDE.accepts(map, 3, 1), "three tiles from land");
        assertFalse(Habitat.WATERSIDE.accepts(map, 6, 1), "far from land");
    }

    @Test
    void wetlandIsSwampAndTheTilesOneStepFromWater() {
        final TileMap map = TerrainGrid.of(
                "wggggsD",
                "gggggsD",
                "gggggsD");

        assertTrue(Habitat.WETLAND.accepts(map, 0, 0), "swamp far from any water");
        assertTrue(Habitat.WETLAND.accepts(map, 4, 1), "grass next to water");
        assertFalse(Habitat.WETLAND.accepts(map, 3, 1), "grass two tiles from water");
        assertTrue(Habitat.WETLAND.accepts(map, 5, 1), "shallow water next to water");
        assertFalse(Habitat.WETLAND.accepts(map, 6, 1), "deep water");
    }

    @ParameterizedTest
    @EnumSource(Habitat.class)
    void noHabitatAcceptsATileOutsideTheMap(Habitat habitat) {
        final TileMap map = TerrainGrid.of("ggg", "ggg", "ggg");

        assertFalse(habitat.accepts(map, -1, 1));
        assertFalse(habitat.accepts(map, 1, -1));
        assertFalse(habitat.accepts(map, 3, 1));
        assertFalse(habitat.accepts(map, 1, 3));
    }

    @ParameterizedTest
    @EnumSource(Habitat.class)
    void noHabitatAcceptsATileThatHoldsAResource(Habitat habitat) {
        final TileMap map = TerrainGrid.of("sgs", "sgs", "sgs");
        assertTrue(habitat.accepts(map, 1, 1), "precondition: the tile is open to every habitat");

        map.getTile(1, 1).setWorldResource(new Resource(ResourceType.TREE, 1));

        assertFalse(habitat.accepts(map, 1, 1), "a tree stands there");
    }

    @ParameterizedTest
    @EnumSource(Habitat.class)
    void noHabitatAcceptsATileWithABridgeOnIt(Habitat habitat) {
        final TileMap map = TerrainGrid.of("ggg", "sss", "ggg");
        final var water = map.getTile(1, 1);
        water.setFloor(BuildingFactory.create(BuildingType.BRIDGE, 1, 1));
        assertTrue(water.isWalkable(), "precondition: the bridge makes the water walkable");

        assertFalse(habitat.accepts(map, 1, 1), "animals do not use bridges");
    }

    @ParameterizedTest
    @EnumSource(Habitat.class)
    void noHabitatAcceptsALandTileWithABridgeOrABuildingOnIt(Habitat habitat) {
        final TileMap map = TerrainGrid.of("sgs", "sgs", "sgs");
        assertTrue(habitat.accepts(map, 1, 1), "precondition: the tile is open to every habitat");

        map.getTile(1, 1).setFloor(BuildingFactory.create(BuildingType.BRIDGE, 1, 1));

        assertFalse(habitat.accepts(map, 1, 1), "a floor lies there");
    }

    @Test
    void onlyTheWatersideRunsToWaterAndOnlyOnAWaterTile() {
        final TileMap map = TerrainGrid.of("gsg");

        final int landPreference = Habitat.WATERSIDE.fleePreference(map, 0, 0);

        assertTrue(Habitat.WATERSIDE.fleePreference(map, 1, 0) > landPreference, "water beats land");
        for (Habitat habitat : Habitat.values()) {
            if (habitat != Habitat.WATERSIDE) {
                assertEquals(landPreference, habitat.fleePreference(map, 1, 0), habitat.name());
            }
        }
    }

    @ParameterizedTest
    @EnumSource(Habitat.class)
    void aStrandedCreatureMayStepOnABridgeButNotOnAResourceOrASolidBuilding(Habitat habitat) {
        final TileMap map = TerrainGrid.of("sgs", "sgs", "sgs", "sss");
        map.getTile(1, 0).setFloor(BuildingFactory.create(BuildingType.BRIDGE, 1, 0));
        map.getTile(1, 1).setWorldResource(new Resource(ResourceType.TREE, 1));
        map.getTile(1, 2).setBuilding(BuildingFactory.create(BuildingType.CHEST, 1, 2));

        assertTrue(habitat.acceptsWhenStranded(map, 1, 0), "a bridge");
        assertFalse(habitat.acceptsWhenStranded(map, 1, 1), "a tree");
        assertFalse(habitat.acceptsWhenStranded(map, 1, 2), "a chest");
        assertFalse(habitat.acceptsWhenStranded(map, -1, 0), "outside the map");
    }

    @Test
    void aStrandedCreatureStillAcceptsTheTilesOfItsOwnHabitat() {
        final TileMap map = TerrainGrid.of("ggg", "gsg", "ggg");

        assertTrue(Habitat.WATERSIDE.acceptsWhenStranded(map, 1, 1), "water the duck swims on");
        assertFalse(Habitat.ANYWHERE.acceptsWhenStranded(map, 1, 1), "water nobody can walk on");
    }
}
