package com.feuerschvenger.perlinsedge.app.managers;

import com.feuerschvenger.perlinsedge.config.AppConfig;
import com.feuerschvenger.perlinsedge.domain.entities.Player;
import com.feuerschvenger.perlinsedge.domain.entities.creatures.Creature;
import com.feuerschvenger.perlinsedge.domain.world.model.Tile;
import com.feuerschvenger.perlinsedge.domain.world.model.TileMap;
import com.feuerschvenger.perlinsedge.domain.world.model.TileType;
import org.junit.jupiter.api.Test;

import java.util.HashSet;
import java.util.List;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Enemies spawn on tiles of their own, in numbers that follow the area, and never near the player. */
class EnemySpawnTest {

    /** A flat map that is wide enough to leave room outside the start safe radius. */
    private static final int SIZE = 100;
    private static final int PLAYER_TILE = SIZE / 2;
    private static final int ROUNDS = 20;
    private static final long WORLD_SEED = 99L;
    private static final int SMALL_SIZE = 40;
    /** The side of the walkable patch of the crowded map, in a world of deep water. */
    private static final int PATCH_SIDE = 5;
    private static final int CROWDED_SIZE = 100;
    private static final int PATCH_START = 5;
    /** The enemies of a map of the default size, from the densities per area of the world configuration. */
    private static final int SLIMES_AT_DEFAULT_SIZE = 120;
    private static final int MIMICS_AT_DEFAULT_SIZE = 12;
    private static final int SKELETONS_AT_DEFAULT_SIZE = 24;

    private final GameStateManager state = new GameStateManager();

    /** Counts the monsters of the state, which the animals that spawn with them do not change. */
    private long monsterCount() {
        return state.getCreatures().stream().filter(Creature::isHostile).count();
    }

    private MapManager managerOnFlatMap() {
        return managerOnFlatMap(SIZE);
    }

    private MapManager managerOnFlatMap(int size) {
        final TileMap map = new TileMap(size, size);
        for (int x = 0; x < size; x++) {
            for (int y = 0; y < size; y++) {
                map.setTile(x, y, new Tile(x, y, TileType.GRASS));
            }
        }
        state.setCurrentMap(map);
        state.setPlayer(new Player(size / 2, size / 2));
        return new MapManager(state);
    }

    /** A map of deep water with one small walkable patch in a corner, far from the player in the middle. */
    private MapManager managerOnCrowdedMap() {
        final TileMap map = new TileMap(CROWDED_SIZE, CROWDED_SIZE);
        for (int x = 0; x < CROWDED_SIZE; x++) {
            for (int y = 0; y < CROWDED_SIZE; y++) {
                final var inPatch = x >= PATCH_START && x < PATCH_START + PATCH_SIDE
                        && y >= PATCH_START && y < PATCH_START + PATCH_SIDE;
                map.setTile(x, y, new Tile(x, y, inPatch ? TileType.GRASS : TileType.DEEP_WATER));
            }
        }
        state.setCurrentMap(map);
        state.setPlayer(new Player(CROWDED_SIZE / 2, CROWDED_SIZE / 2));
        return new MapManager(state);
    }

    @Test
    void noEnemySpawnsOnATileAnotherEnemyHolds() {
        final MapManager manager = managerOnFlatMap();

        for (int round = 0; round < ROUNDS; round++) {
            manager.spawnCreatures();

            final Set<String> tiles = new HashSet<>();
            for (Creature enemy : state.getCreatures()) {
                assertTrue(tiles.add(enemy.getCurrentTileX() + "," + enemy.getCurrentTileY()),
                        "two enemies spawned on the tile (" + enemy.getCurrentTileX() + ", " + enemy.getCurrentTileY() + ")");
                assertFalse(enemy.getCurrentTileX() == PLAYER_TILE && enemy.getCurrentTileY() == PLAYER_TILE,
                        "an enemy spawned on the player");
            }
            assertFalse(state.getCreatures().isEmpty(), "some enemies spawn on the map");
        }
    }

    /** Lists the species and the tile of every creature in spawn order, so two spawns compare by value. */
    private List<String> spawnedSnapshot() {
        return state.getCreatures().stream()
                .map(c -> c.species() + "@" + c.getCurrentTileX() + "," + c.getCurrentTileY())
                .toList();
    }

    @Test
    void theSameWorldSeedSpawnsTheSameCreaturesAndAnotherSeedSpawnsOthers() {
        final MapManager manager = managerOnFlatMap();
        state.setWorldSeed(WORLD_SEED);

        manager.spawnCreatures();
        final var first = spawnedSnapshot();
        manager.spawnCreatures();
        final var second = spawnedSnapshot();
        state.setWorldSeed(WORLD_SEED + 1);
        manager.spawnCreatures();

        assertFalse(first.isEmpty());
        assertEquals(first, second);
        assertNotEquals(first, spawnedSnapshot());
    }

