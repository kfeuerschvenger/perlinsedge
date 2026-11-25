package com.feuerschvenger.perlinsedge.domain.entities.creatures;

/**
 * How a species answers the player: it hunts, it runs, or it holds its ground until it is hurt. The temperament names
 * the intent of a species in one word, and the movement and attack strategies that a factory wires to it carry it out.
 */
public enum Temperament {
    /** Goes after the player on its own: the monsters. */
    HOSTILE,
    /** Never fights and runs from the player and from a hit: rabbit, duck and frog. */
    PASSIVE,
    /** Ignores the player until it is hurt, then fights back: the boar. */
    DEFENSIVE
}
