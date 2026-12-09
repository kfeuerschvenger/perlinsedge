package com.feuerschvenger.perlinsedge.domain.strategies;

import com.feuerschvenger.perlinsedge.domain.utils.Hashes;

/**
 * Turns the tile an enemy spawned on into a random seed, so the timing of its movement is the same on every run and
 * enemies on neighbouring tiles get unrelated sequences.
 */
public final class SpawnSeed {
    /** What a seed is drawn for, so the random choices of one creature come from streams that differ. */
    public enum Purpose {
        /** The waits and the steps of a creature that wanders. */
        WANDER,
        /** The waits of a creature that chases for a tile another creature holds. */
        CHASE
    }

    /** How many purposes there are, which spaces the streams of one spawn apart. */
    private static final int PURPOSE_COUNT = Purpose.values().length;

    private SpawnSeed() {
    }

    /**
     * Mixes the tile with {@link Hashes#mix(int, int)}, so the same tile always gives the same seed and tiles that
     * differ by one coordinate give unrelated seeds.
     *
     * @param tileX column of the spawn tile
     * @param tileY row of the spawn tile
     * @return the seed
     */
    public static long of(int tileX, int tileY) {
        return Hashes.mix(tileX, tileY);
    }

    /**
     * Gives the seed of one purpose of one spawn: the tile, how many creatures spawned before this one, and what the
     * seed is for. The same three give the same seed on every run, a respawn on the same tile has another index and so
     * another walk, and two purposes of one creature never share a stream.
     *
     * @param tileX      column of the spawn tile
     * @param tileY      row of the spawn tile
     * @param spawnIndex how many creatures of the kind spawned before this one, 0 for the first
     * @param purpose    what the seed is for
     * @return the seed
     * @throws IllegalArgumentException when the spawn index is negative
     */
    public static long of(int tileX, int tileY, int spawnIndex, Purpose purpose) {
        if (spawnIndex < 0) {
            throw new IllegalArgumentException("spawnIndex must not be negative: " + spawnIndex);
        }
        final long stream = (long) spawnIndex * PURPOSE_COUNT + purpose.ordinal() + 1;
        return Hashes.scramble(of(tileX, tileY) + Hashes.GOLDEN_GAMMA * stream);
    }
}
