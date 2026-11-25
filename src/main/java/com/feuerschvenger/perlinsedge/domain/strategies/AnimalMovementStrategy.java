package com.feuerschvenger.perlinsedge.domain.strategies;

import com.feuerschvenger.perlinsedge.domain.entities.Entity;
import com.feuerschvenger.perlinsedge.domain.entities.Player;
import com.feuerschvenger.perlinsedge.domain.entities.creatures.Creature;
import com.feuerschvenger.perlinsedge.domain.entities.creatures.CreatureContext;
import com.feuerschvenger.perlinsedge.domain.entities.creatures.Habitat;
import com.feuerschvenger.perlinsedge.domain.entities.creatures.Species;
import com.feuerschvenger.perlinsedge.domain.entities.creatures.Speeds;

import java.util.Random;

/**
 * Movement shared by every animal: it rests, wanders around its home tile and runs from the player. The species gives
 * the numbers and the mask, so one class serves rabbit, boar, duck and frog.
 *
 * <p>An animal is in one of three states. Idle, it waits a random time. Wandering, it walks one step to a random
 * neighbour tile, and then rests again. Fleeing, it walks tile after tile, each time to the neighbour that is farthest
 * from the player, until the player has stayed beyond the calm radius for the calm time. A passive animal starts to
 * flee when the player comes within the flee radius of its species or when it is hurt; a species with no flee radius
 * never flees.</p>
 *
 * <p>Every step is local: the animal looks at its eight neighbours and never searches a path, so an update costs a
 * handful of tile reads and allocates nothing. A step goes only to a tile of the habitat of the species that no other
 * creature holds and that is not the player's, and a diagonal step cuts no corner, as in the pathfinder: both tiles
 * it passes between belong to the habitat too. A wander step also keeps the animal near home: it goes to a tile within
 * {@link #HOME_RADIUS_TILES} of the home tile, or to one closer to home than the tile it leaves. A fleeing animal that
 * has no neighbour farther from the player than its own tile is cornered and stays where it is.</p>
 */
public class AnimalMovementStrategy implements CreatureMovementStrategy {
    /** The player must stay beyond this distance, in tiles, for the calm time before a fleeing animal calms down. */
    static final double CALM_RADIUS_TILES = 9.0;
    /** How long the player must stay beyond the calm radius, in seconds. */
    static final double CALM_SECONDS = 3.0;
    /** How far a wander step may take an animal from its home tile, in tiles. */
    static final int HOME_RADIUS_TILES = 6;
    private static final double IDLE_MIN_SECONDS = 1.5;
    private static final double IDLE_MAX_SECONDS = 4.0;
    private static final int NO_DIRECTION = -1;
    /** The eight neighbours, the four straight ones first. */
    private static final int[] DX = {0, 1, 0, -1, 1, -1, 1, -1};
    private static final int[] DY = {1, 0, -1, 0, 1, 1, -1, -1};

    /** What an animal is doing. */
    private enum State { IDLE, WANDER, FLEE }

    private final Habitat habitat;
    private final Speeds speeds;
    private final double fleeRadiusTiles;
    private final int homeX;
    private final int homeY;
    private final Random random;
    private State state = State.IDLE;
    private double idleSeconds;
    private double calmSeconds;
    /** The direction of the last step, which a flight keeps when two neighbours are equally far from the player. */
    private int lastDirection = NO_DIRECTION;

    /**
     * Creates the movement of an animal that rests at its home tile.
     *
     * @param species the species, which gives the habitat, the paces and the flee radius
     * @param homeX   tile column the animal keeps near, normally the one it spawned on
     * @param homeY   tile row the animal keeps near
     * @param seed    seed of every random choice of the animal, such as {@link SpawnSeed#of(int, int)}, so the same
     *                seed always gives the same walk
     */
    public AnimalMovementStrategy(Species species, int homeX, int homeY, long seed) {
        this.habitat = species.habitat();
        this.speeds = species.speeds();
        this.fleeRadiusTiles = species.fleeRadiusTiles();
        this.homeX = homeX;
        this.homeY = homeY;
        this.random = new Random(seed);
        resetIdle();
    }

