package com.feuerschvenger.perlinsedge.domain.strategies;

import com.feuerschvenger.perlinsedge.domain.combat.LineOfSight;
import com.feuerschvenger.perlinsedge.domain.entities.creatures.Creature;
import com.feuerschvenger.perlinsedge.domain.entities.creatures.CreatureContext;

/**
 * Remembers whether a creature has a clear line of sight to the player, looking again only every
 * {@link #LOOK_INTERVAL_SECONDS}, so a creature that shoots and a creature that holds its ground for the shot do not
 * walk the line between them on every update. The answer is at most one interval old, and it is "no" whenever the
 * player is farther than the range the lookout watches, without walking the line at all.
 *
 * <p>One owner advances the lookout once per update with {@link #look}, and anyone who shares it only reads
 * {@link #seesPlayer()}, so sharing never makes it look more often.</p>
 */
public final class Lookout {

    /** The longest time a look can be out of date, in seconds. */
    public static final double LOOK_INTERVAL_SECONDS = 0.25;

    /** The distance, in tiles, beyond which the player is not looked for. */
    private final double rangeTiles;
    /** Seconds left before the line is walked again, which is not positive when the next update looks. */
    private double secondsUntilLook;
    /** Whether the line was clear the last time it was walked. */
    private boolean clear;
    /** How many times the line has been walked, which the tests read to see how often the lookout looks. */
    private int looks;

    /**
     * Creates a lookout that has seen nothing yet.
     *
     * @param rangeTiles the distance in tiles beyond which the player is not looked for
     */
    public Lookout(double rangeTiles) {
        this.rangeTiles = rangeTiles;
    }

    /**
     * Advances the time of the lookout and, when the last look is as old as the interval, walks the line from the
     * creature to the player again.
     *
     * @param deltaTime seconds since the previous update
     * @param self      the creature that looks
     * @param context   what the creature can see of the world: the map and the player
     */
    public void look(double deltaTime, Creature self, CreatureContext context) {
        secondsUntilLook -= deltaTime;
        if (secondsUntilLook > 0) {
            return;
        }
        secondsUntilLook = LOOK_INTERVAL_SECONDS;
        final var player = context.player();
        final var withinRange = !player.isDead() && distanceTo(self, player.getCurrentTileX(),
                player.getCurrentTileY()) <= rangeTiles;
        clear = withinRange && LineOfSight.clear(context.map(), self.getCurrentTileX(), self.getCurrentTileY(),
                player.getCurrentTileX(), player.getCurrentTileY());
        if (withinRange) {
            looks++;
        }
    }

    /** @return true when the line to the player was clear the last time it was walked */
    public boolean seesPlayer() {
        return clear;
    }

    /** @return how many times the line has been walked, for the tests */
    int looks() {
        return looks;
    }

    /** Gives the distance in tiles from the tile a creature stands on to a tile. */
    private static double distanceTo(Creature self, int tileX, int tileY) {
        return Math.hypot((double) tileX - self.getCurrentTileX(), (double) tileY - self.getCurrentTileY());
    }
}
