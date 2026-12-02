package com.feuerschvenger.perlinsedge.app.managers;

import com.feuerschvenger.perlinsedge.domain.entities.Player;
import com.feuerschvenger.perlinsedge.domain.entities.creatures.Creature;
import com.feuerschvenger.perlinsedge.domain.entities.creatures.Species;
import com.feuerschvenger.perlinsedge.domain.entities.creatures.TerrainGrid;
import com.feuerschvenger.perlinsedge.domain.world.fauna.FaunaSpawner;
import com.feuerschvenger.perlinsedge.domain.world.fauna.KeepOut;
import com.feuerschvenger.perlinsedge.domain.world.model.Tile;
import com.feuerschvenger.perlinsedge.domain.world.model.TileMap;
import com.feuerschvenger.perlinsedge.domain.world.model.TileType;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** The director tops up a species that fell below 60% of its start, one animal per interval, far from the player. */
class FaunaDirectorTest {
    /** The side of the test map, in tiles. */
    private static final int SIDE = 100;
    /** The tile column and row of the player, in a corner. */
    private static final int PLAYER_TILE = 10;
    /** The world seed of the tests. */
    private static final long SEED = 11L;
    /** How many rabbits a world starts with. */
    private static final int START_RABBITS = 10;
    /** How many boars the two species world starts with. */
    private static final int START_BOARS = 10;
    /** How many slimes the world with monsters holds. */
    private static final int SLIMES = 20;
    /** The rabbits a species keeps once topped up, which is the low share of its start count. */
    private static final long STABLE_RABBITS = Math.round(START_RABBITS * FaunaDirector.LOW_SHARE);
    /** The first tile column and row of the patch of grass the boars live on, inside the keep out of the player. */
    private static final int BOAR_PATCH_START = 12;
    /** The side of the patch of grass the boars live on, in tiles. */
    private static final int BOAR_PATCH_SIDE = 5;
    /** The ticks of a 60th of a second that add up to the interval. */
    private static final int TICKS_PER_INTERVAL = 1800;
    /** The length of one tick, a 60th of a second. */
    private static final double TICK_SECONDS = 1.0 / 60;
    /** One tick short of the interval. */
    private static final double JUST_BEFORE = FaunaDirector.INTERVAL_SECONDS - 0.1;
    /** The interval between two checks. */
    private static final double INTERVAL = FaunaDirector.INTERVAL_SECONDS;
    /** Enough intervals for a species to reach its stable count. */
    private static final int MANY_INTERVALS = 20;

    /** A world with ten rabbits, a player in a corner and a director that counted them. */
    private static final class World {
        /** The state that holds the creatures of the world. */
        private final GameStateManager state = new GameStateManager();
        /** The director under test. */
        private final FaunaDirector director = new FaunaDirector(state);
        /** The creatures the world started with. */
        private final List<Creature> originals;

        private World() {
            this(START_RABBITS, 0, 0);
        }

        private World(int rabbits, int boars, int slimes) {
            this(TerrainGrid.filled(SIDE, SIDE, TileType.GRASS), rabbits, boars, slimes);
        }

        private World(TileMap map, int rabbits, int boars, int slimes) {
            state.setCurrentMap(map);
            state.setPlayer(new Player(PLAYER_TILE, PLAYER_TILE));
            state.setWorldSeed(SEED);
            final var spawner = new FaunaSpawner(map, state.getCreatureOccupancy(), SEED);
            state.getCreatures().addAll(spawner.spawn(Species.RABBIT, rabbits, 0, KeepOut.NONE));
            state.getCreatures().addAll(spawner.spawn(Species.BOAR, boars, 0, KeepOut.NONE));
            state.getCreatures().addAll(spawner.spawn(Species.SLIME, slimes, 0, KeepOut.NONE));
            originals = new ArrayList<>(state.getCreatures());
            director.reset();
        }

        /** Removes the first rabbits, as a hunter would. */
        private void kill(int count) {
            kill(Species.RABBIT, count);
        }

        /** Removes the first animals of a species the world started with. */
        private void kill(Species species, int count) {
            final var victims = originals.stream().filter(c -> c.species() == species).limit(count).toList();
            for (var victim : victims) {
                state.getCreatures().remove(victim);
                state.getCreatureOccupancy().release(victim);
            }
        }

