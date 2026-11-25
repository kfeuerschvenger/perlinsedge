package com.feuerschvenger.perlinsedge.domain.strategies;

import com.feuerschvenger.perlinsedge.config.AppConfig.EnemyConfig.ChaseRange;

/**
 * Decides whether a creature is chasing the player, with the same rules for every type. A {@link ChaseTrigger} says
 * what starts the chase: the monsters start it when the player is within the aggro range, a creature that only fights
 * back starts it on an alert and never by proximity.
 * With the proximity trigger a chase starts when the player is within the aggro range. Once started it goes on
 * until the player passes the
 * leash range, which is larger than the aggro range so the edge does not flicker, or until the player has stayed
 * outside the aggro range for the lose time. A dead player ends the chase.
 * An enemy that is hurt from beyond its aggro range is alerted, see {@link #alert()}: the chase holds for the lose
 * time whatever the distance, so the attacker cannot shake it off by standing back at once.
 */
final class ChaseLeash {

    private final ChaseRange range;
    private final ChaseTrigger trigger;
    private boolean chasing;
    private double secondsOutsideAggro;
    private double alertSecondsLeft;

    /**
     * Creates a leash that is not chasing and starts a chase when the player comes within the aggro range.
     *
     * @param range the aggro, leash and lose distances of the enemy type
     */
    ChaseLeash(ChaseRange range) {
        this(range, ChaseTrigger.PROXIMITY);
    }

    /**
     * Creates a leash that is not chasing.
     *
     * @param range   the aggro, leash and lose distances of the creature
     * @param trigger what starts a chase: the player's approach, or only an alert
     */
    ChaseLeash(ChaseRange range, ChaseTrigger trigger) {
        this.range = range;
        this.trigger = trigger;
    }

    /**
     * Advances the chase decision by one update.
     *
     * @param distanceTiles distance from the enemy to the player in tiles
     * @param playerDead    true when there is nothing left to chase
     * @param deltaTime     seconds since the previous update
     * @return true when the enemy chases the player in this update
     */
    boolean update(double distanceTiles, boolean playerDead, double deltaTime) {
        if (playerDead) {
            release();
            return false;
        }
        if (!chasing) {
            if (trigger.startsAt(distanceTiles, range)) {
                chasing = true;
                secondsOutsideAggro = 0;
            }
            return chasing;
        }
        if (alertSecondsLeft > 0) {
            alertSecondsLeft = Math.max(0, alertSecondsLeft - deltaTime);
            return true;
        }
        if (distanceTiles > range.leashTiles()) {
            release();
        } else if (distanceTiles > range.aggroTiles()) {
            secondsOutsideAggro += deltaTime;
            if (secondsOutsideAggro >= range.loseSeconds()) {
                release();
            }
        } else {
            secondsOutsideAggro = 0;
        }
        return chasing;
    }

    /**
     * Starts a chase for an enemy that is hurt from beyond its aggro range. The chase holds for at least the lose
     * time whatever the distance, then the usual aggro, leash and lose rules apply, so the lose time counts from the
     * end of the alert. A second alert starts the hold again. A dead player still ends the chase.
     */
    void alert() {
        chasing = true;
        secondsOutsideAggro = 0;
        alertSecondsLeft = range.loseSeconds();
    }

    /** Ends the chase. */
    void release() {
        chasing = false;
        secondsOutsideAggro = 0;
        alertSecondsLeft = 0;
    }

    /** @return true while a chase is on */
    boolean isChasing() {
        return chasing;
    }
}
