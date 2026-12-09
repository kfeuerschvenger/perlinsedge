package com.feuerschvenger.perlinsedge.domain.entities;

import com.feuerschvenger.perlinsedge.domain.combat.Projectile;
import com.feuerschvenger.perlinsedge.domain.combat.ShotImpacts;
import lombok.extern.slf4j.Slf4j;

/**
 * Base class for all game entities (Player, Enemies, NPCs, etc.).
 * Provides core functionality for positioning, health management, death handling,
 * and smooth rendering through position interpolation.
 */
@Slf4j
public abstract class Entity {
    // ==================================================================
    //  Direction Constants (8-way movement)
    // ==================================================================

    public static final int DIR_UP = 0;
    public static final int DIR_UP_RIGHT = 1;
    public static final int DIR_RIGHT = 2;
    public static final int DIR_DOWN_RIGHT = 3;
    public static final int DIR_DOWN = 4;
    public static final int DIR_DOWN_LEFT = 5;
    public static final int DIR_LEFT = 6;
    public static final int DIR_UP_LEFT = 7;

    // ==================================================================
    //  Position State
    // ==================================================================

    // Tile-based coordinates
    // Current tile position
    protected int currentTileX;
    protected int currentTileY;
    // Movement target tile position
    protected int targetTileX;
    protected int targetTileY;

    // Interpolated positions for smooth rendering
    // Previous frame's position
    protected double prevX;
    protected double prevY;
    // Current frame's position
    protected double posX;
    protected double posY;

    // ==================================================================
    //  Health State
    // ==================================================================

    protected double health;
    protected final double maxHealth;  // Immutable max health
    protected boolean isDead;

    // ==================================================================
    //  Constructor
    // ==================================================================

    /**
     * Creates a new entity at the specified position.
     *
     * @param startX    Initial X tile coordinate
     * @param startY    Initial Y tile coordinate
     * @param maxHealth Maximum health for this entity
     */
    protected Entity(int startX, int startY, double maxHealth) {
        this.maxHealth = maxHealth;
        this.health = maxHealth;
        setPosition(startX, startY);
    }

    // ==================================================================
    //  Public API - Position Management
    // ==================================================================

    /**
     * Immediately sets the entity's position, resetting all movement and interpolation.
     *
     * @param x New X tile coordinate
     * @param y New Y tile coordinate
     */
    public final void setPosition(int x, int y) {
        this.currentTileX = x;
        this.currentTileY = y;
        this.targetTileX = x;
        this.targetTileY = y;
        this.posX = x;
        this.posY = y;
        this.prevX = x;
        this.prevY = y;
    }

    /**
     * Stores the current position as the previous position for interpolation.
     * Should be called at the beginning of each frame update.
     */
    public void snapshot() {
        prevX = posX;
        prevY = posY;
    }

    /**
     * Calculates an interpolated position for smooth rendering.
     *
     * @param alpha Interpolation factor (0.0 = previous frame, 1.0 = current frame)
     * @return Array containing [interpolatedX, interpolatedY]
     */
    public double[] getInterpolatedPosition(double alpha) {
        double x = prevX + (posX - prevX) * alpha;
        double y = prevY + (posY - prevY) * alpha;
        return new double[]{x, y};
    }

    /**
     * Interpolated X position, the scalar form of {@link #getInterpolatedPosition(double)} that allocates nothing.
     *
     * @param alpha Interpolation factor (0.0 = previous frame, 1.0 = current frame)
     * @return interpolated X
     */
    public double getInterpolatedX(double alpha) {
        return prevX + (posX - prevX) * alpha;
    }

    /**
     * Interpolated Y position, the scalar form of {@link #getInterpolatedPosition(double)} that allocates nothing.
     *
     * @param alpha Interpolation factor (0.0 = previous frame, 1.0 = current frame)
     * @return interpolated Y
     */
    public double getInterpolatedY(double alpha) {
        return prevY + (posY - prevY) * alpha;
    }

    /**
     * Checks if the entity has reached its movement target.
     */
    public boolean reachedPathTarget() {
        return targetTileX == currentTileX && targetTileY == currentTileY;
    }

    // ==================================================================
    //  Public API - Health Management
    // ==================================================================

    /**
     * Applies damage to the entity and triggers death if health reaches zero.
     *
     * @param amount Damage amount to apply
     */
    public void takeDamage(double amount) {
        if (isDead) {
            return;
        }

        health = Math.max(0, health - amount);

        if (health <= 0) {
            handleDeath();
        }
    }

    /**
     * Restores health, never beyond the maximum. A dead entity is not healed: it comes back through
     * {@link #revive(int, int)}.
     *
     * @param amount Health to restore; zero or less changes nothing
     * @return the health actually restored, 0 when the entity is dead, already at full health or amount is not positive
     */
    public double heal(double amount) {
        if (isDead || amount <= 0) {
            return 0;
        }

        final double restored = Math.min(amount, maxHealth - health);
        health += restored;
        return restored;
    }

    /**
     * Handles death logic. Can be overridden by subclasses for custom behavior.
     */
    public void handleDeath() {
        if (isDead) {
            return;
        }

        isDead = true;
        log.info("{} has died", this.getClass().getSimpleName());
    }

    /**
     * Revives the entity at a new position with full health.
     *
     * @param x X tile coordinate for respawn
     * @param y Y tile coordinate for respawn
     */
    public void revive(int x, int y) {
        isDead = false;
        health = maxHealth;
        setPosition(x, y);
        log.info("{} respawned at ({}, {})", this.getClass().getSimpleName(), x, y);
    }

    // ==================================================================
    //  Abstract Methods
    // ==================================================================

    /**
     * Gets the vertical render offset for this entity.
     * Implementations should return the appropriate offset for their sprite.
     */
    public abstract double getRenderOffsetY();

    /**
     * Gives the side this entity fights for, which decides who its blows provoke and who it may hurt.
     *
     * @return the faction of this entity
     */
    public abstract Faction faction();

    /**
     * Takes a shot that has hit this entity: the entity hands itself to the matching method of the impacts, so the
     * world reacts to a hit on a creature and to a hit on the player without asking which one it was.
     *
     * @param shot    the shot that hit this entity
     * @param impacts what the world does when a shot lands
     */
    public abstract void receive(Projectile shot, ShotImpacts impacts);

    // ==================================================================
    //  Getters
    // ==================================================================

    // Position accessors
    public double getPosX() { return posX; }
    public double getPosY() { return posY; }
    public double getPrevX() { return prevX; }
    public double getPrevY() { return prevY; }
    public int getCurrentTileX() { return currentTileX; }
    public int getCurrentTileY() { return currentTileY; }
    public int getTargetTileX() { return targetTileX; }
    public int getTargetTileY() { return targetTileY; }

    // Health accessors
    public double getHealth() { return health; }
    public double getMaxHealth() { return maxHealth; }
    public boolean isDead() { return isDead; }

    // ==================================================================
    //  Setters
    // ==================================================================

    public void setPosX(double posX) { this.posX = posX; }
    public void setPosY(double posY) { this.posY = posY; }
    public void setCurrentTileX(int currentTileX) { this.currentTileX = currentTileX; }
    public void setCurrentTileY(int currentTileY) { this.currentTileY = currentTileY; }
    public void setTargetTileX(int targetTileX) { this.targetTileX = targetTileX; }
    public void setTargetTileY(int targetTileY) { this.targetTileY = targetTileY; }

}