        private long rabbits() {
            return state.getCreatures().stream().filter(c -> c.species() == Species.RABBIT).count();
        }

        private List<Creature> newcomers() {
            return state.getCreatures().stream().filter(c -> !originals.contains(c)).toList();
        }
    }

    @Test
    void nothingSpawnsBeforeTheIntervalIsOver() {
        final var world = new World();
        world.kill(5);

        world.director.update(JUST_BEFORE);

        assertEquals(START_RABBITS - 5, world.rabbits());
    }

    @Test
    void oneAnimalSpawnsWhenTheIntervalIsOverAndTheSpeciesIsLow() {
        final var world = new World();
        world.kill(5);

        world.director.update(INTERVAL);

        assertEquals(START_RABBITS - 4, world.rabbits());
    }

    @Test
    void theIntervalCountsAcrossManySmallTicks() {
        final var world = new World();
        world.kill(5);

        // 1800 ticks of a 60th of a second add up to a hair under the interval in floating point
        for (var tick = 0; tick <= TICKS_PER_INTERVAL; tick++) {
            world.director.update(TICK_SECONDS);
        }

        assertEquals(START_RABBITS - 4, world.rabbits());
    }

    @Test
    void aSpeciesAtExactlySixtyPercentIsLeftAlone() {
        final var world = new World();
        world.kill(4);

        world.director.update(INTERVAL);

        assertEquals(START_RABBITS - 4, world.rabbits());
    }

    @Test
    void repopulationStopsAtSixtyPercentAndNeverPassesTheStartCount() {
        final var world = new World();
        world.kill(START_RABBITS);

        for (var round = 0; round < MANY_INTERVALS; round++) {
            world.director.update(INTERVAL);
            assertTrue(world.rabbits() <= START_RABBITS);
        }

        assertEquals(STABLE_RABBITS, world.rabbits());
    }

    @Test
    void everyNewAnimalAppearsAtLeastThirtyTwoTilesFromThePlayer() {
        final var world = new World();
        world.kill(START_RABBITS);

        for (var round = 0; round < MANY_INTERVALS; round++) {
            world.director.update(INTERVAL);
        }

        assertEquals(STABLE_RABBITS, world.newcomers().size());
        for (var animal : world.newcomers()) {
            final double distance = Math.hypot(animal.getCurrentTileX() - PLAYER_TILE,
                    animal.getCurrentTileY() - PLAYER_TILE);
            assertTrue(distance >= FaunaDirector.MIN_PLAYER_DISTANCE_TILES, "an animal appeared " + distance + " away");
        }
    }

    @Test
    void aNewAnimalHoldsItsTileInTheOccupancy() {
        final var world = new World();
        world.kill(START_RABBITS);

        world.director.update(INTERVAL);

        final var born = world.newcomers().get(0);
        assertSame(born, world.state.getCreatureOccupancy().ownerOf(born.getCurrentTileX(), born.getCurrentTileY()));
    }

    @Test
    void aSpeciesThatStartedWithNoAnimalsIsNeverToppedUp() {
        final var world = new World();
        world.kill(START_RABBITS);

        for (var round = 0; round < MANY_INTERVALS; round++) {
            world.director.update(INTERVAL);
        }

        assertTrue(world.state.getCreatures().stream().allMatch(c -> c.species() == Species.RABBIT));
    }

    @Test
    void resetTakesTheAnimalsOnTheMapAsTheNewStartAndRestartsTheClock() {
        final var world = new World();
        world.kill(5);
        world.director.update(JUST_BEFORE);

        world.director.reset();
        world.director.update(INTERVAL);
        assertEquals(START_RABBITS - 5, world.rabbits(), "five of five is not below sixty percent");

        world.kill(8);
        world.director.update(JUST_BEFORE);
        assertEquals(START_RABBITS - 8, world.rabbits(), "the clock began again at the reset");
        world.director.update(INTERVAL - JUST_BEFORE);
        assertEquals(START_RABBITS - 7, world.rabbits(), "two of five is below sixty percent");
    }

