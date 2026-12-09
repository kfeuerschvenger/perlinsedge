package com.feuerschvenger.perlinsedge.domain.strategies;

import com.feuerschvenger.perlinsedge.domain.entities.Entity;
import com.feuerschvenger.perlinsedge.domain.entities.Player;
import com.feuerschvenger.perlinsedge.domain.entities.creatures.Creature;
import com.feuerschvenger.perlinsedge.domain.entities.creatures.CreatureContext;
import com.feuerschvenger.perlinsedge.domain.entities.creatures.Habitat;
import com.feuerschvenger.perlinsedge.domain.entities.creatures.Species;
import com.feuerschvenger.perlinsedge.domain.entities.creatures.Speeds;
import com.feuerschvenger.perlinsedge.domain.world.model.TileMap;

import java.util.Random;

/**
 * Movement shared by every animal: it rests, wanders around its home tile and runs from the player. The species gives
 * the numbers and the mask, so one class serves rabbit, boar, duck and frog.
 *
 * <p>An animal is in one of three states. Idle, it waits a random time. Wandering, it walks one step to a random
 * neighbour tile, and then rests again. Fleeing, it walks tile after tile, each time to the neighbour it wants most,
 * which is the farthest from the player unless its habitat prefers another, until the player has stayed beyond the
 * calm radius for the calm time. An animal whose temperament flees starts to flee when the player comes within the
 * flee radius of its species or when it is hurt; any other animal never flees.</p>
 *
 * <p>Every step is local: the animal looks at its eight neighbours and never searches a path, so an update costs a
 * handful of tile reads and allocates nothing. A step goes only to a tile of the habitat of the species that no other
 * creature holds and that is not the player's, and a diagonal step cuts no corner, as in the pathfinder: both tiles
 * it passes between belong to the habitat too. A wander step also keeps the animal near home: it goes to a tile within
 * the home radius of the home tile, or to one closer to home than the tile it leaves. A fleeing animal takes
 * the tile its habitat prefers for a flight, such as water for a duck, and otherwise the farthest one; one that has no
 * neighbour farther from the player than its own tile is cornered and stays where it is.</p>
 *
 * <p>An animal that stands outside its habitat, such as a boar that ended a chase on sand or a duck on a bridge, may
 * step on any tile of its habitat and on any other tile it can walk on, a bridge or another floor included, but never
 * on a resource or a solid building: it wanders back into the habitat or closer to home, and flees over open ground
 * until it is back.</p>
 */
public class AnimalMovementStrategy implements CreatureMovementStrategy {
    /** The player must stay beyond this distance, in tiles, for the calm time before a fleeing animal calms down. */
    private static final double CALM_RADIUS_TILES = 9.0;
    /** How long the player must stay beyond the calm radius, in seconds. */
    private static final double CALM_SECONDS = 3.0;
    /** How far a wander step may take an animal from its home tile, in tiles. */
    private static final int HOME_RADIUS_TILES = 6;
    private static final double IDLE_MIN_SECONDS = 1.5;
    private static final double IDLE_MAX_SECONDS = 4.0;
    private static final int NO_DIRECTION = -1;
    /** How long a cornered animal waits before it looks for a flight step again, in seconds. */
    private static final double CORNERED_RETRY_SECONDS = 0.25;
    /** The eight neighbours, the four straight ones first. */
    private static final int[] DX = {0, 1, 0, -1, 1, -1, 1, -1};
    private static final int[] DY = {1, 0, -1, 0, 1, 1, -1, -1};

    /** What an animal is doing. */
    private enum State { IDLE, WANDER, FLEE }

    private final Habitat habitat;
    private final Speeds speeds;
    private final boolean fleesFromPlayer;
    private final double fleeRadiusTiles;
    private final int homeX;
    private final int homeY;
    private final Random random;
    private State state = State.IDLE;
    private double idleSeconds;
    private double calmSeconds;
    /** Time left before a cornered animal looks for a flight step again. */
    private double corneredSeconds;
    /** The direction of the last step, which a flight keeps when two neighbours are equally far from the player. */
    private int lastDirection = NO_DIRECTION;

