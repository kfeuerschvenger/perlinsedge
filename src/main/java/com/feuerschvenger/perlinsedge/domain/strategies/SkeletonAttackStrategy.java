package com.feuerschvenger.perlinsedge.domain.strategies;

import com.feuerschvenger.perlinsedge.domain.combat.Projectile;
import com.feuerschvenger.perlinsedge.domain.combat.ProjectileProfile;
import com.feuerschvenger.perlinsedge.domain.entities.creatures.Creature;
import com.feuerschvenger.perlinsedge.domain.entities.creatures.CreatureContext;

/**
 * Attack of a skeleton, in two bands. Within {@link #ATTACK_RANGE_TILES} it strikes the player in melee, as every
 * {@link MeleeAttackStrategy} does. From {@link #SHOT_MIN_TILES} to {@link #SHOT_MAX_TILES} it shoots an arrow of
 * {@link #ARROW_DAMAGE} at the player, provided its {@link Lookout} sees the player and its cooldown is over. Between
 * the two bands, and beyond them, it does nothing. Melee and arrows share one cooldown, since a skeleton has one attack
 * timer. The arrow flies at the position the player has when it is shot, hits only the player and the tiles that stop
 * shots, and is lost where it lands. The strategy owns the lookout and advances it on every update, and the movement of
 * the same skeleton can share it to know when to hold its ground.
 */
public class SkeletonAttackStrategy extends MeleeAttackStrategy {
    /** Distance in tiles from which a skeleton hits. */
    public static final double ATTACK_RANGE_TILES = 1.5;
    /** Distance in tiles from which a skeleton shoots. */
    public static final double SHOT_MIN_TILES = 2.0;
    /** Distance in tiles up to which a skeleton shoots. */
    public static final double SHOT_MAX_TILES = 7.0;
    /** Health an arrow of a skeleton takes off the player. */
    public static final double ARROW_DAMAGE = 6.0;
    /** How far past the player an arrow flies when it misses, in tiles, on top of the distance it was shot from. */
    private static final double OVERSHOOT_TILES = 1.0;

    /** Whether the line to the player is clear, looked at every {@link Lookout#LOOK_INTERVAL_SECONDS}. */
    private final Lookout lookout;

    /** Creates the attack of a skeleton with a lookout of its own. */
    public SkeletonAttackStrategy() {
        this(new Lookout(SHOT_MAX_TILES));
    }

    /**
     * Creates the attack of a skeleton around a lookout that its movement can share.
     *
     * @param lookout whether the line to the player is clear, which this strategy advances on every update
     */
    public SkeletonAttackStrategy(Lookout lookout) {
        super(ATTACK_RANGE_TILES);
        this.lookout = lookout;
    }

    /**
     * Strikes the player when within reach, otherwise shoots when the player stands in the shooting band and is in
     * sight, and in both cases starts the cooldown.
     *
     * @param self      the skeleton
     * @param deltaTime time since last update in seconds
     * @param context   what the skeleton can see of the world: the map, the player, the occupancy and where shots go
     */
    @Override
    public void updateAttack(Creature self, double deltaTime, CreatureContext context) {
        lookout.look(deltaTime, self, context);
        if (super.canAttack(self, context)) {
            strike(self, context);
        } else if (canShoot(self, context)) {
            shoot(self, context);
        }
    }

    /**
     * Tells whether the skeleton may attack now, in melee or with an arrow.
     *
     * @param self    the skeleton
     * @param context what the skeleton can see of the world
     * @return true when the player is within reach, or in the shooting band and in sight, with the cooldown over
     */
    @Override
    public boolean canAttack(Creature self, CreatureContext context) {
        return super.canAttack(self, context) || canShoot(self, context);
    }

    /** Tells whether an arrow can be shot: the cooldown is over, the player is in the band and the lookout sees it. */
    private boolean canShoot(Creature self, CreatureContext context) {
        final var player = context.player();
        if (!self.isReadyToAttack() || player.isDead() || !lookout.seesPlayer()) {
            return false;
        }
        final double distance = Math.hypot((double) player.getCurrentTileX() - self.getCurrentTileX(),
                (double) player.getCurrentTileY() - self.getCurrentTileY());
        return distance >= SHOT_MIN_TILES && distance <= SHOT_MAX_TILES;
    }

    /** Shoots an arrow at the player, and starts the cooldown only when the world takes the shot. */
    private static void shoot(Creature self, CreatureContext context) {
        final var player = context.player();
        final var profile = ProjectileProfile.monsterArrow(ARROW_DAMAGE, SHOT_MAX_TILES + OVERSHOOT_TILES);
        final var arrow = Projectile.aimedAt(self, player.getPosX(), player.getPosY(), profile);
        if (context.projectiles().launch(arrow)) {
            self.resetAttackCooldown();
        }
    }
}
