package com.feuerschvenger.perlinsedge.domain.strategies;

import com.feuerschvenger.perlinsedge.config.AppConfig.EnemyConfig.ChaseRange;
import com.feuerschvenger.perlinsedge.domain.entities.Player;
import com.feuerschvenger.perlinsedge.domain.entities.creatures.Creature;
import com.feuerschvenger.perlinsedge.domain.pathfinding.CreatureOccupancy;
import com.feuerschvenger.perlinsedge.domain.pathfinding.PathNode;
import com.feuerschvenger.perlinsedge.domain.world.model.TileMap;

import java.util.LinkedList;
import java.util.Random;

/**
 * The walking chase shared by the creatures that follow the player on foot, the monsters and the boar that fights
 * back: it walks the shortest path to the player
 * and stops on a tile next to them, diagonals included, and it gives up under the rules of {@link ChaseLeash}.
 * The enemy only ever walks tile centre to tile centre along a path that the pathfinder built from walkable tiles
 * without cutting a corner, so it never enters water, a resource or a building.
 * The path is searched again every {@link #REPATH_INTERVAL_SECONDS}, and sooner when the player has moved to another
 * tile, so the enemy follows a moving player. Between two tile centres the search starts from the tile the enemy is
 * walking to, which keeps the step in progress as the first step of the new path: starting from the tile it left
 * could send it back across the corner of a blocked tile.
 * The enemy never enters the tile of the player.
 */
final class WalkingChaser {

    private static final double REPATH_INTERVAL_SECONDS = 0.5;
    /**
     * Shortest time between two searches caused by the player changing tile, however often that happens. A player
     * running across the map would otherwise start a search per chaser every few frames.
     */
    private static final double MIN_REPATH_SPACING_SECONDS = 0.4;
    /** Wait before searching again after the next tile of the path turned out to be the player's. */
    private static final double PLAYER_BLOCK_WAIT_SECONDS = 0.15;
    private static final double AT_TILE_CENTRE_EPSILON = 1e-9;
    /** Extra cost of a tile another creature holds in a search: a detour up to this long is taken instead. */
    private static final double HELD_TILE_PENALTY = 6.0;
    /** Shortest and longest first wait for a next tile that another creature holds, so a crowd does not act in step. */
    private static final double HELD_WAIT_MIN_SECONDS = 0.15;
    private static final double HELD_WAIT_MAX_SECONDS = 0.45;

    private final double speedTilesPerSecond;
    private final ChaseLeash leash;
    private final LinkedList<PathNode> path = new LinkedList<>();
    private final PathPlanner pathPlanner = new PathPlanner();
    private double secondsUntilRepath;
    private double secondsOfPlayerBlockWait;
    /** The step of the path another creature holds and the wait the chaser last gave it. */
    private final HeldStepBackoff heldStep = new HeldStepBackoff();
    /** Time left of the wait for the held step. */
    private double secondsOfStepWait;
    private int plannedPlayerX = Integer.MIN_VALUE;
    private int plannedPlayerY = Integer.MIN_VALUE;
    private final Random random;
    /** Which creature holds which tile, set on every update. */
    private CreatureOccupancy occupancy;

    /**
     * Creates a chaser that is not chasing.
     *
     * @param speedTilesPerSecond walking speed
     * @param range               aggro, leash and lose distances
     * @param seed                seed of the first wait for a held tile, such as a hash of the tile the enemy spawned
     *                            on, so the same seed always gives the same waits
     */
    WalkingChaser(double speedTilesPerSecond, ChaseRange range, long seed) {
        this(speedTilesPerSecond, range, seed, ChaseTrigger.PROXIMITY);
    }

    /**
     * Creates a chaser that is not chasing.
     *
     * @param speedTilesPerSecond walking speed
     * @param range               aggro, leash and lose distances
     * @param seed                seed of the first wait for a held tile, as in the constructor without a trigger
     * @param trigger             what starts the chase: the player coming close, or only an alert
     */
    WalkingChaser(double speedTilesPerSecond, ChaseRange range, long seed, ChaseTrigger trigger) {
        this.speedTilesPerSecond = speedTilesPerSecond;
        this.random = new Random(seed);
        this.leash = new ChaseLeash(range, trigger);
    }

