package com.feuerschvenger.perlinsedge.domain.world.fauna;

import com.feuerschvenger.perlinsedge.domain.entities.animals.Rabbit;
import com.feuerschvenger.perlinsedge.domain.entities.buildings.BuildingFactory;
import com.feuerschvenger.perlinsedge.domain.entities.buildings.BuildingType;
import com.feuerschvenger.perlinsedge.domain.entities.creatures.Creature;
import com.feuerschvenger.perlinsedge.domain.entities.creatures.Species;
import com.feuerschvenger.perlinsedge.domain.entities.creatures.TerrainGrid;
import com.feuerschvenger.perlinsedge.domain.pathfinding.CreatureOccupancy;
import com.feuerschvenger.perlinsedge.domain.world.model.TileMap;
import com.feuerschvenger.perlinsedge.domain.world.model.TileType;
import org.junit.jupiter.api.Test;

import java.util.HashSet;
import java.util.List;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** The spawner places creatures on free tiles of their habitat, outside the keep out, from a seed, and no more than fit. */
class FaunaSpawnerTest {
    /** The side of the test map, in tiles. */
    private static final int SIDE = 40;
    /** The world seed of the tests. */
    private static final long SEED = 7L;
    /** How many creatures a test asks for. */
    private static final int RABBITS = 12;

    /** A tile of a creature, so tiles compare by value in sets and lists. */
    private record Spot(int x, int y) {
    }

    /** Lists where the creatures stand, in the order they were placed. */
    private static List<Spot> spotsOf(List<Creature> creatures) {
        return creatures.stream().map(c -> new Spot(c.getCurrentTileX(), c.getCurrentTileY())).toList();
    }

    /** Builds a spawner on a map with an empty occupancy. */
    private static FaunaSpawner spawnerOn(TileMap map, long seed) {
        return new FaunaSpawner(map, new CreatureOccupancy(), seed);
    }

    @Test
    void itPlacesTheCountOnDistinctTilesOfTheHabitat() {
        final var map = TerrainGrid.filled(SIDE, SIDE, TileType.GRASS);

        final var rabbits = spawnerOn(map, SEED).spawn(Species.RABBIT, RABBITS, 0, KeepOut.NONE);

        assertEquals(RABBITS, rabbits.size());
        assertEquals(RABBITS, new HashSet<>(spotsOf(rabbits)).size(), "two rabbits share a tile");
        for (var rabbit : rabbits) {
            assertInstanceOf(Rabbit.class, rabbit);
            assertEquals(Species.RABBIT, rabbit.species());
        }
    }

    @Test
    void itBuildsTheCreaturesOfTheSpeciesAskedFor() {
        final var map = TerrainGrid.filled(SIDE, SIDE, TileType.GRASS);

        final var slimes = spawnerOn(map, SEED).spawn(Species.SLIME, RABBITS, 0, KeepOut.NONE);

        assertEquals(RABBITS, slimes.size());
        assertTrue(slimes.stream().allMatch(c -> c.species() == Species.SLIME && c.isHostile()));
    }

    @Test
    void itLeavesTheKeepOutDiscClear() {
        final var map = TerrainGrid.filled(SIDE, SIDE, TileType.GRASS);
        final var keepOut = new KeepOut(SIDE / 2, SIDE / 2, SIDE / 2.0);

        final var rabbits = spawnerOn(map, SEED).spawn(Species.RABBIT, RABBITS, 0, keepOut);

        assertEquals(RABBITS, rabbits.size());
        for (var spot : spotsOf(rabbits)) {
            assertTrue(Math.hypot(spot.x() - SIDE / 2.0, spot.y() - SIDE / 2.0) >= SIDE / 2.0,
                    "a rabbit stands inside the keep out at " + spot);
        }
    }

    @Test
    void aTileHeldByAnotherCreatureIsNeverTaken() {
        final var map = TerrainGrid.filled(SIDE, SIDE, TileType.GRASS);
        final var occupancy = new CreatureOccupancy();
        final var spawner = new FaunaSpawner(map, occupancy, SEED);

        final var first = spawner.spawn(Species.RABBIT, RABBITS, 0, KeepOut.NONE);
        final var second = spawner.spawn(Species.BOAR, RABBITS, 0, KeepOut.NONE);

        final var all = new HashSet<>(spotsOf(first));
        all.addAll(spotsOf(second));
        assertEquals(first.size() + second.size(), all.size(), "a boar took the tile of a rabbit");
    }

