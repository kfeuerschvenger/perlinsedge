package com.feuerschvenger.perlinsedge.app.managers;

import com.feuerschvenger.perlinsedge.config.AppConfig;
import com.feuerschvenger.perlinsedge.domain.entities.creatures.Creature;
import com.feuerschvenger.perlinsedge.domain.entities.creatures.Species;
import com.feuerschvenger.perlinsedge.domain.pathfinding.CreatureOccupancy;
import com.feuerschvenger.perlinsedge.domain.world.fauna.FaunaSpawner;
import com.feuerschvenger.perlinsedge.domain.world.fauna.FaunaTable;
import com.feuerschvenger.perlinsedge.domain.world.fauna.KeepOut;
import com.feuerschvenger.perlinsedge.domain.world.generation.MapGenerator;
import com.feuerschvenger.perlinsedge.domain.world.generation.MapRequest;
import com.feuerschvenger.perlinsedge.domain.world.model.MapType;
import com.feuerschvenger.perlinsedge.domain.world.model.TileMap;
import com.feuerschvenger.perlinsedge.infra.noise.FastNoiseLiteAdapter;
import lombok.Getter;
import lombok.extern.slf4j.Slf4j;

import java.util.ArrayList;
import java.util.EnumMap;
import java.util.Map;
import java.util.concurrent.TimeUnit;

/**
 * Manages map generation, configuration, and creature spawning.
 * Handles map creation based on configuration parameters and player position.
 */
@Slf4j
public class MapManager {
    /** The spawn index of the first creature of a species: nothing of the species spawned before the world starts. */
    private static final int FIRST_SPAWN = 0;

    // Dependencies
    private final GameStateManager gameState;
    /** Generates the maps. */
    private final MapGenerator mapGenerator;
    // State
    @Getter
    private MapRequest currentRequest;

    public MapManager(GameStateManager gameState) {
        this(gameState, new MapGenerator(FastNoiseLiteAdapter.FACTORY));
    }

    /**
     * Creates a manager with its own generator, so a test can supply one that fails.
     *
     * @param gameState    shared game state
     * @param mapGenerator generates the maps
     */
    MapManager(GameStateManager gameState, MapGenerator mapGenerator) {
        this.gameState = gameState;
        this.mapGenerator = mapGenerator;
    }

    /**
     * Creates the request of a map of a type, a seed and the size of the world.
     *
     * @param mapType Type of map to generate
     * @param seed    Random seed for generation
     * @return the request, whose settings all come from the recipe of the type and nothing from the current map
     */
    public MapRequest createMapRequest(MapType mapType, long seed) {
        final var world = AppConfig.getInstance().world();
        return new MapRequest(mapType, seed, world.getWidth(), world.getHeight());
    }

    /**
     * Generates a new map for a request.
     * The request becomes the current one only once the map exists, so a generation that throws leaves the request
     * that still matches the map on screen.
     *
     * @param request what to generate
     */
    public void generateNewMap(MapRequest request) {
        logMapGeneration(request);

        final TileMap newMap = mapGenerator.generate(request, MapManager::logPassTime);

        this.currentRequest = request;
        install(newMap, request.seed());
    }

    /**
     * Stores a generated map and clears the entities and the hit times of the resources that belonged to the previous
     * one. Creatures are not spawned here: the caller spawns them once the player has a position on the new map, which
     * keeps them from being placed twice and from landing next to the player.
     */
    private void install(TileMap newMap, long seed) {
        gameState.setCurrentMap(newMap);
        gameState.setWorldSeed(seed);
        gameState.setDroppedItems(new ArrayList<>());
        gameState.setCreatures(new ArrayList<>());
        gameState.getResourceHitTimes().clear();
        gameState.getDamageNumbers().clear();
    }

    /**
     * Spawns the monsters and the animals of the map. Every species is placed by the same seeded spawner from the seed
     * of the world, on tiles of its own habitat, outside the start safe radius around the player and on a tile no
     * other creature holds, so a world follows from its seed. The animals of the map type are counted by the
     * {@link FaunaTable}, the monsters by the world configuration.
     */
    public void spawnCreatures() {
        final var map = gameState.getCurrentMap();
        final var creatures = new ArrayList<Creature>();
        // Every creature takes a tile of its own: a tile held by one already spawned is never picked again
        final var spawner = new FaunaSpawner(map, new CreatureOccupancy(), gameState.getWorldSeed());
        final var keepOut = startKeepOut(map);
        for (var entry : startingCounts(map).entrySet()) {
            logSpawnAttempt(entry.getKey().name(), entry.getValue());
            creatures.addAll(spawner.spawn(entry.getKey(), entry.getValue(), FIRST_SPAWN, keepOut));
        }

        gameState.setCreatures(creatures);
        logSpawnSummary(creatures.size());
    }

    /**
     * Counts what each species starts with: the monsters from the world configuration and the animals from the
     * fauna table of the current map type, both scaled to the area of the map.
     */
    private static Map<Species, Integer> startingCounts(TileMap map) {
        final var world = AppConfig.getInstance().world();
        final int width = map.getWidth();
        final int height = map.getHeight();
        final var counts = new EnumMap<Species, Integer>(Species.class);
        counts.put(Species.SLIME, world.getSlimesCount(width, height));
        counts.put(Species.MIMIC, world.getMimicsCount(width, height));
        counts.put(Species.SKELETON, world.getSkeletonsCount(width, height));
        for (var species : FaunaTable.animals()) {
            counts.put(species, FaunaTable.countFor(world.getCurrentMapType(), species, width, height));
        }
        return counts;
    }

    /**
     * Gives the disc around the player in which nothing spawns when a game starts.
     *
     * @return the start safe radius around the player, or no disc when there is no player yet
     */
    private KeepOut startKeepOut(TileMap map) {
        final var player = gameState.getPlayer();
        if (player == null) {
            return KeepOut.NONE;
        }
        final int radius = AppConfig.getInstance().world().getStartSafeRadius(map.getWidth(), map.getHeight());
        return new KeepOut(player.getCurrentTileX(), player.getCurrentTileY(), radius);
    }

    // --- Logging Methods ---

    private void logMapGeneration(MapRequest request) {
        log.info("Generating {} map with seed {}", request.type().name(), request.seed());
    }

    /** Logs how long a generation pass took, for the passes of a map that is taking too long. */
    private static void logPassTime(String pass, long nanos) {
        log.debug("Generation pass {} took {} us", pass, TimeUnit.NANOSECONDS.toMicros(nanos));
    }

    private void logSpawnAttempt(String speciesName, int count) {
        log.debug("Attempting to spawn {} {} creatures", count, speciesName);
    }

    private void logSpawnSummary(int total) {
        log.debug("Spawned {} total creatures", total);
    }

}
