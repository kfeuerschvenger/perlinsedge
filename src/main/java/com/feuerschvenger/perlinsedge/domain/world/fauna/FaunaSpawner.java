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
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Random;

/**
 * Places creatures on a map from a seed, for the monsters and the animals alike. The tiles of the habitat of a species
 * are found once and kept. A call to {@link #spawn} takes the ones that are free and outside a keep out disc, shuffles
 * only as many of them as it needs with a partial Fisher-Yates, and builds a creature on each tile it took; a call to
 * {@link #spawnOne} places a single creature with no map scan and no array allocation. The same world seed, species and spawn
 * index give the same tiles on every run, and the work is linear in the size of the map: there is no rejection loop, so
 * a habitat that is too small ends in fewer creatures rather than in a long search.
 */
@Slf4j
public final class FaunaSpawner {
    /** How many walkable cardinal neighbours a tile needs for a creature to have room to move. */
    private static final int MIN_OPEN_NEIGHBOURS = 2;
    /** The four neighbours of a tile that share an edge with it, as [dx, dy] pairs. */
    private static final int[][] CARDINALS = IsometricUtils.cardinalDirections();

    /** The map the creatures are placed on. */
    private final TileMap map;
    /** The tiles held by the creatures already on the map. */
    private final CreatureOccupancy occupancy;
    /** The seed of the world, which every shuffle derives from. */
    private final long worldSeed;
    /**
     * The tiles of the habitat of each species that have room to move, as {@code y * width + x} in scan order, found
     * once per species and kept for the life of the spawner. The list only narrows the candidates: a building, a
     * floor or a resource can appear on a tile later, so {@link #spawnOne} checks the habitat again, with the
     * occupancy and the keep out, when it picks a tile.
     */
    private final Map<Species, int[]> habitatTiles = new EnumMap<>(Species.class);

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
        final var tiles = freeTiles(species, keepOut);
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
            creatures.add(place(species, tile, firstSpawnIndex + i));
        }
        return creatures;
    }

    /**
     * Places one creature of a species on a free tile of its habitat outside the keep out, with no map scan and no
     * array allocation: it starts at a tile of the cached habitat drawn from the seed and walks on to the first tile
     * that still accepts the species and is free, so the cost is one pass over the habitat at worst and one tile in
     * the usual case.
     *
     * @param species    the species to build
     * @param spawnIndex how many creatures of the species spawned before this call, which the creature takes as its
     *                   own index
     * @param keepOut    the tiles that stay clear
     * @return the creature that was placed, or empty when no tile of the habitat is free
     */
    public Optional<Creature> spawnOne(Species species, int spawnIndex, KeepOut keepOut) {
        final var tiles = habitatTilesOf(species);
        if (tiles.length == 0) {
            return Optional.empty();
        }
        final var start = new Random(seedFor(worldSeed, species, spawnIndex)).nextInt(tiles.length);
        final var width = map.getWidth();
        for (var i = 0; i < tiles.length; i++) {
            final var tile = tiles[(start + i) % tiles.length];
            final var x = tile % width;
            final var y = tile / width;
            if (species.habitat().accepts(map, x, y) && isFree(x, y, keepOut)) {
                return Optional.of(place(species, tile, spawnIndex));
            }
        }
        return Optional.empty();
    }

    /**
     * Finds the habitat tiles of a species ahead of time, so the first placement of the species does not pay for the
     * scan. The result is kept; asking again costs nothing.
     *
     * @param species the species whose habitat to find
     */
    public void prepare(Species species) {
        habitatTilesOf(species);
    }

    /** Builds a creature on a tile and records the tile in the occupancy. */
    private Creature place(Species species, int tile, int spawnIndex) {
        final var creature = CreatureFactory.create(species, tile % map.getWidth(), tile / map.getWidth(), spawnIndex);
        occupancy.sync(creature);
        return creature;
    }

    /** Copies the habitat tiles of the species that are free and outside the keep out, in scan order. */
    private int[] freeTiles(Species species, KeepOut keepOut) {
        final var habitat = habitatTilesOf(species);
        final int width = map.getWidth();
        final var found = new int[habitat.length];
        var size = 0;
        for (int tile : habitat) {
            if (isFree(tile % width, tile / width, keepOut)) {
                found[size] = tile;
                size++;
            }
        }
        return Arrays.copyOf(found, size);
    }

    /** Gives the cached habitat tiles of a species, scanning the map on the first request only. */
    private int[] habitatTilesOf(Species species) {
        return habitatTiles.computeIfAbsent(species, this::scanHabitat);
    }

    /**
     * Scans the map once for the tiles of the habitat of a species that have room to move.
     *
     * @return the tiles as {@code y * width + x}, in scan order
     */
    private int[] scanHabitat(Species species) {
        final int width = map.getWidth();
        final var found = new int[width * map.getHeight()];
        var size = 0;
        for (var y = 0; y < map.getHeight(); y++) {
            for (var x = 0; x < width; x++) {
                if (species.habitat().accepts(map, x, y) && hasRoomToMove(species, x, y)) {
                    found[size] = y * width + x;
                    size++;
                }
            }
        }
        return Arrays.copyOf(found, size);
    }

    /** Tells whether a tile is outside the keep out and held by no creature. */
    private boolean isFree(int x, int y, KeepOut keepOut) {
        return !keepOut.contains(x, y) && occupancy.ownerOf(x, y) == null;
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