    @Test
    void animalsSpawnWithTheMonstersOnTilesOfTheirOwnHabitat() {
        final MapManager manager = managerOnFlatMap();

        manager.spawnCreatures();

        final var animals = state.getCreatures().stream().filter(c -> !c.isHostile()).toList();
        assertFalse(animals.isEmpty(), "a map spawns animals next to its monsters");
        for (Creature animal : animals) {
            assertTrue(animal.species().habitat().accepts(state.getCurrentMap(), animal.getCurrentTileX(),
                    animal.getCurrentTileY()));
        }
    }

    @Test
    void noEnemySpawnsWithinTheStartSafeRadiusOfThePlayer() {
        final MapManager manager = managerOnFlatMap();
        final int safeRadius = AppConfig.getInstance().world().getStartSafeRadius(SIZE, SIZE);

        for (int round = 0; round < ROUNDS; round++) {
            manager.spawnCreatures();

            for (Creature enemy : state.getCreatures()) {
                final double distance = Math.hypot(enemy.getCurrentTileX() - PLAYER_TILE,
                        enemy.getCurrentTileY() - PLAYER_TILE);
                assertTrue(distance >= safeRadius, "an enemy spawned " + distance + " tiles from the player");
            }
        }
    }

    @Test
    void theNumberOfEnemiesFollowsTheAreaOfTheMap() {
        final MapManager manager = managerOnFlatMap();
        final var world = AppConfig.getInstance().world();

        manager.spawnCreatures();

        final int expected = world.getSlimesCount(SIZE, SIZE) + world.getMimicsCount(SIZE, SIZE)
                + world.getSkeletonsCount(SIZE, SIZE);
        assertEquals(expected, monsterCount());
        assertTrue(world.getSlimesCount(SIZE, SIZE) < world.getSlimesCount(SIZE * 2, SIZE * 2));
    }

    @Test
    void theDefaultMapStartsWithTheEnemiesOfItsAreaAtTheConfiguredDensity() {
        final var world = AppConfig.getInstance().world();

        assertEquals(SLIMES_AT_DEFAULT_SIZE, world.getSlimesCount(world.getWidth(), world.getHeight()));
        assertEquals(MIMICS_AT_DEFAULT_SIZE, world.getMimicsCount(world.getWidth(), world.getHeight()));
        assertEquals(SKELETONS_AT_DEFAULT_SIZE, world.getSkeletonsCount(world.getWidth(), world.getHeight()));
    }

    @Test
    void aSmallMapStillSpawnsEnemiesOutsideAStartSafeRadiusThatFitsIt() {
        final MapManager manager = managerOnFlatMap(SMALL_SIZE);
        final var world = AppConfig.getInstance().world();
        final int safeRadius = world.getStartSafeRadius(SMALL_SIZE, SMALL_SIZE);

        manager.spawnCreatures();

        final int expected = world.getSlimesCount(SMALL_SIZE, SMALL_SIZE) + world.getMimicsCount(SMALL_SIZE, SMALL_SIZE)
                + world.getSkeletonsCount(SMALL_SIZE, SMALL_SIZE);
        assertTrue(safeRadius < AppConfig.getInstance().world().getStartSafeRadius(SIZE, SIZE));
        assertTrue(monsterCount() > 0, "a small map has enemies");
        assertTrue(monsterCount() <= expected);
        for (Creature enemy : state.getCreatures()) {
            final double distance = Math.hypot(enemy.getCurrentTileX() - SMALL_SIZE / 2.0,
                    enemy.getCurrentTileY() - SMALL_SIZE / 2.0);
            assertTrue(distance >= safeRadius, "an enemy spawned " + distance + " tiles from the player");
        }
    }

    @Test
    void aCrowdedMapNeverHoldsMoreEnemiesThanFreeTilesAndStillSpawnsSome() {
        final MapManager manager = managerOnCrowdedMap();

        manager.spawnCreatures();

        final var tiles = new HashSet<String>();
        for (Creature enemy : state.getCreatures()) {
            assertTrue(tiles.add(enemy.getCurrentTileX() + "," + enemy.getCurrentTileY()));
        }
        assertFalse(state.getCreatures().isEmpty(), "some enemies spawn on the patch");
        assertTrue(state.getCreatures().size() <= PATCH_SIDE * PATCH_SIDE);
    }
}