    /**
     * Runs one update of the animal: it takes a snapshot for the interpolation and advances.
     *
     * @param self      the animal
     * @param deltaTime time since last update in seconds
     * @param context   what the animal can see of the world: the map, the player and the occupancy
     */
    @Override
    public void updateMovement(Creature self, double deltaTime, CreatureContext context) {
        self.snapshot();
        advance(self, deltaTime, context);
    }

    /**
     * Runs one update of the animal without the snapshot, for a movement that wraps this one and takes the snapshot
     * itself. The animal walks the distance its pace allows in the time, going on to the next step at a tile centre.
     *
     * @param self      the animal
     * @param deltaTime time since last update in seconds
     * @param context   what the animal can see of the world: the map, the player and the occupancy
     */
    void advance(Creature self, double deltaTime, CreatureContext context) {
        updateMood(self, deltaTime, context.player());
        idleSeconds = Math.max(0, idleSeconds - deltaTime);
        double remaining = pace() * deltaTime;
        while (remaining > 0) {
            if (self.reachedPathTarget() && !startNextStep(self, context)) {
                return;
            }
            remaining = walk(self, remaining);
        }
    }

    /**
     * A hurt animal that can flee runs from whoever hurt it, whatever the distance.
     *
     * @param self   the animal that was hurt
     * @param source who dealt the damage, or null when the source is not known
     */
    @Override
    public void onHurt(Creature self, Entity source) {
        if (fleeRadiusTiles > 0) {
            startFleeing();
        }
    }

    /** @return true while the animal runs from the player */
    public boolean isFleeing() {
        return state == State.FLEE;
    }

    /** @return the pace of the animal in its current state, in tiles per second */
    private double pace() {
        return state == State.FLEE ? speeds.run() : speeds.wander();
    }

    /** Starts a flight, or calms the animal down once the player has stayed far away for the calm time. */
    private void updateMood(Creature self, double deltaTime, Player player) {
        final double distance = Math.hypot((double) player.getCurrentTileX() - self.getCurrentTileX(),
                (double) player.getCurrentTileY() - self.getCurrentTileY());
        if (state != State.FLEE) {
            if (fleeRadiusTiles > 0 && !player.isDead() && distance <= fleeRadiusTiles) {
                startFleeing();
            }
            return;
        }
        if (player.isDead() || distance > CALM_RADIUS_TILES) {
            calmSeconds += deltaTime;
        } else {
            calmSeconds = 0;
        }
        if (calmSeconds >= CALM_SECONDS) {
            becomeIdle();
        }
    }

    /** Starts a flight, which lasts until the player has stayed far away for the calm time. */
    private void startFleeing() {
        state = State.FLEE;
        calmSeconds = 0;
    }

    /** Rests, and schedules the next wander step. */
    private void becomeIdle() {
        state = State.IDLE;
        resetIdle();
    }

    /** Schedules the next wander step a random time ahead. */
    private void resetIdle() {
        idleSeconds = IDLE_MIN_SECONDS + (IDLE_MAX_SECONDS - IDLE_MIN_SECONDS) * random.nextDouble();
    }

    /**
     * Decides what an animal standing on a tile centre does next.
     *
     * @return true when a step was started
     */
    private boolean startNextStep(Creature self, CreatureContext context) {
        return switch (state) {
            case FLEE -> startFleeStep(self, context);
            case WANDER -> {
                becomeIdle();
                yield false;
            }
            case IDLE -> idleSeconds <= 0 && startWanderStep(self, context);
        };
    }

    /**
     * Starts a step to the neighbour farthest from the player, when one is farther than the tile the animal is on.
     *
     * @return false when the animal is cornered and stays put
     */
    private boolean startFleeStep(Creature self, CreatureContext context) {
        final Player player = context.player();
        final int fromX = self.getCurrentTileX();
        final int fromY = self.getCurrentTileY();
        int bestDirection = NO_DIRECTION;
        long bestScore = squaredDistance(fromX, fromY, player.getCurrentTileX(), player.getCurrentTileY());
        for (int direction = 0; direction < DX.length; direction++) {
            if (!canStep(self, context, fromX, fromY, direction)) {
                continue;
            }
            final long score = squaredDistance(fromX + DX[direction], fromY + DY[direction],
                    player.getCurrentTileX(), player.getCurrentTileY());
            final boolean keepsDirectionOnATie = score == bestScore && direction == lastDirection
                    && bestDirection != NO_DIRECTION;
            if (score > bestScore || keepsDirectionOnATie) {
                bestScore = score;
                bestDirection = direction;
            }
        }
        return bestDirection != NO_DIRECTION && reserveStep(self, context, bestDirection);
    }