    @Test
    void theSameWorldRepopulatesOnTheSameTiles() {
        final var first = new World();
        final var second = new World();
        first.kill(START_RABBITS);
        second.kill(START_RABBITS);

        for (var round = 0; round < MANY_INTERVALS; round++) {
            first.director.update(INTERVAL);
            second.director.update(INTERVAL);
        }

        final var firstSpots = first.newcomers().stream().map(c -> c.getCurrentTileX() + "," + c.getCurrentTileY());
        final var secondSpots = second.newcomers().stream().map(c -> c.getCurrentTileX() + "," + c.getCurrentTileY());
        assertEquals(firstSpots.toList(), secondSpots.toList());
    }

    @Test
    void onlyTheLowestSpeciesIsToppedUpInAnInterval() {
        final var world = new World(START_RABBITS, START_BOARS, 0);
        world.kill(Species.RABBIT, 5);
        world.kill(Species.BOAR, 8);

        world.director.update(INTERVAL);

        assertEquals(1, world.newcomers().size(), "one placement per interval");
        assertEquals(Species.BOAR, world.newcomers().get(0).species(), "the boars are at 20%, the rabbits at 50%");
    }

    @Test
    void theOtherLowSpeciesFollowsOnceTheLowestHasCaughtUp() {
        final var world = new World(START_RABBITS, START_BOARS, 0);
        world.kill(Species.RABBIT, 5);
        world.kill(Species.BOAR, 6);

        world.director.update(INTERVAL);
        world.director.update(INTERVAL);

        final var species = world.newcomers().stream().map(Creature::species).toList();
        assertEquals(List.of(Species.BOAR, Species.RABBIT), species, "boars at 40% go first, then rabbits at 50%");
    }

    @Test
    void aLowSpeciesWithNoFreeTileDoesNotBlockTheOtherLowSpecies() {
        final var map = TerrainGrid.filled(SIDE, SIDE, TileType.SAND);
        for (var x = BOAR_PATCH_START; x < BOAR_PATCH_START + BOAR_PATCH_SIDE; x++) {
            for (var y = BOAR_PATCH_START; y < BOAR_PATCH_START + BOAR_PATCH_SIDE; y++) {
                map.setTile(x, y, new Tile(x, y, TileType.GRASS));
            }
        }
        final var world = new World(map, START_RABBITS, START_BOARS, 0);
        world.kill(Species.RABBIT, 5);
        world.kill(Species.BOAR, 8);

        world.director.update(INTERVAL);

        assertEquals(1, world.newcomers().size(), "one placement per interval");
        assertEquals(Species.RABBIT, world.newcomers().get(0).species(),
                "the boar patch lies inside the keep out, so the rabbits are served");
    }

    @Test
    void monstersAreNeitherCountedNorToppedUp() {
        final var world = new World(START_RABBITS, 0, SLIMES);
        world.kill(5);

        world.director.update(INTERVAL);

        assertEquals(1, world.newcomers().size());
        assertEquals(Species.RABBIT, world.newcomers().get(0).species());
        assertEquals(SLIMES, world.state.getCreatures().stream().filter(c -> c.species() == Species.SLIME).count());
    }

    @Test
    void clearingTheDirectorStopsTheTopUpUntilTheNextReset() {
        final var world = new World();
        world.kill(5);

        world.director.clear();
        world.director.update(INTERVAL);
        assertEquals(START_RABBITS - 5, world.rabbits());

        world.director.reset();
        world.kill(8);
        world.director.update(INTERVAL);
        assertEquals(START_RABBITS - 7, world.rabbits(), "two of the five counted at the reset is low again");
    }

    @Test
    void anUpdateBeforeAnyResetDoesNothingInsteadOfFailing() {
        final var state = new GameStateManager();
        state.setCurrentMap(TerrainGrid.filled(SIDE, SIDE, TileType.GRASS));
        state.setPlayer(new Player(PLAYER_TILE, PLAYER_TILE));
        final var director = new FaunaDirector(state);

        assertDoesNotThrow(() -> director.update(INTERVAL));

        assertTrue(state.getCreatures().isEmpty());
    }

    @Test
    void withoutAPlayerOrAMapTheDirectorDoesNothing() {
        final var world = new World();
        world.kill(5);
        world.state.setPlayer(null);

        world.director.update(INTERVAL);
        world.state.setCurrentMap(null);
        world.director.update(INTERVAL);

        assertEquals(START_RABBITS - 5, world.rabbits());
    }
}
