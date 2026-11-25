package com.feuerschvenger.perlinsedge.domain.entities;

/**
 * The side an entity fights for. Every entity answers it through {@link Entity#faction()}, so code that depends on
 * who dealt a blow, such as a boar deciding whether it was provoked, asks the source instead of testing its type.
 * Projectiles carry the faction of their shooter.
 */
public enum Faction {
    /** The player and anything that acts for the player. */
    PLAYER,
    /** The hostile creatures that hunt the player. */
    MONSTER,
    /** The animals that live in the world and only fight back when hurt. */
    WILDLIFE
}
