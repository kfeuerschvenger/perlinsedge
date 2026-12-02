package com.feuerschvenger.perlinsedge.app.managers;

import com.feuerschvenger.perlinsedge.domain.entities.creatures.Creature;
import com.feuerschvenger.perlinsedge.domain.entities.creatures.Species;
import com.feuerschvenger.perlinsedge.domain.world.fauna.FaunaSpawner;
import com.feuerschvenger.perlinsedge.domain.world.fauna.FaunaTable;
import com.feuerschvenger.perlinsedge.domain.world.fauna.KeepOut;
import lombok.extern.slf4j.Slf4j;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;

/**
 * Keeps the animals of a world from running out: raw meat and leather come only from animals, so a hunted species
 * has to come back. Every {@link #INTERVAL_SECONDS} of game time, the species that has fallen furthest below
 * {@link #LOW_SHARE} of the number it started with gets one new animal on a tile of its habitat that is at least
 * {@link #MIN_PLAYER_DISTANCE_TILES} tiles from the player, so it appears out of view. Only one animal is placed per
 * interval: the species below the low share are tried from the lowest share up (the first in the table on a tie) until
 * one finds a free tile, so the tick never does more than one placement and a species with no free tile does not hold
 * the others back; they follow in the next intervals. A species is never topped up above its starting number, and one
 * that found no habitat at the start is never topped up at all. The habitat tiles of the species are found once, when
 * the world starts, as candidates that the spawner checks again when it picks one, so the tick scans no map and a
 * tile that was built on since is skipped. The tile follows from the world seed and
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
    /** The share of a species that started with no animals, which counts as full so it is never topped up. */
    private static final double FULL_SHARE = 1.0;
    /** The count of a species that has no animals recorded. */
    private static final int NO_ANIMALS = 0;
    /** The reading of the clock right after a reset. */
    private static final double CLOCK_START = 0.0;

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
            final var count = counts.getOrDefault(species, NO_ANIMALS);
            startCounts.put(species, count);
            spawned.put(species, count);
            if (count > NO_ANIMALS) {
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
        elapsedSeconds = CLOCK_START;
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
        for (var species : lowSpecies()) {
            if (topUp(species, keepOut)) {
                return;
            }
        }
    }

    /**
     * Lists the species below the low share, the furthest below first and the first of the table first on a tie, so a
     * species with no free tile does not keep the others from being served.
     */
    private List<Species> lowSpecies() {
        final var alive = countAnimals();
        final var low = new ArrayList<Species>();
        for (var species : FaunaTable.animals()) {
            if (shareOf(species, alive) < LOW_SHARE) {
                low.add(species);
            }
        }
        low.sort(Comparator.comparingDouble(species -> shareOf(species, alive)));
        return low;
    }

    /** Gives the share of its starting number that a species still has, or the full share when it started with none. */
    private double shareOf(Species species, Map<Species, Integer> alive) {
        final var start = startCounts.getOrDefault(species, NO_ANIMALS);
        return start == NO_ANIMALS ? FULL_SHARE : (double) alive.getOrDefault(species, NO_ANIMALS) / start;
    }

    /**
     * Spawns one animal of a species and records it, when a tile of its habitat is free.
     *
     * @return true when an animal was placed
     */
    private boolean topUp(Species species, KeepOut keepOut) {
        final var born = spawner.spawnOne(species, spawned.getOrDefault(species, NO_ANIMALS), keepOut);
        if (born.isEmpty()) {
            log.debug("No free habitat tile far from the player for a {}", species);
            return false;
        }
        gameState.getCreatures().add(born.get());
        spawned.merge(species, ANIMALS_PER_TOP_UP, Integer::sum);
        return true;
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
