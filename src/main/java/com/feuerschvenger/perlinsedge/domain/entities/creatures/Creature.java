package com.feuerschvenger.perlinsedge.domain.entities.creatures;

import com.feuerschvenger.perlinsedge.domain.combat.Projectile;
import com.feuerschvenger.perlinsedge.domain.combat.ShotImpacts;
import com.feuerschvenger.perlinsedge.domain.entities.Entity;
import com.feuerschvenger.perlinsedge.domain.entities.Player;
import com.feuerschvenger.perlinsedge.domain.strategies.CreatureAttackStrategy;
import com.feuerschvenger.perlinsedge.domain.strategies.CreatureMovementStrategy;
import com.feuerschvenger.perlinsedge.domain.utils.Rgba;

/**
 * Abstract base of every living thing that moves about the world on its own, monsters and animals alike. It holds the
 * state they share, the attack cooldown and the colour, and the lifecycle they share: one final update that runs the
 * same steps in the same order for every creature. What differs is plugged in: movement and attack are strategies, a
 * hurt creature reacts through {@link #onHurt(Entity)}, and the branches say whether they are hostile.
 */
public abstract class Creature extends Entity {
    private static final Rgba DEFAULT_COLOR = Rgba.MAGENTA;
    /** Grace time before a creature that stopped counts as still, so a pause of one tick is not a stop. */
    private static final double MOVE_HOLD_SECONDS = 0.15;
    /** How long after a blow the creature counts as striking, in seconds. */
    private static final double STRIKE_HOLD_SECONDS = 0.4;

    protected Rgba color;
    protected double attackDamage;
    protected double attackCooldown;
    protected double attackTimer;
    protected final CreatureMovementStrategy movementStrategy;
    protected final CreatureAttackStrategy attackStrategy;
    /** The way the creature faces, taken from its last step. */
    private Facing facing = Facing.DOWN_RIGHT;
    /** Seconds since the creature last took a step. */
    private double secondsSinceMoved = MOVE_HOLD_SECONDS;
    /** How far the creature has walked since it was created, in tiles. */
    private double distanceWalked;
    /** The windup, the breath and the hop of the creature. */
    private final CreatureBody body;

    /**
     * Creates a creature with the still body.
     *
     * @param startX           initial x-coordinate (tile position)
     * @param startY           initial y-coordinate (tile position)
     * @param maxHealth        maximum health points
     * @param attackDamage     base damage per attack
     * @param attackCooldown   time between attacks (seconds)
     * @param movementStrategy movement behaviour
     * @param attackStrategy   attack behaviour
     */
    protected Creature(int startX, int startY, double maxHealth, double attackDamage, double attackCooldown,
                       CreatureMovementStrategy movementStrategy, CreatureAttackStrategy attackStrategy) {
        this(startX, startY, maxHealth, new AttackProfile(attackDamage, attackCooldown), movementStrategy,
                attackStrategy, CreatureBody.still());
    }

    /**
     * Creates a creature with a body of its own.
     *
     * @param startX           initial x-coordinate (tile position)
     * @param startY           initial y-coordinate (tile position)
     * @param maxHealth        maximum health points
     * @param attack           base damage and time between attacks
     * @param movementStrategy movement behaviour
     * @param attackStrategy   attack behaviour
     * @param body             the windup, the breath and the hop of the creature
     */
    protected Creature(int startX, int startY, double maxHealth, AttackProfile attack,
                       CreatureMovementStrategy movementStrategy, CreatureAttackStrategy attackStrategy,
                       CreatureBody body) {
        super(startX, startY, maxHealth);
        this.body = body;
        this.attackDamage = attack.damage();
        this.attackCooldown = attack.cooldown();
        this.attackTimer = 0.0;
        this.movementStrategy = movementStrategy;
        this.attackStrategy = attackStrategy;
        this.color = DEFAULT_COLOR;
    }

    /**
     * Gives the kind of creature this is, which a factory builds and a table keyed by species reads.
     *
     * @return the species
     */
    public abstract Species species();

    /**
     * Tells whether this creature is a threat to the player, which decides how the rest of the game treats it.
     *
     * @return true for monsters, false for animals
     */
    public abstract boolean isHostile();

    /**
     * Updates the creature among the others: it moves only to tiles no other creature holds, and the occupancy is
     * brought in line with its tiles before and after the move. This is the single update of every creature and it
     * is final, so subclasses add behaviour through {@link #afterUpdate(Player)} and every creature runs in the
     * same order: cooldown, movement, attack, hook.
     *
     * @param deltaTime time since last update (seconds)
     * @param context   the map, the player and the occupancy shared by every creature of the map
     */
    public final void update(double deltaTime, CreatureContext context) {
        final var occupancy = context.occupancy();
        updateAttackCooldown(deltaTime);
        occupancy.sync(this);
        final double fromX = posX;
        final double fromY = posY;
        movementStrategy.updateMovement(this, deltaTime, context);
        recordMotion(posX - fromX, posY - fromY, deltaTime);
        occupancy.sync(this);
        attackStrategy.updateAttack(this, deltaTime, context);
        afterUpdate(context.player());
    }

    /** Remembers the step of this update: the way the creature faces, how far it has walked, when it last moved. */
    private void recordMotion(double stepX, double stepY, double deltaTime) {
        final double length = Math.hypot(stepX, stepY);
        if (length > 0.0) {
            facing = Facing.after(facing, stepX, stepY);
            distanceWalked += length;
            secondsSinceMoved = 0.0;
        } else {
            secondsSinceMoved += deltaTime;
        }
    }