    /**
     * Starts a step to a random neighbour that keeps the animal near home, and schedules the next wander when there is
     * none.
     *
     * @return true when a step was started
     */
    private boolean startWanderStep(Creature self, CreatureContext context) {
        final int fromX = self.getCurrentTileX();
        final int fromY = self.getCurrentTileY();
        int chosen = NO_DIRECTION;
        int candidates = 0;
        for (int direction = 0; direction < DX.length; direction++) {
            if (canStep(self, context, fromX, fromY, direction) && staysNearHome(fromX, fromY, direction)) {
                candidates++;
                if (random.nextInt(candidates) == 0) {
                    chosen = direction;
                }
            }
        }
        if (chosen != NO_DIRECTION && reserveStep(self, context, chosen)) {
            state = State.WANDER;
            return true;
        }
        resetIdle();
        return false;
    }

    /** Reserves the tile of a step and aims the animal at it. */
    private boolean reserveStep(Creature self, CreatureContext context, int direction) {
        final int toX = self.getCurrentTileX() + DX[direction];
        final int toY = self.getCurrentTileY() + DY[direction];
        if (!context.occupancy().tryReserve(self, toX, toY)) {
            return false;
        }
        self.setTargetTileX(toX);
        self.setTargetTileY(toY);
        lastDirection = direction;
        return true;
    }

    /**
     * Tells whether a step to a neighbour is open: the tile belongs to the habitat, is held by no other creature and
     * is not the player's, and a diagonal step cuts no corner.
     */
    private boolean canStep(Creature self, CreatureContext context, int fromX, int fromY, int direction) {
        final int toX = fromX + DX[direction];
        final int toY = fromY + DY[direction];
        final var map = context.map();
        if (!habitat.accepts(map, toX, toY) || !context.occupancy().isFreeFor(self, toX, toY)
                || isPlayerTile(context.player(), toX, toY)) {
            return false;
        }
        final boolean diagonal = DX[direction] != 0 && DY[direction] != 0;
        return !diagonal || (habitat.accepts(map, toX, fromY) && habitat.accepts(map, fromX, toY));
    }

    /** True when a step ends within the home radius, or closer to home than the tile it starts from. */
    private boolean staysNearHome(int fromX, int fromY, int direction) {
        final long after = squaredDistance(fromX + DX[direction], fromY + DY[direction], homeX, homeY);
        return after <= (long) HOME_RADIUS_TILES * HOME_RADIUS_TILES
                || after < squaredDistance(fromX, fromY, homeX, homeY);
    }

    /**
     * Walks towards the target tile as far as the distance allows, landing exactly on the tile when it is reached.
     *
     * @return the distance still left to walk after this step
     */
    private static double walk(Creature self, double remaining) {
        final double dx = self.getTargetTileX() - self.getPosX();
        final double dy = self.getTargetTileY() - self.getPosY();
        final double distance = Math.hypot(dx, dy);
        if (distance <= remaining) {
            self.setPosX(self.getTargetTileX());
            self.setPosY(self.getTargetTileY());
            self.setCurrentTileX(self.getTargetTileX());
            self.setCurrentTileY(self.getTargetTileY());
            return remaining - distance;
        }
        self.setPosX(self.getPosX() + dx / distance * remaining);
        self.setPosY(self.getPosY() + dy / distance * remaining);
        return 0;
    }

    /** True for the tile the player stands on and the tile the player is stepping to. */
    private static boolean isPlayerTile(Player player, int x, int y) {
        return (x == player.getCurrentTileX() && y == player.getCurrentTileY())
                || (x == player.getTargetTileX() && y == player.getTargetTileY());
    }

    /** @return the squared distance between two tiles, which orders distances without a square root */
    private static long squaredDistance(int x0, int y0, int x1, int y1) {
        final long dx = (long) x1 - x0;
        final long dy = (long) y1 - y0;
        return dx * dx + dy * dy;
    }
}
