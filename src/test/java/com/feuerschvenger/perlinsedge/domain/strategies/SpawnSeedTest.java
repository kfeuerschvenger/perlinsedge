package com.feuerschvenger.perlinsedge.domain.strategies;

import org.junit.jupiter.api.Test;

import java.util.HashSet;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class SpawnSeedTest {

    @Test
    void seedIsPinnedForFixedTilesIncludingNegativeOnes() {
        assertEquals(0x0A3C_5B55_F34C_03D6L, SpawnSeed.of(5, 5));
        assertEquals(0xA480_6683_09A7_BA3AL, SpawnSeed.of(100, -100));
        assertEquals(0x35DA_DF3D_8DEC_1954L, SpawnSeed.of(Integer.MAX_VALUE, 0));
        assertEquals(0x2549_3CC6_3225_736CL, SpawnSeed.of(0, Integer.MIN_VALUE));
    }

    @Test
    void theSeedOfASpawnPurposeIsTheSameForTheSameTileIndexAndPurpose() {
        assertEquals(SpawnSeed.of(5, 5, 2, SpawnSeed.Purpose.WANDER), SpawnSeed.of(5, 5, 2, SpawnSeed.Purpose.WANDER));
    }

    @Test
    void thePurposesOfOneSpawnDrawFromDifferentStreams() {
        assertNotEquals(SpawnSeed.of(5, 5, 0, SpawnSeed.Purpose.WANDER),
                SpawnSeed.of(5, 5, 0, SpawnSeed.Purpose.CHASE));
        assertNotEquals(SpawnSeed.of(5, 5), SpawnSeed.of(5, 5, 0, SpawnSeed.Purpose.WANDER));
        assertNotEquals(SpawnSeed.of(5, 5), SpawnSeed.of(5, 5, 0, SpawnSeed.Purpose.CHASE));
    }

    @Test
    void aNegativeSpawnIndexIsRejected() {
        assertThrows(IllegalArgumentException.class, () -> SpawnSeed.of(5, 5, -1, SpawnSeed.Purpose.WANDER));
    }

    @Test
    void aRespawnOnTheSameTileHasAnotherSeedForEveryPurposeAndNoStreamOverlapsAnother() {
        final var seeds = new HashSet<Long>();
        final int spawns = 50;

        for (int index = 0; index < spawns; index++) {
            for (SpawnSeed.Purpose purpose : SpawnSeed.Purpose.values()) {
                seeds.add(SpawnSeed.of(5, 5, index, purpose));
            }
        }

        assertEquals(spawns * SpawnSeed.Purpose.values().length, seeds.size());
    }
}