    @Test
    void aHabitatThatIsTooSmallEndsInFewerCreaturesNotAnError() {
        final var map = TerrainGrid.of(
                "mmmmm",
                "mgggm",
                "mgggm",
                "mgggm",
                "mmmmm");

        final var rabbits = spawnerOn(map, SEED).spawn(Species.RABBIT, RABBITS, 0, KeepOut.NONE);

        assertEquals(9, rabbits.size());
    }

    @Test
    void aTileWithoutRoomToMoveIsNotUsed() {
        final var map = TerrainGrid.of(
                "mmmmm",
                "mmgmm",
                "mmgmm",
                "mmmmm");

        final var rabbits = spawnerOn(map, SEED).spawn(Species.RABBIT, RABBITS, 0, KeepOut.NONE);

        assertTrue(rabbits.isEmpty(), "a two tile corridor gives each end one open neighbour");
    }

    @Test
    void aSpeciesWithNoHabitatOnTheMapSpawnsNothing() {
        final var map = TerrainGrid.filled(SIDE, SIDE, TileType.GRASS);

        final var frogs = spawnerOn(map, SEED).spawn(Species.FROG, RABBITS, 0, KeepOut.NONE);

        assertTrue(frogs.isEmpty());
    }

    @Test
    void aCountOfZeroOrLessSpawnsNothing() {
        final var map = TerrainGrid.filled(SIDE, SIDE, TileType.GRASS);
        final var spawner = spawnerOn(map, SEED);

        assertTrue(spawner.spawn(Species.RABBIT, 0, 0, KeepOut.NONE).isEmpty());
        assertTrue(spawner.spawn(Species.RABBIT, -1, 0, KeepOut.NONE).isEmpty());
    }

    @Test
    void ducksAndFrogsStayAtTheWater() {
        final var map = TerrainGrid.of(
                "DDDDDDDDDD",
                "DssssssssD",
                "DsccccccsD",
                "DcgggggggD",
                "DcgwwwwggD",
                "DcgwwwwggD",
                "DcggggggcD",
                "DDDDDDDDDD");

        final var ducks = spawnerOn(map, SEED).spawn(Species.DUCK, 10, 0, KeepOut.NONE);
        final var frogs = spawnerOn(map, SEED).spawn(Species.FROG, 10, 0, KeepOut.NONE);

        assertFalse(ducks.isEmpty());
        assertFalse(frogs.isEmpty());
        for (var duck : ducks) {
            assertTrue(Species.DUCK.habitat().accepts(map, duck.getCurrentTileX(), duck.getCurrentTileY()));
        }
        for (var frog : frogs) {
            assertTrue(Species.FROG.habitat().accepts(map, frog.getCurrentTileX(), frog.getCurrentTileY()));
        }
    }

    @Test
    void theSameSeedGivesTheSameTilesInTheSameOrder() {
        final var map = TerrainGrid.filled(SIDE, SIDE, TileType.GRASS);

        final var first = spawnerOn(map, SEED).spawn(Species.RABBIT, RABBITS, 0, KeepOut.NONE);
        final var second = spawnerOn(map, SEED).spawn(Species.RABBIT, RABBITS, 0, KeepOut.NONE);

        assertEquals(spotsOf(first), spotsOf(second));
    }

    @Test
    void anotherWorldSeedGivesOtherTiles() {
        final var map = TerrainGrid.filled(SIDE, SIDE, TileType.GRASS);

        final var first = spawnerOn(map, SEED).spawn(Species.RABBIT, RABBITS, 0, KeepOut.NONE);
        final var second = spawnerOn(map, SEED + 1).spawn(Species.RABBIT, RABBITS, 0, KeepOut.NONE);

        assertNotEquals(spotsOf(first), spotsOf(second));
    }

    @Test
    void spawnOnePlacesOneCreatureOnAFreeHabitatTileOutsideTheKeepOutAndHoldsIt() {
        final var map = TerrainGrid.filled(SIDE, SIDE, TileType.GRASS);
        final var occupancy = new CreatureOccupancy();
        final var keepOut = new KeepOut(SIDE / 2, SIDE / 2, SIDE / 2.0);

        final var rabbit = new FaunaSpawner(map, occupancy, SEED).spawnOne(Species.RABBIT, 0, keepOut).orElseThrow();

        assertEquals(Species.RABBIT, rabbit.species());
        assertFalse(keepOut.contains(rabbit.getCurrentTileX(), rabbit.getCurrentTileY()));
        assertSame(rabbit, occupancy.ownerOf(rabbit.getCurrentTileX(), rabbit.getCurrentTileY()));
    }

