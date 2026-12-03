package com.feuerschvenger.perlinsedge.domain.strategies;

import com.feuerschvenger.perlinsedge.config.AppConfig;
import com.feuerschvenger.perlinsedge.domain.entities.Entity;
import com.feuerschvenger.perlinsedge.domain.entities.creatures.Creature;
import com.feuerschvenger.perlinsedge.domain.entities.creatures.CreatureContext;

/**
 * Movement of a skeleton: it stands still until the player comes within the aggro range of
 * {@code AppConfig.enemies().skeleton()}, then walks the shortest path towards the player and stops on a tile next
 * to them, diagonals included. It gives up when the player passes the leash range or stays out of the aggro range
 * for the lose time, and then stands still again. See {@link WalkingChaser} for the walk.
 *
 * <p>A skeleton keeps its distance instead of walking into melee: while its {@link Lookout} sees the player within
 * {@link #HOLD_TILES}, it holds its ground, so the arrows of its attack have a clear line, and it chases again the
 * moment the line is blocked or the player moves away.</p>
 */
public class SkeletonMovementStrategy implements CreatureMovementStrategy {

    /** Distance in tiles within which a skeleton that sees the player stops walking and holds its ground. */
    public static final double HOLD_TILES = 6.0;

    private static final double MOVE_SPEED = 2.5; // Tiles per second

    private final WalkingChaser chaser;
    /** Whether the line to the player is clear, kept up to date by the attack of the same skeleton. */
    private final Lookout lookout;

    /**
     * Creates a skeleton movement that waits where it stands and chases the player once it is woken by the aggro
     * range or by a hit. It has a lookout that nobody advances, so it never holds its ground.
     *
     * @param seed seed of its waits for a tile another enemy holds, such as {@link SpawnSeed#of(int, int)}
     */
    public SkeletonMovementStrategy(long seed) {
        this(seed, new Lookout(HOLD_TILES));
    }

    /**
     * Creates a skeleton movement that holds its ground while a lookout sees the player.
     *
     * @param seed    seed of its waits for a tile another enemy holds, such as {@link SpawnSeed#of(int, int)}
     * @param lookout whether the line to the player is clear, which the attack of the same skeleton advances
     */
    public SkeletonMovementStrategy(long seed, Lookout lookout) {
        this.chaser = new WalkingChaser(MOVE_SPEED, AppConfig.getInstance().enemies().skeleton(), seed);
        this.lookout = lookout;
    }

    /**
     * Runs one update of the chase of the skeleton, or holds it where it stands while it sees the player close by.
     *
     * @param self      the skeleton
     * @param deltaTime time since last update in seconds
     * @param context   what the skeleton can see of the world: the map, the player and the occupancy
     */
    @Override
    public void updateMovement(Creature self, double deltaTime, CreatureContext context) {
        if (holdsGround(self, context)) {
            chaser.hold(self, deltaTime, context.map(), context.player(), context.occupancy());
        } else {
            chaser.update(self, deltaTime, context.map(), context.player(), context.occupancy());
        }
    }

    /** Tells whether the skeleton sees a living player within {@link #HOLD_TILES}, which makes it stand still. */
    private boolean holdsGround(Creature self, CreatureContext context) {
        final var player = context.player();
        if (player.isDead() || !lookout.seesPlayer()) {
            return false;
        }
        final double distance = Math.hypot((double) player.getCurrentTileX() - self.getCurrentTileX(),
                (double) player.getCurrentTileY() - self.getCurrentTileY());
        return distance <= HOLD_TILES;
    }

    /**
     * A hit makes the skeleton chase the attacker even from outside its aggro range.
     *
     * @param self   the skeleton that was hurt
     * @param source who dealt the damage, or null when the source is not known
     */
    @Override
    public void onHurt(Creature self, Entity source) {
        alert();
    }

    /** Starts a chase that holds for the lose time whatever the distance, for a skeleton hurt from beyond its range. */
    public void alert() {
        chaser.alert();
    }

    /** @return how many path searches the skeleton has run, for the tests */
    int pathSearchCount() {
        return chaser.searchCount();
    }

    /** @return true while the skeleton is chasing the player */
    public boolean isChasing() {
        return chaser.isChasing();
    }
}