    /**
     * Runs one update of the chase and walks the enemy along its path.
     *
     * @param creature  the creature to move
     * @param deltaTime seconds since the previous update
     * @param map       the map to search and walk
     * @param player    the player being chased
     * @param occupancy which creature holds which tile: the enemy never steps onto a tile another creature holds
     */
    void update(Creature creature, double deltaTime, TileMap map, Player player, CreatureOccupancy occupancy) {
        this.occupancy = occupancy;
        pathPlanner.tick(deltaTime);
        secondsUntilRepath -= deltaTime;
        secondsOfPlayerBlockWait = Math.max(0, secondsOfPlayerBlockWait - deltaTime);
        secondsOfStepWait = Math.max(0, secondsOfStepWait - deltaTime);

        final boolean chasing = leash.update(distanceToPlayer(creature, player), player.isDead(), deltaTime);
        if (!chasing || isNextToPlayer(creature, player)) {
            finishCurrentStepOnly(creature);
        } else if (isWaitingOnHeldStep()) {
            // The path is kept and nothing is searched while the step waits to be let go, whatever the repath timer
            // says: only a player who changed tile, once the wait is over, makes the path worth searching again
            if (playerMovedSincePlan(player)) {
                replan(creature, map, player);
            }
        } else if ((path.isEmpty() && secondsOfPlayerBlockWait <= 0)
                || secondsUntilRepath <= 0 || playerMovedSincePlan(player)) {
            replan(creature, map, player);
        }
        follow(creature, deltaTime, map, player);
    }

    /**
     * Stands the enemy still for this update without ending the chase: it finishes the step it is on, drops the rest
     * of the path and walks no further, so it can walk again later by an ordinary update. Time stands still for the
     * chase too, so the lose time does not run while the enemy holds its ground.
     *
     * @param creature  the creature to hold
     * @param deltaTime seconds since the previous update
     * @param map       the map to walk
     * @param player    the player being chased
     * @param occupancy which creature holds which tile
     */
    void hold(Creature creature, double deltaTime, TileMap map, Player player, CreatureOccupancy occupancy) {
        this.occupancy = occupancy;
        finishCurrentStepOnly(creature);
        follow(creature, deltaTime, map, player);
    }

    /** Starts a chase that holds for the lose time whatever the distance, see {@link ChaseLeash#alert()}. */
    void alert() {
        leash.alert();
    }

    /** Ends the chase, the enemy finishes the step it is on. */
    void release() {
        leash.release();
    }

    /** @return how many path searches the chaser has run, for the tests */
    int searchCount() {
        return pathPlanner.searchCount();
    }

    /** @return true while the enemy is chasing the player */
    boolean isChasing() {
        return leash.isChasing();
    }

    /** @return true while the chaser has a step left to walk, even when the chase is over */
    boolean hasPath() {
        return !path.isEmpty();
    }

    /**
     * Tells whether the player changed tile since the last search and a new one is allowed: the spacing between two
     * searches has passed and, for an enemy that waits on a tile another creature holds, so has the wait.
     */
    private boolean playerMovedSincePlan(Player player) {
        return secondsOfStepWait <= 0
                && secondsUntilRepath <= REPATH_INTERVAL_SECONDS - MIN_REPATH_SPACING_SECONDS
                && (player.getCurrentTileX() != plannedPlayerX || player.getCurrentTileY() != plannedPlayerY);
    }

    /** @return true while the path is kept because its next step is held by another creature */
    private boolean isWaitingOnHeldStep() {
        return heldStep.isBlocked() && !path.isEmpty();
    }

    private void clearBlockedStep() {
        heldStep.clear();
        secondsOfStepWait = 0;
    }

    /**
     * Waits for a tile another creature holds. The first wait is random, so a crowd does not act in step, and it doubles,
     * up to {@link HeldStepBackoff#MAX_WAIT_SECONDS}, each time the same tile is still held when it is tried again.
     *
     * @return true when the tile was already held after an earlier wait, which means its holder is not passing through
     */
    private boolean waitForHeldStep(PathNode step) {
        final boolean repeated = heldStep.isBlockedAt(step);
        secondsOfStepWait = heldStep.waitFor(step, this::firstHeldWaitSeconds);
        return repeated;
    }

