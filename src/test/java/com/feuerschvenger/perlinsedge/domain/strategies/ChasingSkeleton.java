package com.feuerschvenger.perlinsedge.domain.strategies;

import com.feuerschvenger.perlinsedge.domain.entities.enemies.Skeleton;

/**
 * Builds skeletons for the tests of the chase: the movement and the attack do not share a lookout, so the movement
 * never sees the player and never holds its ground, and the skeleton walks right up to the player as the chase says.
 */
final class ChasingSkeleton {

    /** Not instantiable: the class only builds skeletons. */
    private ChasingSkeleton() {
    }

    /**
     * Builds a skeleton that chases without ever holding its ground.
     *
     * @param tileX the column it starts on
     * @param tileY the row it starts on
     * @return the skeleton
     */
    static Skeleton at(int tileX, int tileY) {
        return new Skeleton(tileX, tileY, new SkeletonMovementStrategy(SpawnSeed.of(tileX, tileY)),
                new SkeletonAttackStrategy());
    }
}