    /**
     * Creates the movement of an animal that rests at its home tile.
     *
     * @param species the species, which gives the temperament, the habitat, the paces and the flee radius
     * @param homeX   tile column the animal keeps near, normally the one it spawned on
     * @param homeY   tile row the animal keeps near
     * @param seed    seed of every random choice of the animal, such as
     *                {@link SpawnSeed#of(int, int, int, SpawnSeed.Purpose)}, so the same seed always gives
     *                the same walk
     */
    public AnimalMovementStrategy(Species species, int homeX, int homeY, long seed) {
        this.habitat = species.habitat();
        this.speeds = species.speeds();
        this.fleesFromPlayer = species.temperament().fleesFromPlayer();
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
        corneredSeconds = Math.max(0, corneredSeconds - deltaTime);
        var remaining = pace() * deltaTime;
        while (remaining > 0) {
            if (self.reachedPathTarget() && !startNextStep(self, context)) {
                return;
            }
            remaining = walk(self, remaining);
        }
    }

    /**
     * A hurt animal that can flee runs from the player, whatever the distance. The source is not read: the flight
     * always runs from the player, as the only thing that damages an animal today is the player's blow. A
     * source that is not the player would need a flight from its own position.
     *
     * @param self   the animal that was hurt
     * @param source who dealt the damage, or null when the source is not known
     */
    @Override
    public void onHurt(Creature self, Entity source) {
        if (fleesFromPlayer) {
            startFleeing();
        }
    }

    /** @return true while the animal runs from the player */
    public boolean isFleeing() {
        return state == State.FLEE;
    }

    /** An animal hurries while it flees. */
    @Override
    public boolean isRushing() {
        return isFleeing();
    }

    /** @return the pace of the animal in its current state, in tiles per second */
    private double pace() {
        return state == State.FLEE ? speeds.run() : speeds.wander();
    }