    /** @return a random first wait, so a crowd does not act in step */
    private double firstHeldWaitSeconds() {
        return HELD_WAIT_MIN_SECONDS + (HELD_WAIT_MAX_SECONDS - HELD_WAIT_MIN_SECONDS) * random.nextDouble();
    }

    private void replan(Creature creature, TileMap map, Player player) {
        secondsUntilRepath = REPATH_INTERVAL_SECONDS;
        plannedPlayerX = player.getCurrentTileX();
        plannedPlayerY = player.getCurrentTileY();
        final boolean midStep = isMidStep(creature);
        final int originX = midStep ? creature.getTargetTileX() : creature.getCurrentTileX();
        final int originY = midStep ? creature.getTargetTileY() : creature.getCurrentTileY();
        final var result = pathPlanner.findPath(map, originX, originY, plannedPlayerX,
                plannedPlayerY, occupancy.penaltyFor(creature, HELD_TILE_PENALTY));
        if (!result.reachable()) {
            // Nothing to wait for on a path that is not there
            clearBlockedStep();
            return;
        }
        final var found = result.nodes();
        path.clear();
        if (midStep) {
            // The search leaves its start out: the tile being walked to stays the first step
            path.add(new PathNode(originX, originY));
        }
        path.addAll(found);
        forgetBlockedStepOffThePath();
        stopOneTileShortOfThePlayer(player, midStep);
    }

    /** Forgets the step that was blocked when the new path no longer starts with it. */
    private void forgetBlockedStepOffThePath() {
        heldStep.keepOnlyIfFirstStepOf(path.peek());
        if (!heldStep.isBlocked()) {
            secondsOfStepWait = 0;
        }
    }

    /**
     * The path ends on the tile of the player, the enemy stops one tile short of it. A step in progress that happens
     * to be that tile stays, and follow() turns the enemy back.
     */
    private void stopOneTileShortOfThePlayer(Player player, boolean midStep) {
        if (path.size() > (midStep ? 1 : 0) && isPlayerTile(path.getLast(), player)) {
            path.removeLast();
        }
    }

    private void follow(Creature creature, double deltaTime, TileMap map, Player player) {
        creature.snapshot();
        double remaining = speedTilesPerSecond * deltaTime;
        while (remaining > 0 && !path.isEmpty()) {
            final PathNode next = path.peek();
            if (mustStopBeforeStep(creature, next, map, player)) {
                return;
            }
            remaining = advanceTowards(creature, next, remaining);
        }
    }

    /**
     * Checks the next step of the path before the enemy walks it, and reacts when it cannot be walked.
     *
     * @return true when the enemy must stop for this update, with the path already adjusted to the reason
     */
    private boolean mustStopBeforeStep(Creature creature, PathNode next, TileMap map, Player player) {
        if (isPlayerTile(next, player)) {
            // The player stands on or is stepping to the tile the enemy is walking to: go back to the tile it left
            // and wait, without a new search on every update meanwhile
            turnBackToTileCentre(creature);
            secondsOfPlayerBlockWait = PLAYER_BLOCK_WAIT_SECONDS;
            return true;
        }
        if (!isWalkable(map, next)) {
            // Something was built on the path after it was searched: go back to the tile centre the enemy left,
            // or stay on the one it stands on, and search again from there
            turnBackToTileCentre(creature);
            secondsUntilRepath = 0;
            return true;
        }
        return !isStepHeldBy(creature, next) && !claimStep(creature, next);
    }

    /**
     * Asks for a tile that is not held by this chaser yet.
     *
     * @return true when the tile was reserved and can be walked, false when the enemy has to stand still
     */
    private boolean claimStep(Creature creature, PathNode next) {
        if (secondsOfStepWait > 0) {
            // Another creature held this tile a moment ago: stand still until the wait is over
            return false;
        }
        if (occupancy.tryReserve(creature, next.x, next.y)) {
            clearBlockedStep();
            return true;
        }
        if (isMidStep(creature)) {
            // The tile being walked to was taken by another creature: go back to the tile centre instead of
            // standing between two tiles, and search from there
            turnBackToTileCentre(creature);
            return false;
        }
        // Another creature holds the tile: stand still with the path kept and try again after a wait that
        // grows while the tile stays held
        if (waitForHeldStep(next)) {
            // Still held after a wait: the holder stays, so the path is dropped and searched again once
            // the longer wait is over, priced to go around the held tiles when a detour is cheap
            path.clear();
            secondsOfPlayerBlockWait = secondsOfStepWait;
            secondsUntilRepath = Math.max(secondsUntilRepath, secondsOfStepWait);
        }
        return false;
    }

