package com.feuerschvenger.perlinsedge.domain.combat;

import com.feuerschvenger.perlinsedge.domain.entities.Entity;
import com.feuerschvenger.perlinsedge.domain.entities.Faction;
import com.feuerschvenger.perlinsedge.domain.entities.creatures.CreatureContext;

import java.util.Optional;

/**
 * A shot in flight, such as an arrow: a point that moves in a straight line over the map in tile space until it hits
 * something, meets a tile that blocks projectiles or runs out of range. A tile centre lies on whole coordinates, like
 * the position of an entity, so the point is on the tile whose centre is nearest.
 *
 * <p>The flight is swept in steps of at most {@link #MAX_STEP} tiles, and every step is a segment that is tested whole:
 * the shot stops at the first tile the segment touches that blocks projectiles, corners included, by the same rule as
 * {@link LineOfSight}, and it hits a target the segment passes within {@link #HIT_RADIUS} of, so a fast shot never
 * jumps over a thin wall or a creature and never slips between two blocking tiles that touch diagonally. The shot
 * carries the side of its shooter, which decides what it can hit through {@link ShotTargeting}, and it never hits its
 * own shooter. The position of the previous update is kept so the position can interpolate between updates, like an
 * entity.</p>
 */
public final class Projectile {

    /** How close a shot must come to the position of a target to hit it, in tiles. */
    public static final double HIT_RADIUS = 0.45;
    /** The longest stretch of the flight tested in one go, in tiles, well under the width of a tile. */
    public static final double MAX_STEP = 0.25;
    /** The range left below which the shot counts as having run out of range. */
    private static final double RANGE_EPSILON = 1.0e-9;
    /** One half, to find the tile a point is on. */
    private static final double HALF = 0.5;

    /** How the flight of a shot stands. */
    public enum Outcome {
        /** The shot is still flying. */
        FLYING,
        /** The shot hit an entity, see {@link Projectile#target()}. */
        HIT,
        /** The shot met a tile that blocks projectiles and stopped on the last open point before it. */
        BLOCKED,
        /** The shot flew its whole range and drops where it is. */
        EXPIRED
    }

    /** The entity that fired the shot, which the shot passes through. */
    private final Entity shooter;
    /** The side of the shooter, which decides what the shot can hit. */
    private final Faction faction;
    /** The speed, range, damage and ammunition policy of the shot. */
    private final ProjectileProfile profile;
    /** The X component of the direction of flight, of unit length together with {@link #directionY}. */
    private final double directionX;
    /** The Y component of the direction of flight. */
    private final double directionY;
    /** The X position of the shot in tile space. */
    private double x;
    /** The Y position of the shot in tile space. */
    private double y;
    /** The X position the shot had at the start of the last update. */
    private double prevX;
    /** The Y position the shot had at the start of the last update. */
    private double prevY;
    /** The X position the shot had at the start of the step it is taking, where the segment it tests begins. */
    private double stepFromX;
    /** The Y position the shot had at the start of the step it is taking. */
    private double stepFromY;
    /** How much of the range the shot can still fly, in tiles. */
    private double distanceLeft;
    /** How the flight stands. */
    private Outcome outcome = Outcome.FLYING;
    /** The entity the shot hit, or null while it has hit none. */
    private Entity target;

    /**
     * Creates a shot at a point, flying along a direction.
     *
     * @param shooter  the entity that fires it, which the shot never hits
     * @param originX  the X position the shot starts at, in tile space
     * @param originY  the Y position the shot starts at, in tile space
     * @param aimX     the X component of the direction, which is scaled to unit length together with {@code aimY}
     * @param aimY     the Y component of the direction
     * @param profile  the speed, range, damage and ammunition policy of the shot
     * @throws IllegalArgumentException when the direction has no length or is not a finite number
     */
    public Projectile(Entity shooter, double originX, double originY, double aimX, double aimY,
                      ProjectileProfile profile) {
        final double length = Math.hypot(aimX, aimY);
        if (!(length > 0) || !Double.isFinite(length)) {
            throw new IllegalArgumentException("a shot needs a direction to fly in");
        }
        this.shooter = shooter;
        this.faction = shooter.faction();
        this.profile = profile;
        this.directionX = aimX / length;
        this.directionY = aimY / length;
        this.x = originX;
        this.y = originY;
        this.prevX = originX;
        this.prevY = originY;
        this.stepFromX = originX;
        this.stepFromY = originY;
        this.distanceLeft = profile.range();
    }

    /**
     * Creates a shot that leaves the position of its shooter and flies toward a point.
     *
     * @param shooter the entity that fires it
     * @param aimX    the X position of the point aimed at, in tile space
     * @param aimY    the Y position of the point aimed at, in tile space
     * @param profile the speed, range, damage and ammunition policy of the shot
     * @return the shot, at the position of the shooter
     * @throws IllegalArgumentException when the point is where the shooter stands
     */
    public static Projectile aimedAt(Entity shooter, double aimX, double aimY, ProjectileProfile profile) {
        return new Projectile(shooter, shooter.getPosX(), shooter.getPosY(), aimX - shooter.getPosX(),
                aimY - shooter.getPosY(), profile);
    }

