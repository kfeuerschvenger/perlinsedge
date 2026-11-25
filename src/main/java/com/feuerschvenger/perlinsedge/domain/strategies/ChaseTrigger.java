package com.feuerschvenger.perlinsedge.domain.strategies;

import com.feuerschvenger.perlinsedge.config.AppConfig.EnemyConfig.ChaseRange;

/**
 * What starts a chase: the player coming close, or the creature being hurt. The rest of the chase, how far it follows
 * and when it gives up, is the same for both and lives in {@link ChaseLeash}.
 */
enum ChaseTrigger {
    /** The chase starts when the player is within the aggro range: the monsters. */
    PROXIMITY {
        /**
         * Starts the chase when the player is within the aggro range.
         *
         * @param distanceTiles distance from the creature to the player in tiles
         * @param range         the aggro, leash and lose distances of the creature
         * @return true when the player is within the aggro range
         */
        @Override
        boolean startsAt(double distanceTiles, ChaseRange range) {
            return distanceTiles <= range.aggroTiles();
        }
    },
    /** The chase starts only on an alert, never by proximity: the animals that fight back. */
    PROVOKED {
        /**
         * Never starts the chase by the player's approach, only an alert does.
         *
         * @param distanceTiles distance from the creature to the player in tiles
         * @param range         the aggro, leash and lose distances of the creature
         * @return always false
         */
        @Override
        boolean startsAt(double distanceTiles, ChaseRange range) {
            return false;
        }
    };

    /**
     * Tells whether a calm creature starts a chase at a distance from the player, without having been hurt.
     *
     * @param distanceTiles distance from the creature to the player in tiles
     * @param range         the aggro, leash and lose distances of the creature
     * @return true when the player's approach alone starts the chase
     */
    abstract boolean startsAt(double distanceTiles, ChaseRange range);
}
