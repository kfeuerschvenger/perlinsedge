package com.feuerschvenger.perlinsedge.domain.strategies;

import com.feuerschvenger.perlinsedge.config.AppConfig.EnemyConfig.ChaseRange;
import com.feuerschvenger.perlinsedge.domain.entities.Entity;
import com.feuerschvenger.perlinsedge.domain.entities.Faction;
import com.feuerschvenger.perlinsedge.domain.entities.creatures.Creature;
import com.feuerschvenger.perlinsedge.domain.entities.creatures.CreatureContext;
import com.feuerschvenger.perlinsedge.domain.entities.creatures.Species;

/**
 * Movement of a boar: it wanders around its home like any animal and ignores the player, however close, until it is
 * hurt. A hit starts a chase that follows the rules of {@link ChaseLeash} with the {@link ChaseTrigger#PROVOKED}
 * trigger, so the chase never starts by proximity, and the boar walks to the player like a skeleton does, see
 * {@link WalkingChaser}. When the chase ends the boar goes back to wandering.
 */
public class BoarMovementStrategy implements CreatureMovementStrategy {
    /** How close the player must stay for the boar to keep chasing, in tiles. */
    private static final double KEEP_CHASING_TILES = 6.0;
    /** How far the player may get before the boar gives up at once, in tiles. */
    private static final double GIVE_UP_TILES = 12.0;
    /** How long the boar keeps chasing a player who is beyond the keep-chasing distance, in seconds. */
    private static final double LOSE_SECONDS = 4.0;
    /**
     * The chase distances of a boar, from the constants above. The aggro distance does not start a chase, only an
     * alert does.
     */
    private static final ChaseRange CHASE_RANGE = new ChaseRange(KEEP_CHASING_TILES, GIVE_UP_TILES, LOSE_SECONDS);

    private final AnimalMovementStrategy wander;
    private final WalkingChaser chaser;
    private final long wanderSeed;
    private final long chaseSeed;

    /**
     * Creates the movement of a boar that wanders around its home tile.
     *
     * @param homeX tile column the boar keeps near when it wanders
     * @param homeY tile row the boar keeps near when it wanders
     * @param wanderSeed seed of its wander, such as {@link SpawnSeed#of(int, int, int, SpawnSeed.Purpose)} for the
     *                   wander purpose
     * @param chaseSeed  seed of its waits for a tile another creature holds, which is another stream than the wander
     */
    public BoarMovementStrategy(int homeX, int homeY, long wanderSeed, long chaseSeed) {
        this.wanderSeed = wanderSeed;
        this.chaseSeed = chaseSeed;
        this.wander = new AnimalMovementStrategy(Species.BOAR, homeX, homeY, wanderSeed);
        this.chaser = new WalkingChaser(Species.BOAR.speeds().run(), CHASE_RANGE, chaseSeed, ChaseTrigger.PROVOKED);
    }

    /**
     * Runs one update of the boar: the chase first, and the wander when it is not chasing and has no step of the
     * chase left to finish. A boar that was hit in the middle of a wander step, with the player beside it, has no step
     * of the chase to finish, so the wander walks the rest of its step and stops on the tile centre it reserved; it
     * starts no new step while the chase lasts.
     *
     * @param self      the boar
     * @param deltaTime time since last update in seconds
     * @param context   what the boar can see of the world: the map, the player and the occupancy
     */
    @Override
    public void updateMovement(Creature self, double deltaTime, CreatureContext context) {
        chaser.update(self, deltaTime, context.map(), context.player(), context.occupancy());
        if (!chaser.hasPath() && (!chaser.isChasing() || !self.reachedPathTarget())) {
            wander.advance(self, deltaTime, context);
        }
    }

    /**
     * A hit makes the boar chase the player, from wherever it stands. Only a hit from a source of the {@link Faction#PLAYER}
     * faction provokes it: a hit from a monster or another animal does nothing, and so does one from an unknown
     * source, such as the plain damage of {@link Creature#takeDamage(double)}.
     *
     * @param self   the boar that was hurt
     * @param source who dealt the damage, or null when the source is not known
     */
    @Override
    public void onHurt(Creature self, Entity source) {
        if (source != null && source.faction() == Faction.PLAYER) {
            chaser.alert();
        }
    }

    /** @return true while the boar is chasing the player, which is when it fights back */
    public boolean isChasing() {
        return chaser.isChasing();
    }

    /** A boar hurries while it charges at the player. */
    @Override
    public boolean isRushing() {
        return isChasing();
    }

    /** @return the seed of the wander of this boar, for the tests that check the streams it draws from */
    long wanderSeed() {
        return wanderSeed;
    }

    /** @return the seed of the waits of the chase of this boar, for the tests that check the streams it draws from */
    long chaseSeed() {
        return chaseSeed;
    }
}
