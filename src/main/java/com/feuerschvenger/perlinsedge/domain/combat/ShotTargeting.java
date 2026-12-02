package com.feuerschvenger.perlinsedge.domain.combat;

import com.feuerschvenger.perlinsedge.domain.entities.Entity;
import com.feuerschvenger.perlinsedge.domain.entities.Player;
import com.feuerschvenger.perlinsedge.domain.entities.creatures.Creature;
import com.feuerschvenger.perlinsedge.domain.entities.creatures.CreatureContext;

import java.util.Optional;

/**
 * Which entities a shot can hit, decided by the side of its shooter. Every faction answers with one of these, so the
 * flight of a shot never branches on who fired it. A shot never hits its own shooter.
 */
public enum ShotTargeting {
    /** A shot that hits the nearest creature within reach, which is what the player's arrows do. */
    CREATURES {
        /** {@inheritDoc} */
        @Override
        public Optional<Entity> find(Projectile shot, CreatureContext world) {
            Creature nearest = null;
            for (var dx = -1; dx <= 1; dx++) {
                for (var dy = -1; dy <= 1; dy++) {
                    nearest = nearer(shot, nearest, world.occupancy().ownerOf(shot.tileX() + dx, shot.tileY() + dy));
                }
            }
            return Optional.ofNullable(nearest);
        }

        /**
         * Picks the creature of two that is closer to a shot, ignoring a candidate that is absent, out of reach or the
         * shooter.
         *
         * @param shot      the shot
         * @param best      the closest creature so far, or null for none
         * @param candidate the creature to weigh, or null for none
         * @return the closer of the two, or null when neither can be hit
         */
        private static Creature nearer(Projectile shot, Creature best, Creature candidate) {
            if (candidate == null || shot.isShooter(candidate) || !shot.reaches(candidate)) {
                return best;
            }
            if (best == null || shot.distanceSquaredTo(candidate) < shot.distanceSquaredTo(best)) {
                return candidate;
            }
            return best;
        }
    },
    /** A shot that hits only the player, which is what the arrows of monsters do: no creature is ever hit. */
    PLAYER_ONLY {
        /** {@inheritDoc} */
        @Override
        public Optional<Entity> find(Projectile shot, CreatureContext world) {
            final Player player = world.player();
            if (player == null || player.isDead() || shot.isShooter(player) || !shot.reaches(player)) {
                return Optional.empty();
            }
            return Optional.of(player);
        }
    };

    /**
     * Finds the entity a shot hits where it is now.
     *
     * @param shot  the shot, at the point it has just reached
     * @param world the map, the player and the creatures
     * @return the entity within {@link Projectile#HIT_RADIUS} of the shot, empty when there is none
     */
    public abstract Optional<Entity> find(Projectile shot, CreatureContext world);
}
