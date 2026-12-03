package com.feuerschvenger.perlinsedge.domain.entities.enemies;

import com.feuerschvenger.perlinsedge.domain.entities.creatures.Species;
import com.feuerschvenger.perlinsedge.domain.strategies.CreatureAttackStrategy;
import com.feuerschvenger.perlinsedge.domain.strategies.CreatureMovementStrategy;
import com.feuerschvenger.perlinsedge.domain.strategies.Lookout;
import com.feuerschvenger.perlinsedge.domain.strategies.SkeletonAttackStrategy;
import com.feuerschvenger.perlinsedge.domain.strategies.SkeletonMovementStrategy;
import com.feuerschvenger.perlinsedge.domain.strategies.SpawnSeed;

/**
 * Represents a Skeleton enemy that shoots from a distance and fights in melee up close. A skeleton stands still until
 * the player comes within its aggro range or hurts it (its movement strategy reacts to the hit), then walks toward the
 * player. Whenever it has a clear line of sight to the player and its cooldown is over, it shoots an arrow of
 * {@link SkeletonAttackStrategy#ARROW_DAMAGE} damage from {@link SkeletonAttackStrategy#SHOT_MIN_TILES} to
 * {@link SkeletonAttackStrategy#SHOT_MAX_TILES} tiles away, and it holds its ground instead of closing in while it sees
 * the player within {@link SkeletonMovementStrategy#HOLD_TILES} tiles. Within
 * {@link SkeletonAttackStrategy#ATTACK_RANGE_TILES} it strikes in melee. Its arrows hit only the player and are lost
 * where they land, and it drops up to three arrows with its bones when it dies. It is drawn with the bow drawn for the
 * moment after it shoots or strikes.
 */
public class Skeleton extends Enemy {
    // ==================================================================
    //  Default Configuration Constants
    // ==================================================================
    private static final double MAX_HEALTH = Species.SKELETON.maxHealth();
    private static final double ATTACK_DAMAGE = 8.0;
    /** Seconds between two attacks, whether the attack is an arrow or a strike in melee. */
    private static final double ATTACK_COOLDOWN = 2.5;

    // ==================================================================
    //  Constructors
    // ==================================================================

    /**
     * Creates a skeleton with the default behaviour: it chases the player when near, shoots arrows while it sees the
     * player and holds its ground, and strikes when adjacent.
     *
     * @param startX Initial x-coordinate (tile position)
     * @param startY Initial y-coordinate (tile position)
     */
    public Skeleton(int startX, int startY) {
        this(startX, startY, new Lookout(SkeletonAttackStrategy.SHOT_MAX_TILES));
    }

    /**
     * Creates a skeleton whose movement and attack share one lookout, so the line to the player is walked once.
     *
     * @param startX  Initial x-coordinate (tile position)
     * @param startY  Initial y-coordinate (tile position)
     * @param lookout whether the line to the player is clear, which the attack advances and the movement reads
     */
    private Skeleton(int startX, int startY, Lookout lookout) {
        this(startX, startY, new SkeletonMovementStrategy(SpawnSeed.of(startX, startY), lookout),
                new SkeletonAttackStrategy(lookout));
    }

    /**
     * Creates a skeleton with default attributes using custom strategies.
     *
     * @param startX            Initial x-coordinate (tile position)
     * @param startY            Initial y-coordinate (tile position)
     * @param movementStrategy  Custom movement behavior implementation
     * @param attackStrategy    Custom attack behavior implementation
     */
    public Skeleton(int startX, int startY,
                    CreatureMovementStrategy movementStrategy,
                    CreatureAttackStrategy attackStrategy) {
        this(startX, startY, MAX_HEALTH, ATTACK_DAMAGE,
                ATTACK_COOLDOWN, movementStrategy, attackStrategy);
    }

    /**
     * Creates a fully customizable skeleton instance.
     *
     * @param startX            Initial x-coordinate (tile position)
     * @param startY            Initial y-coordinate (tile position)
     * @param maxHealth         Maximum health points
     * @param attackDamage      Base damage per attack
     * @param attackCooldown    Time between attacks (seconds)
     * @param movementStrategy  Movement behavior implementation
     * @param attackStrategy    Attack behavior implementation
     */
    public Skeleton(int startX, int startY, double maxHealth, double attackDamage, double attackCooldown,
                    CreatureMovementStrategy movementStrategy, CreatureAttackStrategy attackStrategy) {
        super(startX, startY, maxHealth, attackDamage, attackCooldown, movementStrategy, attackStrategy);
    }

    // ==================================================================
    //  Core Game Loop Methods
    // ==================================================================

    /**
     * Gives the species of a skeleton.
     *
     * @return {@link Species#SKELETON}
     */
    @Override
    public Species species() {
        return Species.SKELETON;
    }

    // ==================================================================
    //  Rendering Properties
    // ==================================================================

    /**
     * Gives the vertical render offset of a skeleton.
     *
     * @return always 0, skeletons render at standard height
     */
    @Override
    public double getRenderOffsetY() {
        return 0; // Skeletons render at standard height
    }
}