    /**
     * Moves the enemy towards the next tile of the path, as far as the distance left allows.
     *
     * @return the distance still left to walk after this step
     */
    private double advanceTowards(Creature creature, PathNode next, double remaining) {
        final double dx = next.x - creature.getPosX();
        final double dy = next.y - creature.getPosY();
        final double distance = Math.hypot(dx, dy);

        if (distance <= remaining) {
            creature.setPosX(next.x);
            creature.setPosY(next.y);
            creature.setCurrentTileX(next.x);
            creature.setCurrentTileY(next.y);
            creature.setTargetTileX(next.x);
            creature.setTargetTileY(next.y);
            path.poll();
            return remaining - distance;
        }
        creature.setPosX(creature.getPosX() + dx / distance * remaining);
        creature.setPosY(creature.getPosY() + dy / distance * remaining);
        creature.setTargetTileX(next.x);
        creature.setTargetTileY(next.y);
        return 0;
    }

    /** Drops the rest of the path but keeps the step in progress, so the enemy never stops between two tiles. */
    private void finishCurrentStepOnly(Creature creature) {
        clearBlockedStep();
        if (path.isEmpty()) {
            return;
        }
        if (isMidStep(creature)) {
            final PathNode inProgress = path.peek();
            path.clear();
            path.add(inProgress);
        } else {
            path.clear();
        }
    }

    private void turnBackToTileCentre(Creature creature) {
        path.clear();
        clearBlockedStep();
        creature.setTargetTileX(creature.getCurrentTileX());
        creature.setTargetTileY(creature.getCurrentTileY());
        if (isMidStep(creature)) {
            path.add(new PathNode(creature.getCurrentTileX(), creature.getCurrentTileY()));
        }
    }

    /**
     * True for the tile the enemy stands on or is already stepping to, when the occupancy really has it as the holder:
     * such a tile is walked without asking again. A tile the enemy only believes to hold is asked for like any other.
     */
    private boolean isStepHeldBy(Creature creature, PathNode node) {
        final boolean ownTile = (node.x == creature.getTargetTileX() && node.y == creature.getTargetTileY())
                || (node.x == creature.getCurrentTileX() && node.y == creature.getCurrentTileY());
        return ownTile && occupancy.ownerOf(node.x, node.y) == creature;
    }

    private static boolean isWalkable(TileMap map, PathNode node) {
        if (node.x < 0 || node.y < 0 || node.x >= map.getWidth() || node.y >= map.getHeight()) {
            return false;
        }
        final var tile = map.getTile(node.x, node.y);
        return tile != null && tile.isWalkable();
    }

    /** True for the tile the player stands on and the tile the player is stepping to. */
    private static boolean isPlayerTile(PathNode node, Player player) {
        return (node.x == player.getCurrentTileX() && node.y == player.getCurrentTileY())
                || (node.x == player.getTargetTileX() && node.y == player.getTargetTileY());
    }

    private static boolean isMidStep(Creature creature) {
        return Math.abs(creature.getPosX() - creature.getCurrentTileX()) > AT_TILE_CENTRE_EPSILON
                || Math.abs(creature.getPosY() - creature.getCurrentTileY()) > AT_TILE_CENTRE_EPSILON;
    }

    /** Chebyshev distance of one tile or less: the eight tiles around the player, and the player's own tile. */
    private static boolean isNextToPlayer(Creature creature, Player player) {
        return Math.max(Math.abs(player.getCurrentTileX() - creature.getCurrentTileX()),
                Math.abs(player.getCurrentTileY() - creature.getCurrentTileY())) <= 1;
    }

    private static double distanceToPlayer(Creature creature, Player player) {
        return Math.hypot((double) player.getCurrentTileX() - creature.getCurrentTileX(),
                (double) player.getCurrentTileY() - creature.getCurrentTileY());
    }
}
