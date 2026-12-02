package com.feuerschvenger.perlinsedge.domain.world.fauna;

import com.feuerschvenger.perlinsedge.domain.entities.creatures.Creature;
import com.feuerschvenger.perlinsedge.domain.entities.creatures.CreatureFactory;
import com.feuerschvenger.perlinsedge.domain.entities.creatures.Species;
import com.feuerschvenger.perlinsedge.domain.pathfinding.CreatureOccupancy;
import com.feuerschvenger.perlinsedge.domain.utils.Hashes;
import com.feuerschvenger.perlinsedge.domain.utils.IsometricUtils;
import com.feuerschvenger.perlinsedge.domain.world.model.TileMap;
import lombok.extern.slf4j.Slf4j;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Random;

/**
 * Places creatures on a map from a seed, for the monsters and the animals alike. Each call scans the map once for the
 * tiles of the habitat of the species that are free and outside a keep out disc, shuffles only as many of them as it
 * needs with a partial Fisher-Yates, and builds a creature on each tile it took. The same world seed, species and spawn
 * index give the same tiles on every run, and the work is linear in the size of the map: there is no rejection loop, so
 * a habitat that is too small ends in fewer creatures rather than in a long search.
 */
@Slf4j
public final class FaunaSpawner {
    /** How many walkable cardinal neighbours a tile needs for a creature to have room to move. */
    private static final int MIN_OPEN_NEIGHBOURS = 2;
    /** The four neighbours of a tile that share an edge with it, as [dx, dy] pairs. */
    private static final int[][] CARDINALS = IsometricUtils.cardinalDirections();

    private final TileMap map;
    private final CreatureOccupancy occupancy;
    private final long worldSeed;

    /**
     * Creates a spawner for a map.
     *
     * @param map       the map to place creatures on
     * @param occupancy the tiles the creatures already on the map hold; each creature the spawner builds is recorded
     *                  here, so the next call does not place another on its tile
     * @param worldSeed the seed of the world, which every shuffle derives from
     */
    public FaunaSpawner(TileMap map, CreatureOccupancy occupancy, long worldSeed) {
        this.map = map;
        this.occupancy = occupancy;
        this.worldSeed = worldSeed;
    }

    /**
     * Gives the seed of the shuffle of a species: the world seed mixed with the species and the index of the first
     * creature of the call, so each species and each call draws an unrelated sequence.
     *
     * @param worldSeed       the seed of the world
     * @param species         the species being placed
     * @param firstSpawnIndex how many creatures of the species spawned before the call
     * @return the seed
     */
    public static long seedFor(long worldSeed, Species species, int firstSpawnIndex) {
        return Hashes.scramble(worldSeed ^ Hashes.mix(species.ordinal(), firstSpawnIndex));
    }

    /**
     * Places creatures of a species on tiles of its habitat. A species with fewer eligible tiles than the count
     * spawns fewer, and the shortfall is logged.
     *
     * @param species         the species to build
     * @param count           how many to place at most
     * @param firstSpawnIndex how many creatures of the species spawned before this call, which the creatures take as
     *                        their own index in order
     * @param keepOut         the tiles that stay clear
     * @return the creatures that were placed, in placement order; empty when none fit
     */
    public List<Creature> spawn(Species species, int count, int firstSpawnIndex, KeepOut keepOut) {
        if (count <= 0) {
            return new ArrayList<>();
        }
        final var tiles = eligibleTiles(species, keepOut);
        final int placed = Math.min(count, tiles.length);
        if (placed < count) {
            log.info("Only {} of {} {} fit on the habitat", placed, count, species);
        }
        final var random = new Random(seedFor(worldSeed, species, firstSpawnIndex));
        final var creatures = new ArrayList<Creature>(placed);
        for (var i = 0; i < placed; i++) {
            final int pick = i + random.nextInt(tiles.length - i);
            final int tile = tiles[pick];
            tiles[pick] = tiles[i];
            final var creature = CreatureFactory.create(species, tile % map.getWidth(), tile / map.getWidth(),
                    firstSpawnIndex + i);
            occupancy.sync(creature);
            creatures.add(creature);
        }
        return creatures;
    }

    /**
     * Scans the map once for the tiles a creature of the species may spawn on.
     *
     * @return the tiles as {@code y * width + x}, in scan order
     */
    private int[] eligibleTiles(Species species, KeepOut keepOut) {
        final int width = map.getWidth();
        final var found = new int[width * map.getHeight()];
        var size = 0;
        for (var y = 0; y < map.getHeight(); y++) {
            for (var x = 0; x < width; x++) {
                if (isEligible(species, x, y, keepOut)) {
                    found[size] = y * width + x;
                    size++;
                }
            }
        }
        return Arrays.copyOf(found, size);
    }

    /** Tells whether a tile is in the habitat, free, outside the keep out and has room to move. */
    private boolean isEligible(Species species, int x, int y, KeepOut keepOut) {
        return !keepOut.contains(x, y)
                && species.habitat().accepts(map, x, y)
                && occupancy.ownerOf(x, y) == null
                && hasRoomToMove(species, x, y);
    }

    /** Tells whether enough of the cardinal neighbours of a tile are ones the species can step on. */
    private boolean hasRoomToMove(Species species, int x, int y) {
        var open = 0;
        for (int[] step : CARDINALS) {
            if (species.habitat().acceptsWhenStranded(map, x + step[0], y + step[1])) {
                open++;
                if (open >= MIN_OPEN_NEIGHBOURS) {
                    return true;
                }
            }
        }
        return false;
    }
}
