package com.feuerschvenger.perlinsedge.domain.entities.creatures;

/**
 * How fast a species moves on foot, in tiles per second.
 *
 * @param wander the pace of an idle step around its home
 * @param run    the pace of a flight from the player, or of the chase of a creature that fights back
 */
public record Speeds(double wander, double run) {
    /** For a species that has no pace of its own here: the monsters keep their speeds in their own strategies. */
    public static final Speeds NONE = new Speeds(0.0, 0.0);

    /**
     * Validates that a pace is never negative.
     */
    public Speeds {
        if (wander < 0 || run < 0) {
            throw new IllegalArgumentException("a speed cannot be negative");
        }
    }
}
