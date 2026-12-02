package com.feuerschvenger.perlinsedge.app.managers;

import com.feuerschvenger.perlinsedge.domain.entities.Player;
import com.feuerschvenger.perlinsedge.domain.entities.creatures.Creature;
import com.feuerschvenger.perlinsedge.domain.entities.creatures.Species;
import com.feuerschvenger.perlinsedge.domain.entities.creatures.TerrainGrid;
import com.feuerschvenger.perlinsedge.domain.world.fauna.FaunaSpawner;
import com.feuerschvenger.perlinsedge.domain.world.fauna.KeepOut;
import com.feuerschvenger.perlinsedge.domain.world.model.TileType;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** The director tops up a species that fell below 60% of its start, one animal per interval, far from the player. */
class FaunaDirectorTest {
    private static final int SIDE = 100;
    private static final int PLAYER_TILE = 10;
    private static final long SEED = 11L;
    private static final int START_RABBITS = 10;
    /** One tick short of the interval, and the interval. */
    private static final double JUST_BEFORE = FaunaDirector.INTERVAL_SECONDS - 0.1;
    private static final double INTERVAL = FaunaDirector.INTERVAL_SECONDS;
    private static final int MANY_INTERVALS = 20;

    /** A world with ten rabbits, a player in a corner and a director that counted them. */
    private static final class World {
        private final GameStateManager state = new GameStateManager();
        private final FaunaDirector director = new FaunaDirector(state);
        private final List<Creature> originals;

        private World() {
            final var map = TerrainGrid.filled(SIDE, SIDE, TileType.GRASS);
            state.setCurrentMap(map);
            state.setPlayer(new Player(PLAYER_TILE, PLAYER_TILE));
            state.setWorldSeed(SEED);
            final var spawner = new FaunaSpawner(map, state.getCreatureOccupancy(), SEED);
            state.getCreatures().addAll(spawner.spawn(Species.RABBIT, START_RABBITS, 0, KeepOut.NONE));
            originals = new ArrayList<>(state.getCreatures());
            director.reset();
        }

        /** Removes the first rabbits, as a hunter would. */
        private void kill(int count) {
            for (var i = 0; i < count; i++) {
                final var victim = originals.get(i);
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
        for (var tick = 0; tick < 1801; tick++) {
            world.director.update(1.0 / 60);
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

        assertEquals(6, world.rabbits());
    }

    @Test
    void everyNewAnimalAppearsAtLeastThirtyTwoTilesFromThePlayer() {
        final var world = new World();
        world.kill(START_RABBITS);

        for (var round = 0; round < MANY_INTERVALS; round++) {
            world.director.update(INTERVAL);
        }

        assertEquals(6, world.newcomers().size());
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
