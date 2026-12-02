package com.feuerschvenger.perlinsedge.app.managers;

import com.feuerschvenger.perlinsedge.domain.entities.creatures.Creature;
import com.feuerschvenger.perlinsedge.domain.entities.creatures.Species;
import com.feuerschvenger.perlinsedge.domain.world.fauna.FaunaSpawner;
import com.feuerschvenger.perlinsedge.domain.world.fauna.FaunaTable;
import com.feuerschvenger.perlinsedge.domain.world.fauna.KeepOut;
import lombok.extern.slf4j.Slf4j;

import java.util.EnumMap;
import java.util.Map;
import java.util.Optional;

/**
 * Keeps the animals of a world from running out: raw meat and leather come only from animals, so a hunted species
 * has to come back. Every {@link #INTERVAL_SECONDS} of game time, the species that has fallen furthest below
 * {@link #LOW_SHARE} of the number it started with gets one new animal on a tile of its habitat that is at least
 * {@link #MIN_PLAYER_DISTANCE_TILES} tiles from the player, so it appears out of view. Only one species is served per
 * interval, the one with the lowest share of its start count (the first in the table on a tie), so the tick never
 * does more than one placement; the others follow in the next intervals. A species is never topped up above its
 * starting number, and one that found no habitat at the start is never topped up at all. The habitat tiles of the
 * species are found once, when the world starts, so the tick scans nothing. The tile follows from the world seed and
 * from how many animals of the species spawned so far, but it also depends on the position of the player and on the
 * tiles the other creatures hold, so two runs repopulate alike only when those match as well as the kills.
 */
@Slf4j
public final class FaunaDirector {
    /** Game seconds between two checks of the animal counts. */
    public static final double INTERVAL_SECONDS = 30.0;
    /** The share of its starting number below which a species is topped up. */
    public static final double LOW_SHARE = 0.6;
    /** The fewest tiles from the player a new animal may appear at, which is beyond the view at the default zoom. */
    public static final int MIN_PLAYER_DISTANCE_TILES = 32;
    /** How many animals one top up adds to the count of spawned ones. */
    private static final int ANIMALS_PER_TOP_UP = 1;

    /** The state that holds the creatures, the player and the map. */
    private final GameStateManager gameState;
    /** How many animals of each species the world started with, which is also the most it is topped up to. */
    private final Map<Species, Integer> startCounts = new EnumMap<>(Species.class);
    /** How many animals of each species have spawned so far, the start included. */
    private final Map<Species, Integer> spawned = new EnumMap<>(Species.class);
    /** Game seconds since the last check of the animal counts. */
    private double elapsedSeconds;
    /** The spawner of the world with the habitat tiles it found at the reset, or null while there is no world. */
    private FaunaSpawner spawner;

    /**
     * Creates a director for a game state. Call {@link #reset()} once the animals of a world have spawned.
     *
     * @param gameState the state that holds the creatures, the player and the map
     */
    public FaunaDirector(GameStateManager gameState) {
        this.gameState = gameState;
    }

    /**
     * Starts counting for a new world: the animals on the map now are what each species started with, the habitat
     * tiles of the species that have animals are found, and the clock starts from zero. It is called after the
     * creatures of a world have spawned, and a rebuilt world calls it again.
     */
    public void reset() {
        clear();
        final var map = gameState.getCurrentMap();
        if (map == null) {
            return;
        }
        final var counts = countAnimals();
        spawner = new FaunaSpawner(map, gameState.getCreatureOccupancy(), gameState.getWorldSeed());
        for (var species : FaunaTable.animals()) {
            final int count = counts.getOrDefault(species, 0);
            startCounts.put(species, count);
            spawned.put(species, count);
            if (count > 0) {
                spawner.prepare(species);
            }
        }
    }

    /**
     * Forgets the world: no species is topped up until the next {@link #reset()}. A map that replaced the old one
     * calls it before the replacement, so a rebuild that fails half way leaves no counts of the old world behind.
     */
    public void clear() {
        startCounts.clear();
        spawned.clear();
        spawner = null;
        elapsedSeconds = 0.0;
    }

    /**
     * Advances the clock and, when the interval is over, tops up the species that is the lowest.
     *
     * @param deltaTime game time since the last update, in seconds
     */
    public void update(double deltaTime) {
        final var player = gameState.getPlayer();
        if (spawner == null || gameState.getCurrentMap() == null || player == null) {
            return;
        }
        elapsedSeconds += deltaTime;
        if (elapsedSeconds < INTERVAL_SECONDS) {
            return;
        }
        elapsedSeconds -= INTERVAL_SECONDS;

        final var keepOut = new KeepOut(player.getCurrentTileX(), player.getCurrentTileY(),
                MIN_PLAYER_DISTANCE_TILES);
        lowestSpecies().ifPresent(species -> topUp(species, keepOut));
    }

    /** Finds the species furthest below the share of its starting number, the first of the table on a tie. */
    private Optional<Species> lowestSpecies() {
        final var alive = countAnimals();
        Species lowest = null;
        var lowestShare = LOW_SHARE;
        for (var species : FaunaTable.animals()) {
            final int start = startCounts.getOrDefault(species, 0);
            final double share = start == 0 ? 1.0 : (double) alive.getOrDefault(species, 0) / start;
            if (share < lowestShare) {
                lowest = species;
                lowestShare = share;
            }
        }
        return Optional.ofNullable(lowest);
    }

    /** Spawns one animal of a species and records it, when a tile of its habitat is free. */
    private void topUp(Species species, KeepOut keepOut) {
        final var born = spawner.spawnOne(species, spawned.getOrDefault(species, 0), keepOut);
        if (born.isEmpty()) {
            log.debug("No free habitat tile far from the player for a {}", species);
            return;
        }
        gameState.getCreatures().add(born.get());
        spawned.merge(species, ANIMALS_PER_TOP_UP, Integer::sum);
    }

    /** Counts the living animals of the world by species. */
    private Map<Species, Integer> countAnimals() {
        final var counts = new EnumMap<Species, Integer>(Species.class);
        for (Creature creature : gameState.getCreatures()) {
            if (!creature.isDead() && FaunaTable.animals().contains(creature.species())) {
                counts.merge(creature.species(), 1, Integer::sum);
            }
        }
        return counts;
    }
}
