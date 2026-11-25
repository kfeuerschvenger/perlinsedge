package com.feuerschvenger.perlinsedge.domain.entities.creatures;

/**
 * The kinds of creature the game knows, and the numbers that balance them in one table: health, pace, how close the
 * player may come before the species runs, its temperament and where it lives. A species names what a
 * {@link CreatureFactory} builds, so no caller needs to know the class behind it. The monsters keep their attack and
 * movement numbers in their own strategies and take only their health and habitat from here.
 */
public enum Species {
    /** A hopping slime. */
    SLIME(Temperament.HOSTILE, Habitat.ANYWHERE, Species.SLIME_HEALTH, Speeds.NONE, Species.NO_FLEE),
    /** A walking skeleton. */
    SKELETON(Temperament.HOSTILE, Habitat.ANYWHERE, Species.SKELETON_HEALTH, Speeds.NONE, Species.NO_FLEE),
    /** A chest that wakes when the player comes close. */
    MIMIC(Temperament.HOSTILE, Habitat.ANYWHERE, Species.MIMIC_HEALTH, Speeds.NONE, Species.NO_FLEE),
    /** A small, quick animal of open land that runs from the player. */
    RABBIT(Temperament.PASSIVE, Habitat.OPEN_LAND, Species.RABBIT_HEALTH,
            new Speeds(Species.RABBIT_WANDER_PACE, Species.RABBIT_RUN_PACE), Species.RABBIT_FLEE_RADIUS),
    /** A heavy animal of the woods that only fights back when it is hurt. */
    BOAR(Temperament.DEFENSIVE, Habitat.WOODLAND, Species.BOAR_HEALTH,
            new Speeds(Species.BOAR_WANDER_PACE, Species.BOAR_RUN_PACE), Species.NO_FLEE),
    /** A bird of the water and its shores that flees onto the water. */
    DUCK(Temperament.PASSIVE, Habitat.WATERSIDE, Species.DUCK_HEALTH,
            new Speeds(Species.DUCK_WANDER_PACE, Species.DUCK_RUN_PACE), Species.DUCK_FLEE_RADIUS),
    /** A small animal that never leaves the water's edge and runs when the player is very close. */
    FROG(Temperament.PASSIVE, Habitat.WETLAND, Species.FROG_HEALTH,
            new Speeds(Species.FROG_WANDER_PACE, Species.FROG_RUN_PACE), Species.FROG_FLEE_RADIUS);

    // The balance table: health in hit points, paces in tiles per second, flee radius in tiles
    private static final double SLIME_HEALTH = 30.0;
    private static final double SKELETON_HEALTH = 30.0;
    private static final double MIMIC_HEALTH = 50.0;
    private static final double RABBIT_HEALTH = 8.0;
    private static final double RABBIT_WANDER_PACE = 1.0;
    private static final double RABBIT_RUN_PACE = 4.5;
    private static final double RABBIT_FLEE_RADIUS = 5.0;
    private static final double BOAR_HEALTH = 40.0;
    private static final double BOAR_WANDER_PACE = 0.8;
    private static final double BOAR_RUN_PACE = 3.0;
    private static final double DUCK_HEALTH = 8.0;
    private static final double DUCK_WANDER_PACE = 0.8;
    private static final double DUCK_RUN_PACE = 3.5;
    private static final double DUCK_FLEE_RADIUS = 5.0;
    private static final double FROG_HEALTH = 4.0;
    private static final double FROG_WANDER_PACE = 0.6;
    private static final double FROG_RUN_PACE = 3.0;
    private static final double FROG_FLEE_RADIUS = 3.0;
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

    /**
     * Gives how close the player may come before the species runs. Only a temperament that flees has a radius, so the
     * table can never make a hostile or a defensive species run.
     *
     * @return the flee radius in tiles, or 0 when the species never runs
     */
    public double fleeRadiusTiles() {
        return temperament.fleesFromPlayer() ? fleeRadiusTiles : NO_FLEE;
    }
}