    /**
     * Flies the shot for a stretch of time: it moves along its direction in steps of at most {@link #MAX_STEP}, and
     * stops at the first step whose segment touches a tile that blocks projectiles or passes within reach of a target.
     * A shot that has stopped does not move again.
     *
     * @param deltaTime seconds to fly for
     * @param world     the map, the player and the creatures the shot can meet
     */
    public void fly(double deltaTime, CreatureContext world) {
        prevX = x;
        prevY = y;
        var budget = Math.min(profile.speed() * deltaTime, distanceLeft);
        while (outcome == Outcome.FLYING && budget > 0) {
            final double step = Math.min(budget, MAX_STEP);
            advance(step, world);
            budget -= step;
        }
        if (outcome == Outcome.FLYING && distanceLeft <= RANGE_EPSILON) {
            outcome = Outcome.EXPIRED;
        }
    }

    /** Moves the shot one step and settles what the segment of the step met. */
    private void advance(double step, CreatureContext world) {
        stepFromX = x;
        stepFromY = y;
        x += directionX * step;
        y += directionY * step;
        distanceLeft -= step;
        if (TileSweep.isBlocked(world.map(), stepFromX, stepFromY, x, y)) {
            x = stepFromX;
            y = stepFromY;
            outcome = Outcome.BLOCKED;
            return;
        }
        final var found = faction.targeting().find(this, world);
        if (found.isPresent()) {
            target = found.get();
            outcome = Outcome.HIT;
        }
    }

    /**
     * Tells whether an entity is the one that fired the shot.
     *
     * @param entity the entity to ask about
     * @return true for the shooter
     */
    public boolean isShooter(Entity entity) {
        return entity == shooter;
    }

    /**
     * Tells whether an entity is close enough to the shot to be hit by it.
     *
     * @param entity the entity to ask about
     * @return true when the entity stands within {@link #HIT_RADIUS} of the segment of the step the shot just took
     */
    public boolean reaches(Entity entity) {
        return distanceSquaredTo(entity) <= HIT_RADIUS * HIT_RADIUS;
    }

    /**
     * Gives the squared distance from the segment of the step the shot just took to an entity, in tiles.
     *
     * @param entity the entity to measure to
     * @return the squared distance from the position of the entity to the nearest point of the segment
     */
    public double distanceSquaredTo(Entity entity) {
        final var alongX = x - stepFromX;
        final var alongY = y - stepFromY;
        final var lengthSquared = alongX * alongX + alongY * alongY;
        final var fromX = entity.getPosX() - stepFromX;
        final var fromY = entity.getPosY() - stepFromY;
        final var share = lengthSquared > 0
                ? Math.clamp((fromX * alongX + fromY * alongY) / lengthSquared, 0.0, 1.0)
                : 0.0;
        final var dx = fromX - alongX * share;
        final var dy = fromY - alongY * share;
        return dx * dx + dy * dy;
    }

    /** @return the column of the tile the shot is on */
    public int tileX() {
        return (int) Math.floor(x + HALF);
    }

    /** @return the row of the tile the shot is on */
    public int tileY() {
        return (int) Math.floor(y + HALF);
    }

    /**
     * Gives the X position between the last two updates, to interpolate between updates.
     *
     * @param alpha how far between the previous update (0) and the last one (1) the frame is
     * @return the interpolated X, in tile space
     */
    public double getInterpolatedX(double alpha) {
        return prevX + (x - prevX) * alpha;
    }

    /**
     * Gives the Y position between the last two updates, to interpolate between updates.
     *
     * @param alpha how far between the previous update (0) and the last one (1) the frame is
     * @return the interpolated Y, in tile space
     */
    public double getInterpolatedY(double alpha) {
        return prevY + (y - prevY) * alpha;
    }

    /** @return the X position in tile space */
    public double getX() {
        return x;
    }

    /** @return the Y position in tile space */
    public double getY() {
        return y;
    }

    /** @return the X position the shot had at the start of the last update */
    public double getPrevX() {
        return prevX;
    }

    /** @return the Y position the shot had at the start of the last update */
    public double getPrevY() {
        return prevY;
    }

    /** @return the X component of the unit direction of flight */
    public double directionX() {
        return directionX;
    }

    /** @return the Y component of the unit direction of flight */
    public double directionY() {
        return directionY;
    }

    /** @return how many tiles of its range the shot can still fly */
    public double distanceLeft() {
        return distanceLeft;
    }

    /** @return the health the shot takes off what it hits */
    public double damage() {
        return profile.damage();
    }

    /** @return the policy that decides what becomes of the ammunition of the shot */
    public AmmoRecovery recovery() {
        return profile.recovery();
    }

    /** @return the entity that fired the shot */
    public Entity shooter() {
        return shooter;
    }

    /** @return the side of the shooter */
    public Faction faction() {
        return faction;
    }

    /** @return how the flight stands */
    public Outcome outcome() {
        return outcome;
    }

    /** @return true once the shot hit something, met a blocking tile or ran out of range */
    public boolean isDone() {
        return outcome != Outcome.FLYING;
    }

    /** @return the entity the shot hit, empty while it has hit none */
    public Optional<Entity> target() {
        return Optional.ofNullable(target);
    }
}
