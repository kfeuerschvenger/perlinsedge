package com.feuerschvenger.perlinsedge.domain.entities.creatures;

/**
 * How a species answers the player: it hunts, it runs, or it holds its ground until it is hurt. The temperament says
 * whether a species runs from the player, and the movement and attack strategies that a factory wires to it carry out
 * the rest, so the species table needs no second source for the same intent.
 */
public enum Temperament {
    /** Goes after the player on its own: the monsters. */
    HOSTILE(false),
    /** Never fights and runs from the player and from a hit: rabbit, duck and frog. */
    PASSIVE(true),
    /** Ignores the player until it is hurt, then fights back: the boar. */
    DEFENSIVE(false);

    private final boolean fleesFromPlayer;

    Temperament(boolean fleesFromPlayer) {
        this.fleesFromPlayer = fleesFromPlayer;
    }

    /** @return true when a creature of this temperament runs from the player and from a hit */
    public boolean fleesFromPlayer() {
        return fleesFromPlayer;
    }
}
