package com.feuerschvenger.perlinsedge.domain.entities.creatures;

/**
 * The kinds of creature the game knows, and the numbers that balance them in one table: health, pace, how close the
 * player may come before the species runs, its temperament and where it lives. A species names what a
 * {@link CreatureFactory} builds, so no caller needs to know the class behind it. The monsters keep their attack and
 * movement numbers in their own strategies and take only their health and habitat from here.
 */
public enum Species {
    /** A hopping slime. */
    SLIME(Temperament.HOSTILE, Habitat.ANYWHERE, 30.0, Speeds.NONE, Species.NO_FLEE),
    /** A walking skeleton. */
    SKELETON(Temperament.HOSTILE, Habitat.ANYWHERE, 30.0, Speeds.NONE, Species.NO_FLEE),
    /** A chest that wakes when the player comes close. */
    MIMIC(Temperament.HOSTILE, Habitat.ANYWHERE, 50.0, Speeds.NONE, Species.NO_FLEE),
    /** A small, quick animal of open land that runs from the player. */
    RABBIT(Temperament.PASSIVE, Habitat.OPEN_LAND, 8.0, new Speeds(1.0, 4.5), 5.0),
    /** A heavy animal of the woods that only fights back when it is hurt. */
    BOAR(Temperament.DEFENSIVE, Habitat.WOODLAND, 40.0, new Speeds(0.8, 3.0), Species.NO_FLEE),
    /** A bird of the water and its shores that flees onto the water. */
    DUCK(Temperament.PASSIVE, Habitat.WATERSIDE, 8.0, new Speeds(0.8, 3.5), 5.0),
    /** A small animal that never leaves the water's edge and runs when the player is very close. */
    FROG(Temperament.PASSIVE, Habitat.WETLAND, 4.0, new Speeds(0.6, 3.0), 3.0);

    /** The flee radius of a species that never flees. */
    private static final double NO_FLEE = 0.0;

    private final Temperament temperament;
    private final Habitat habitat;
    private final double maxHealth;
    private final Speeds speeds;
    private final double fleeRadiusTiles;

    /**
     * Creates a species with its numbers.
     *
     * @param temperament     how the species answers the player
     * @param habitat         where the species spawns and walks
     * @param maxHealth       the health of a creature of the species
     * @param speeds          the wander and run paces
     * @param fleeRadiusTiles how close the player may come before the species runs, or 0 when it never runs
     */
    Species(Temperament temperament, Habitat habitat, double maxHealth, Speeds speeds, double fleeRadiusTiles) {
        this.temperament = temperament;
        this.habitat = habitat;
        this.maxHealth = maxHealth;
        this.speeds = speeds;
        this.fleeRadiusTiles = fleeRadiusTiles;
    }

    /** @return how the species answers the player */
    public Temperament temperament() {
        return temperament;
    }

    /** @return where the species spawns and walks */
    public Habitat habitat() {
        return habitat;
    }

    /** @return the health of a creature of the species */
    public double maxHealth() {
        return maxHealth;
    }

    /** @return the wander and run paces of the species */
    public Speeds speeds() {
        return speeds;
    }

    /** @return how close the player may come before the species runs, in tiles, or 0 when it never runs */
    public double fleeRadiusTiles() {
        return fleeRadiusTiles;
    }
}