    @Test
    void spawnOneGivesTheSameTileForTheSameSeedAndSpawnIndexAndAnotherForAnotherIndex() {
        final var map = TerrainGrid.filled(SIDE, SIDE, TileType.GRASS);

        final var first = spawnerOn(map, SEED).spawnOne(Species.RABBIT, 3, KeepOut.NONE).orElseThrow();
        final var second = spawnerOn(map, SEED).spawnOne(Species.RABBIT, 3, KeepOut.NONE).orElseThrow();
        final var other = spawnerOn(map, SEED).spawnOne(Species.RABBIT, 4, KeepOut.NONE).orElseThrow();

        assertEquals(spotsOf(List.of(first)), spotsOf(List.of(second)));
        assertNotEquals(spotsOf(List.of(first)), spotsOf(List.of(other)));
    }

    @Test
    void spawnOneSkipsTilesHeldByOthersAndEndsEmptyWhenNoTileIsFree() {
        final var map = TerrainGrid.of(
                "mmmmm",
                "mgggm",
                "mgggm",
                "mgggm",
                "mmmmm");
        final var spawner = spawnerOn(map, SEED);

        final var spots = new HashSet<Spot>();
        for (var index = 0; index < 9; index++) {
            spots.addAll(spotsOf(List.of(spawner.spawnOne(Species.RABBIT, index, KeepOut.NONE).orElseThrow())));
        }

        assertEquals(9, spots.size(), "every call took a tile no one held");
        assertTrue(spawner.spawnOne(Species.RABBIT, 9, KeepOut.NONE).isEmpty());
    }

    @Test
    void spawnOneNeverLandsOnATileThatWasBuiltOnAfterTheHabitatWasCached() {
        final var map = TerrainGrid.of(
                "mmmmm",
                "mgggm",
                "mgggm",
                "mgggm",
                "mmmmm");
        final var spawner = spawnerOn(map, SEED);
        spawner.prepare(Species.RABBIT);
        map.getTile(1, 1).setBuilding(BuildingFactory.create(BuildingType.STANDING_TORCH, 1, 1));
        map.getTile(2, 2).setFloor(BuildingFactory.create(BuildingType.BRIDGE, 2, 2));

        final var spots = new HashSet<Spot>();
        for (var index = 0; index < 7; index++) {
            spots.addAll(spotsOf(List.of(spawner.spawnOne(Species.RABBIT, index, KeepOut.NONE).orElseThrow())));
        }

        assertEquals(7, spots.size());
        assertFalse(spots.contains(new Spot(1, 1)), "a rabbit stands on a building");
        assertFalse(spots.contains(new Spot(2, 2)), "a rabbit stands on a bridge");
        assertTrue(spawner.spawnOne(Species.RABBIT, 7, KeepOut.NONE).isEmpty());
    }

    @Test
    void spawnOneOfASpeciesWithNoHabitatIsEmpty() {
        final var map = TerrainGrid.filled(SIDE, SIDE, TileType.GRASS);

        assertTrue(spawnerOn(map, SEED).spawnOne(Species.FROG, 0, KeepOut.NONE).isEmpty());
    }

    @Test
    void theHabitatTilesAreFoundOnceAndKeptWhenPrepared() {
        final var map = TerrainGrid.filled(SIDE, SIDE, TileType.GRASS);
        final var spawner = spawnerOn(map, SEED);

        spawner.prepare(Species.RABBIT);
        spawner.prepare(Species.RABBIT);

        assertEquals(RABBITS, spawner.spawn(Species.RABBIT, RABBITS, 0, KeepOut.NONE).size());
    }

    @Test
    void theSeedOfAShuffleDiffersPerSpeciesAndPerSpawnIndex() {
        final Set<Long> seeds = new HashSet<>();
        for (var species : Species.values()) {
            seeds.add(FaunaSpawner.seedFor(SEED, species, 0));
        }
        seeds.add(FaunaSpawner.seedFor(SEED, Species.RABBIT, 1));

        assertEquals(Species.values().length + 1, seeds.size());
        assertEquals(FaunaSpawner.seedFor(SEED, Species.RABBIT, 0), FaunaSpawner.seedFor(SEED, Species.RABBIT, 0));
    }
}
