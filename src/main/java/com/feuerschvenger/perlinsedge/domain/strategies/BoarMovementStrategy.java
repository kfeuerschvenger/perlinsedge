package com.feuerschvenger.perlinsedge.domain.strategies;

import com.feuerschvenger.perlinsedge.config.AppConfig.EnemyConfig.ChaseRange;
import com.feuerschvenger.perlinsedge.domain.entities.AnimalProvoker;
import com.feuerschvenger.perlinsedge.domain.entities.Entity;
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
    /**
     * The chase distances of a boar: it keeps chasing while the player is within 6 tiles, gives up at once beyond 12
     * and after 4 seconds outside 6. The aggro distance does not start a chase, only an alert does.
     */
    private static final ChaseRange CHASE_RANGE = new ChaseRange(6.0, 12.0, 4.0);

    private final AnimalMovementStrategy wander;
    private final WalkingChaser chaser;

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
        this.wander = new AnimalMovementStrategy(Species.BOAR, homeX, homeY, wanderSeed);
        this.chaser = new WalkingChaser(Species.BOAR.speeds().run(), CHASE_RANGE, chaseSeed, ChaseTrigger.PROVOKED);
    }

    /**
     * Runs one update of the boar: the chase first, and the wander when it is not chasing and has no step of the
     * chase left to finish.
     *
     * @param self      the boar
     * @param deltaTime time since last update in seconds
     * @param context   what the boar can see of the world: the map, the player and the occupancy
     */
    @Override
    public void updateMovement(Creature self, double deltaTime, CreatureContext context) {
        chaser.update(self, deltaTime, context.map(), context.player(), context.occupancy());
        if (!chaser.isChasing() && !chaser.hasPath()) {
            wander.advance(self, deltaTime, context);
        }
    }

    /**
     * A hit makes the boar chase the player, from wherever it stands. Only a hit from an {@link AnimalProvoker}, which
     * is the player, provokes it: a hit from another creature does nothing, and so does one from an unknown source,
     * such as the plain damage of {@link Creature#takeDamage(double)}.
     *
     * @param self   the boar that was hurt
     * @param source who dealt the damage, or null when the source is not known
     */
    @Override
    public void onHurt(Creature self, Entity source) {
        if (source instanceof AnimalProvoker) {
            chaser.alert();
        }
    }

    /** @return true while the boar is chasing the player, which is when it fights back */
    public boolean isChasing() {
        return chaser.isChasing();
    }
}