    /**
     * Gives the way the creature faces: the way of its last step, or the way it was built facing before it has moved.
     *
     * @return the facing
     */
    public Facing getFacing() {
        return facing;
    }

    /**
     * Gives how far the creature has walked since it was created, summing the length of every step it has taken.
     *
     * @return the distance in tiles
     */
    public double getDistanceWalked() {
        return distanceWalked;
    }

    /**
     * Gives what the creature is doing, from its own state: a blow struck in the last moments comes first, then a
     * creature that is on the move, which hurries when its movement says so, and otherwise it stands.
     *
     * @return the action
     */
    public final CreatureAction getAction() {
        if (isStriking()) {
            return CreatureAction.STRIKE;
        }
        if (secondsSinceMoved >= MOVE_HOLD_SECONDS) {
            return CreatureAction.IDLE;
        }
        return movementStrategy.isRushing() ? CreatureAction.RUSH : CreatureAction.MOVE;
    }

    /**
     * Gives the state of the body of the creature: its windup, its breath and its hop. A creature whose body does
     * none of this has the still body.
     *
     * @return the body
     */
    public final CreatureBody body() {
        return body;
    }

    /**
     * True while the cooldown of a creature that fights is running and still in the first moments after a strike. The
     * strike counts for no longer than the cooldown lasts, so a creature that strikes more often than the hold time
     * is not striking for ever.
     */
    private boolean isStriking() {
        final double holdSeconds = Math.min(STRIKE_HOLD_SECONDS, attackCooldown);
        return attackTimer > 0 && attackTimer > attackCooldown - holdSeconds;
    }

    /**
     * Hook that runs at the end of every update, after the movement and the attack. It does nothing by default.
     *
     * @param player player instance
     */
    protected void afterUpdate(Player player) {
        // No behaviour beyond the strategies by default
    }

    /**
     * Hook that runs when a living creature is about to take damage, before the damage is applied. By default the
     * movement strategy reacts, which is how a creature wakes up, flees or fights back; a branch can override it to
     * add a reaction of its own.
     *
     * @param source who dealt the damage, or null when the source is not known
     */
    protected void onHurt(Entity source) {
        movementStrategy.onHurt(this, source);
    }

    /**
     * Applies damage from a source: a creature that is alive reacts first through {@link #onHurt(Entity)}, then the
     * damage is applied, which can kill it. It is final, so no subclass can skip the reaction.
     *
     * @param amount damage amount to apply
     * @param source who dealt the damage, or null when the source is not known
     */
    public final void takeDamage(double amount, Entity source) {
        if (!isDead) {
            onHurt(source);
        }
        super.takeDamage(amount);
    }

    /**
     * Applies damage from an unknown source, see {@link #takeDamage(double, Entity)}. It is final and goes through
     * the same path as a damage with a source.
     *
     * @param amount damage amount to apply
     */
    @Override
    public final void takeDamage(double amount) {
        takeDamage(amount, null);
    }

    /**
     * Tells the world that a shot hit this creature.
     *
     * @param shot    the shot that hit
     * @param impacts what the world does when a shot lands
     */
    @Override
    public final void receive(Projectile shot, ShotImpacts impacts) {
        impacts.onCreatureHit(this, shot);
    }

    /**
     * Updates the attack cooldown timer.
     *
     * @param deltaTime time since last update (seconds)
     */
    public void updateAttackCooldown(double deltaTime) {
        attackTimer = Math.max(0, attackTimer - deltaTime);
    }

    /**
     * Checks if attack cooldown has expired.
     *
     * @return true if the creature can perform an attack
     */
    public boolean isReadyToAttack() {
        return attackTimer <= 0;
    }

    /**
     * Resets attack cooldown to maximum value.
     */
    public void resetAttackCooldown() {
        attackTimer = attackCooldown;
    }

    /** @return color of the creature */
    public Rgba getColor() {
        return color;
    }

    /** @return base damage per attack */
    public double getAttackDamage() {
        return attackDamage;
    }

    /** @return time between attacks (seconds) */
    public double getAttackCooldown() {
        return attackCooldown;
    }

    /** @return remaining attack cooldown time (seconds) */
    public double getAttackTimer() {
        return attackTimer;
    }

    /** @return configured movement strategy */
    public CreatureMovementStrategy getMovementStrategy() {
        return movementStrategy;
    }

    /** @return configured attack strategy */
    public CreatureAttackStrategy getAttackStrategy() {
        return attackStrategy;
    }

    /**
     * Sets the color of the creature.
     *
     * @param color new color value
     */
    public final void setColor(Rgba color) {
        this.color = color;
    }

    /**
     * Sets base damage per attack.
     *
     * @param attackDamage new damage value
     */
    public void setAttackDamage(double attackDamage) {
        this.attackDamage = attackDamage;
    }

    /**
     * Sets time between attacks.
     *
     * @param attackCooldown new cooldown duration (seconds)
     */
    public void setAttackCooldown(double attackCooldown) {
        this.attackCooldown = attackCooldown;
    }

    /**
     * Directly sets attack cooldown timer.
     *
     * @param attackTimer new cooldown value (seconds)
     */
    protected void setAttackTimer(double attackTimer) {
        this.attackTimer = attackTimer;
    }
}
