package com.feuerschvenger.perlinsedge.domain.strategies;

/**
 * Attack of a skeleton: a melee strike on a player within {@link #ATTACK_RANGE_TILES}, once per cooldown.
 */
public class SkeletonAttackStrategy extends MeleeAttackStrategy {
    /** Distance in tiles from which a skeleton hits. */
    public static final double ATTACK_RANGE_TILES = 1.5;

    /** Creates the melee attack of a skeleton. */
    public SkeletonAttackStrategy() {
        super(ATTACK_RANGE_TILES);
    }
}