    /** Starts a flight, or calms the animal down once the player has stayed far away for the calm time. */
    private void updateMood(Creature self, double deltaTime, Player player) {
        final var distance = Math.hypot((double) player.getCurrentTileX() - self.getCurrentTileX(),
                (double) player.getCurrentTileY() - self.getCurrentTileY());
        if (state != State.FLEE) {
            if (fleesFromPlayer && !player.isDead() && distance <= fleeRadiusTiles) {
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
     * Starts a step to the neighbour the animal wants most, among those farther from the player than its own tile. A
     * tile its habitat prefers for a flight comes first, then the farthest one. The neighbour was found free, so the
     * reservation of its tile cannot fail. A cornered animal waits {@link #CORNERED_RETRY_SECONDS} before it looks
     * again, so it does not search its neighbours on every update.
     *
     * @return false when the animal is cornered and stays put
     */
    private boolean startFleeStep(Creature self, CreatureContext context) {
        if (corneredSeconds > 0) {
            return false;
        }
        final var direction = bestFleeDirection(self, context);
        if (direction == NO_DIRECTION) {
            corneredSeconds = CORNERED_RETRY_SECONDS;
            return false;
        }
        return reserveStep(self, context, direction);
    }

    /**
     * Picks the direction of a flight step: among the open neighbours farther from the player than the animal's own
     * tile, the one of the highest habitat preference and then the farthest, keeping the last direction on a tie.
     *
     * @return the direction, or {@link #NO_DIRECTION} when there is none
     */
    private int bestFleeDirection(Creature self, CreatureContext context) {
        final var player = context.player();
        final var map = context.map();
        final var fromX = self.getCurrentTileX();
        final var fromY = self.getCurrentTileY();
        final var stranded = !habitat.accepts(map, fromX, fromY);
        final var ownScore = squaredDistance(fromX, fromY, player.getCurrentTileX(), player.getCurrentTileY());
        var bestDirection = NO_DIRECTION;
        var bestPreference = Integer.MIN_VALUE;
        var bestScore = ownScore;
        for (var direction = 0; direction < DX.length; direction++) {
            if (!canStep(self, context, stranded, fromX, fromY, direction)) {
                continue;
            }
            final var toX = fromX + DX[direction];
            final var toY = fromY + DY[direction];
            final var score = squaredDistance(toX, toY, player.getCurrentTileX(), player.getCurrentTileY());
            final var preference = habitat.fleePreference(map, toX, toY);
            if (score > ownScore && isBetterFlight(preference, score, direction, bestPreference, bestScore)) {
                bestDirection = direction;
                bestPreference = preference;
                bestScore = score;
            }
        }
        return bestDirection;
    }

    /** True when a flight step beats the best one so far: a higher preference, or the same one and farther. */
    private boolean isBetterFlight(int preference, long score, int direction, int bestPreference, long bestScore) {
        if (preference != bestPreference) {
            return preference > bestPreference;
        }
        return score > bestScore || (score == bestScore && direction == lastDirection);
    }

    /**
     * Starts a step to a random neighbour that keeps the animal near home, and schedules the next wander when there is
     * none. An animal that stands outside its habitat also takes any open step that goes into the habitat, so it
     * walks back.
     *
     * @return true when a step was started
     */
    private boolean startWanderStep(Creature self, CreatureContext context) {
        final var map = context.map();
        final var fromX = self.getCurrentTileX();
        final var fromY = self.getCurrentTileY();
        final var stranded = !habitat.accepts(map, fromX, fromY);
        var chosen = NO_DIRECTION;
        var candidates = 0;
        for (var direction = 0; direction < DX.length; direction++) {
            if (canStep(self, context, stranded, fromX, fromY, direction)
                    && isWantedWanderStep(map, stranded, fromX, fromY, direction)) {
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

    /**
     * Tells whether a wander step is wanted: it keeps the animal near home, or, for a stranded animal that stands
     * outside its habitat, it goes into the habitat.
     */
    private boolean isWantedWanderStep(TileMap map, boolean stranded, int fromX, int fromY, int direction) {
        final var toX = fromX + DX[direction];
        final var toY = fromY + DY[direction];
        return staysNearHome(fromX, fromY, toX, toY) || (stranded && habitat.accepts(map, toX, toY));
    }

    /**
     * Tells whether a step may end on a tile: the tile belongs to the habitat, or, for an animal that stands outside
     * its habitat, it is any tile the animal can walk on, a bridge included.
     */
    private boolean acceptsStep(TileMap map, boolean stranded, int x, int y) {
        return stranded ? habitat.acceptsWhenStranded(map, x, y) : habitat.accepts(map, x, y);
    }

    /** Reserves the tile of a step and aims the animal at it. */
    private boolean reserveStep(Creature self, CreatureContext context, int direction) {
        final var toX = self.getCurrentTileX() + DX[direction];
        final var toY = self.getCurrentTileY() + DY[direction];
        if (!context.occupancy().tryReserve(self, toX, toY)) {
            return false;
        }
        self.setTargetTileX(toX);
        self.setTargetTileY(toY);
        lastDirection = direction;
        return true;
    }

    /**
     * Tells whether a step to a neighbour is open: the tile is one the animal may step on, see
     * {@link #acceptsStep(TileMap, boolean, int, int)}, is held by no other creature and is not the player's, and a
     * diagonal step cuts no corner.
     */
    private boolean canStep(Creature self, CreatureContext context, boolean stranded, int fromX, int fromY,
                            int direction) {
        final var toX = fromX + DX[direction];
        final var toY = fromY + DY[direction];
        final var map = context.map();
        if (!acceptsStep(map, stranded, toX, toY) || !context.occupancy().isFreeFor(self, toX, toY)
                || isPlayerTile(context.player(), toX, toY)) {
            return false;
        }
        final var diagonal = DX[direction] != 0 && DY[direction] != 0;
        return !diagonal || (acceptsStep(map, stranded, toX, fromY) && acceptsStep(map, stranded, fromX, toY));
    }

    /** True when a step ends within the home radius, or closer to home than the tile it starts from. */
    private boolean staysNearHome(int fromX, int fromY, int toX, int toY) {
        final var after = squaredDistance(toX, toY, homeX, homeY);
        return after <= (long) HOME_RADIUS_TILES * HOME_RADIUS_TILES || isCloserToHome(fromX, fromY, toX, toY);
    }

    /** True when a step ends closer to home than the tile it starts from. */
    private boolean isCloserToHome(int fromX, int fromY, int toX, int toY) {
        return squaredDistance(toX, toY, homeX, homeY) < squaredDistance(fromX, fromY, homeX, homeY);
    }

    /**
     * Walks towards the target tile as far as the distance allows, landing exactly on the tile when it is reached.
     *
     * @return the distance still left to walk after this step
     */
    private static double walk(Creature self, double remaining) {
        final var dx = self.getTargetTileX() - self.getPosX();
        final var dy = self.getTargetTileY() - self.getPosY();
        final var distance = Math.hypot(dx, dy);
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
        final var dx = (long) x1 - x0;
        final var dy = (long) y1 - y0;
        return dx * dx + dy * dy;
    }
}
