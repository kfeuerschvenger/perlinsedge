package com.feuerschvenger.perlinsedge.domain.entities.enemies;

import com.feuerschvenger.perlinsedge.domain.entities.creatures.Species;
import com.feuerschvenger.perlinsedge.domain.strategies.SlimeAttackStrategy;
import com.feuerschvenger.perlinsedge.domain.strategies.SlimeMovementStrategy;
import com.feuerschvenger.perlinsedge.domain.strategies.SpawnSeed;
import com.feuerschvenger.perlinsedge.domain.utils.Rgba;
import java.util.Random;

/**
 * Represents a Slime enemy with unique jumping movement and varied coloration.
 * Slimes exhibit bouncy movement patterns and come in various colors.
 */
public class Slime extends Enemy {
    // ==================================================================
    //  Configuration Constants
    // ==================================================================
    private static final double MAX_HEALTH = Species.SLIME.maxHealth();
    private static final double ATTACK_DAMAGE = 10.0;
    private static final double ATTACK_COOLDOWN = 1.0;

    private static final double BASE_RENDER_OFFSET_Y = -8.0;

    // Color variants
    private static final Rgba[] COLOR_VARIANTS = {
            Rgba.LIGHT_GREEN.scaleBrightness(0.8),
            Rgba.LIGHT_BLUE.scaleBrightness(0.8),
            Rgba.LIGHT_PINK.scaleBrightness(0.8)
    };

    /** Weights of the tile coordinates in the rest of a slime: the reciprocals of the golden and the plastic ratio. */
    private static final double REST_WEIGHT_X = 0.6180339887498949;
    private static final double REST_WEIGHT_Y = 0.7548776662466927;

    /** Hash primes that mix the tile coordinates into a breath phase, and the number of phases it spreads over. */
    private static final int BREATH_HASH_PRIME_X = 73_856_093;
    private static final int BREATH_HASH_PRIME_Y = 19_349_663;
    private static final int BREATH_PHASE_MASK = 0xFF;
    private static final double BREATH_PHASE_COUNT = 256.0;

    // Shared random generator
    private static final Random RANDOM = new Random();

    /** The breath phase of the slime, fixed at spawn, see {@link #getBreathPhase()}. */
    private final double breathPhase;
    /** The hop of the slime, the same object the base holds as its movement strategy, typed for slime queries. */
    private final SlimeMovementStrategy movement;
    /** The strike of the slime, the same object the base holds as its attack strategy. */
    private final SlimeAttackStrategy strike;

    // ==================================================================
    //  Constructor
    // ==================================================================

    /**
     * Creates a new Slime at the specified position with random coloration.
     *
     * @param startX Initial X-coordinate (tile position)
     * @param startY Initial Y-coordinate (tile position)
     */
    public Slime(int startX, int startY) {
        this(startX, startY,
                new SlimeMovementStrategy(SpawnSeed.of(startX, startY), restFractionAt(startX, startY)));
    }

    /** Wires the strike of the slime to the hop it shares its state with. */
    private Slime(int startX, int startY, SlimeMovementStrategy movement) {
        this(startX, startY, movement, new SlimeAttackStrategy(movement));
    }

    /** Builds the slime from its two strategies, which it keeps typed and which must be paired. */
    private Slime(int startX, int startY, SlimeMovementStrategy movement, SlimeAttackStrategy strike) {
        super(startX, startY, MAX_HEALTH, ATTACK_DAMAGE, ATTACK_COOLDOWN, movement, paired(movement, strike));
        this.movement = movement;
        this.strike = strike;
        setColor(selectRandomColor());
        this.breathPhase = breathPhaseAt(startX, startY);
    }

    /** Returns the strike when it reads the jump of the given movement, and refuses it otherwise. */
    private static SlimeAttackStrategy paired(SlimeMovementStrategy movement, SlimeAttackStrategy strike) {
        if (!strike.isPairedWith(movement)) {
            throw new IllegalArgumentException("The strike of a slime must read the jump of its own movement");
        }
        return strike;
    }

    /**
     * Gives the hop of the slime, typed so the renderer and the tests read its jump without a cast.
     *
     * @return the movement strategy of this slime
     */
    @Override
    public SlimeMovementStrategy getMovementStrategy() {
        return movement;
    }

    /**
     * Gives the strike of the slime, typed so the renderer and the tests read its squash without a cast.
     *
     * @return the attack strategy of this slime
     */
    @Override
    public SlimeAttackStrategy getAttackStrategy() {
        return strike;
    }

    /**
     * Where in its breath the slime is at clock zero, in breaths. It follows from the tile the slime spawned on, so it
     * is the same on every run and every frame, and slimes on neighbouring tiles breathe out of step.
     *
     * @return the phase, from 0 up to but not including 1
     */
    @Override
    public double getBreathPhase() {
        return breathPhase;
    }

    /**
     * Where the rest between hops of a slime falls in its range. It is the fractional part of a weighted sum of the
     * coordinates with two irrational weights, so the rest of any tile differs from that of each of the eight
     * tiles around it by at least 0.1368 of the range, about 25 ms, which is more than a tick at 60 updates per second.
     * Slimes that spawned on neighbouring tiles therefore never hop in lockstep. The rest is fixed at spawn, so the
     * guarantee is about spawn tiles only: slimes that have moved can stand next to each other with any two rests.
     */
    private static double restFractionAt(int tileX, int tileY) {
        final double sum = tileX * REST_WEIGHT_X + tileY * REST_WEIGHT_Y;
        return sum - Math.floor(sum);
    }

    /** Spreads spawn tiles over 256 phases with a hash of the coordinates. */
    private static double breathPhaseAt(int tileX, int tileY) {
        return (((tileX * BREATH_HASH_PRIME_X) ^ (tileY * BREATH_HASH_PRIME_Y)) & BREATH_PHASE_MASK) / BREATH_PHASE_COUNT;
    }

    // ==================================================================
    //  Rendering Methods
    // ==================================================================

    /**
     * Calculates vertical render offset based on jump state.
     * During jumps, slimes rise according to a sine wave pattern.
     *
     * @return Vertical offset for rendering
     */
    @Override
    public double getRenderOffsetY() {
        if (movement.isJumping()) {
            return calculateJumpOffset(movement);
        }
        return BASE_RENDER_OFFSET_Y;
    }

    /**
     * Gives how far the squash that telegraphs the next strike has gone.
     *
     * @return 0 when the slime is not squashing, rising to 1 at the moment of the strike
     */
    @Override
    public double getWindupProgress() {
        return strike.getWindupProgress();
    }

    // ==================================================================
    //  Behavior Methods
    // ==================================================================

    /**
     * Gives the species of a slime.
     *
     * @return {@link Species#SLIME}
     */
    @Override
    public Species species() {
        return Species.SLIME;
    }

    // ==================================================================
    //  Helper Methods
    // ==================================================================

    /**
     * Selects a random color variant for the slime.
     */
    private static Rgba selectRandomColor() {
        return COLOR_VARIANTS[RANDOM.nextInt(COLOR_VARIANTS.length)];
    }

    /**
     * Calculates vertical offset during jump animation.
     * Uses sine wave for smooth bouncing motion.
     *
     * @param movement Active movement strategy
     * @return Current jump offset
     */
    private static double calculateJumpOffset(SlimeMovementStrategy movement) {
        final double jumpPhase = movement.getJumpPhase();
        final double jumpHeight = Math.sin(jumpPhase * Math.PI) * SlimeMovementStrategy.JUMP_HEIGHT_FACTOR;
        return BASE_RENDER_OFFSET_Y - jumpHeight;
    }

}
