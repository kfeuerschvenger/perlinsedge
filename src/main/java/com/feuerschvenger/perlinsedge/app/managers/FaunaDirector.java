package com.feuerschvenger.perlinsedge.app.managers;

import com.feuerschvenger.perlinsedge.domain.entities.creatures.Creature;
import com.feuerschvenger.perlinsedge.domain.entities.creatures.Species;
import com.feuerschvenger.perlinsedge.domain.world.fauna.FaunaSpawner;
import com.feuerschvenger.perlinsedge.domain.world.fauna.FaunaTable;
import com.feuerschvenger.perlinsedge.domain.world.fauna.KeepOut;
import lombok.extern.slf4j.Slf4j;

import java.util.EnumMap;
import java.util.Map;

/**
 * Keeps the animals of a world from running out: raw meat and leather come only from animals, so a hunted species
 * has to come back. Every {@link #INTERVAL_SECONDS} of game time, each species that has fallen below
 * {@link #LOW_SHARE} of the number it started with gets one new animal on a tile of its habitat that is at least
 * {@link #MIN_PLAYER_DISTANCE_TILES} tiles from the player, so it appears out of view. A species is never topped up
 * above its starting number, and one that found no habitat at the start is never topped up at all. The tiles follow
 * from the world seed and from how many animals of the species spawned so far, so a world repopulates the same way
 * on every run that kills the same animals.
 */
@Slf4j
public final class FaunaDirector {
    /** Game seconds between two checks of the animal counts. */
    public static final double INTERVAL_SECONDS = 30.0;
    /** The share of its starting number below which a species is topped up. */
    public static final double LOW_SHARE = 0.6;
    /** The fewest tiles from the player a new animal may appear at, which is beyond the view at the default zoom. */
    public static final int MIN_PLAYER_DISTANCE_TILES = 32;

    private final GameStateManager gameState;
    /** How many animals of each species the world started with, which is also the most it is topped up to. */
    private final Map<Species, Integer> startCounts = new EnumMap<>(Species.class);
    /** How many animals of each species have spawned so far, the start included. */
    private final Map<Species, Integer> spawned = new EnumMap<>(Species.class);
    private double elapsedSeconds;

    /**
     * Creates a director for a game state. Call {@link #reset()} once the animals of a world have spawned.
     *
     * @param gameState the state that holds the creatures, the player and the map
     */
    public FaunaDirector(GameStateManager gameState) {
        this.gameState = gameState;
    }

    /**
     * Starts counting for a new world: the animals on the map now are what each species started with, and the clock
     * starts from zero. It is called after the creatures of a world have spawned, and a rebuilt world calls it again.
     */
    public void reset() {
        final var counts = countAnimals();
        startCounts.clear();
        spawned.clear();
        for (var species : FaunaTable.animals()) {
            final int count = counts.getOrDefault(species, 0);
            startCounts.put(species, count);
            spawned.put(species, count);
        }
        elapsedSeconds = 0.0;
    }

    /**
     * Advances the clock and, when the interval is over, tops up every species that is low.
     *
     * @param deltaTime game time since the last update, in seconds
     */
    public void update(double deltaTime) {
        final var map = gameState.getCurrentMap();
        final var player = gameState.getPlayer();
        if (map == null || player == null) {
            return;
        }
        elapsedSeconds += deltaTime;
        if (elapsedSeconds < INTERVAL_SECONDS) {
            return;
        }
        elapsedSeconds -= INTERVAL_SECONDS;

        final var spawner = new FaunaSpawner(map, gameState.getCreatureOccupancy(), gameState.getWorldSeed());
        final var keepOut = new KeepOut(player.getCurrentTileX(), player.getCurrentTileY(),
                MIN_PLAYER_DISTANCE_TILES);
        final var alive = countAnimals();
        for (var species : FaunaTable.animals()) {
            if (isLow(species, alive.getOrDefault(species, 0))) {
                topUp(spawner, species, keepOut);
            }
        }
    }

    /** Tells whether a species has fallen below the share of its starting number that triggers a top up. */
    private boolean isLow(Species species, int alive) {
        return alive < startCounts.getOrDefault(species, 0) * LOW_SHARE;
    }

    /** Spawns one animal of a species and records it, when a tile of its habitat is free. */
    private void topUp(FaunaSpawner spawner, Species species, KeepOut keepOut) {
        final var born = spawner.spawn(species, 1, spawned.get(species), keepOut);
        if (born.isEmpty()) {
            log.debug("No free habitat tile far from the player for a {}", species);
            return;
        }
        gameState.getCreatures().addAll(born);
        spawned.merge(species, born.size(), Integer::sum);
    }

    /** Counts the living animals of the world by species. */
    private Map<Species, Integer> countAnimals() {
        final var counts = new EnumMap<Species, Integer>(Species.class);
        for (Creature creature : gameState.getCreatures()) {
            if (!creature.isHostile() && !creature.isDead()) {
                counts.merge(creature.species(), 1, Integer::sum);
            }
        }
        return counts;
    }
}
