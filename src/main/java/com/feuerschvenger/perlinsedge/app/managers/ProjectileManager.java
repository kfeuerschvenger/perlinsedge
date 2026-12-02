package com.feuerschvenger.perlinsedge.app.managers;

import com.feuerschvenger.perlinsedge.domain.combat.Projectile;
import com.feuerschvenger.perlinsedge.domain.combat.ProjectileSink;
import com.feuerschvenger.perlinsedge.domain.combat.ShotImpacts;
import com.feuerschvenger.perlinsedge.domain.entities.Entity;
import com.feuerschvenger.perlinsedge.domain.entities.Player;
import com.feuerschvenger.perlinsedge.domain.entities.creatures.Creature;
import com.feuerschvenger.perlinsedge.domain.entities.creatures.CreatureContext;
import com.feuerschvenger.perlinsedge.domain.entities.items.DropMerger;
import com.feuerschvenger.perlinsedge.domain.entities.items.DroppedItem;
import com.feuerschvenger.perlinsedge.domain.entities.items.Item;
import com.feuerschvenger.perlinsedge.domain.entities.items.ItemType;
import com.feuerschvenger.perlinsedge.domain.utils.Hashes;
import com.feuerschvenger.perlinsedge.domain.world.model.TileMap;

/**
 * Keeps the shots that are in flight and brings each one to its end. It takes the shots that shooters fire, refuses
 * them once {@link #MAX_PROJECTILES} are in flight, flies them every update after the creatures have moved, and settles
 * a shot the moment it is done: a shot that hit something hurts it, and the ammunition of a shot gives back whatever
 * its policy says, as an item on the ground where the shot ended. Ammunition that would land on water is lost, since
 * there is no ground to pick it up from. A hit on a creature goes through {@link CombatManager#damage}, the same path
 * as a blow of the player, so death, loot and damage numbers have one home.
 *
 * <p>The chance that ammunition survives a hit is drawn from the seed of the world and the number of hits so far, so
 * the same world gives the same recoveries for the same sequence of hits. The shots themselves live in the game state,
 * where the renderer reads them, and the world clears them when it is replaced.</p>
 */
public final class ProjectileManager implements ProjectileSink {

    /** The most shots in flight at once, which keeps the per update cost bounded. */
    public static final int MAX_PROJECTILES = 64;

    /** Mixed into the seed of the world so the draws of recovered ammunition are unrelated to the loot draws. */
    private static final long RECOVERY_SALT = 0x5_DEEC_E66DL;
    /** How many low bits of a scrambled seed are dropped to leave the 53 bits that fit a double. */
    private static final int ROLL_SHIFT = 11;
    /** The size of one step of a double drawn from 53 bits, which keeps the roll below 1. */
    private static final double ROLL_UNIT = 0x1.0p-53;
    /** How many units of ammunition one shot leaves on the ground. */
    private static final int AMMO_PER_SHOT = 1;

    /** The state that holds the shots, the creatures, the player and the map. */
    private final GameStateManager gameState;
    /** The one path that hurts a creature. */
    private final CombatManager combat;
    /** What the world does when a shot lands on an entity. */
    private final ShotImpacts impacts = new Impacts();
    /** How many shots have hit something so far, which steps the seed of the recovery draws. */
    private long hits;
    /** What the shots see of the world, kept while the map, the player and the occupancy stay the same. */
    private CreatureContext world;

    /**
     * Creates the manager.
     *
     * @param gameState the state that holds the shots, the creatures, the player and the map
     * @param combat    the combat manager whose damage path hits creatures
     */
    public ProjectileManager(GameStateManager gameState, CombatManager combat) {
        this.gameState = gameState;
        this.combat = combat;
    }

    /**
     * Puts a shot into flight, unless {@link #MAX_PROJECTILES} are flying already.
     *
     * @param projectile the shot
     * @return true when the shot is in flight, false when it was refused
     */
    @Override
    public boolean launch(Projectile projectile) {
        final var shots = gameState.getProjectiles();
        if (shots.size() >= MAX_PROJECTILES) {
            return false;
        }
        shots.add(projectile);
        return true;
    }

    /**
     * Flies every shot for a stretch of time and settles the ones that are done. It does nothing while there is no map
     * or no player to fly over.
     *
     * @param deltaTime game time since the last update, in seconds
     */
    public void update(double deltaTime) {
        final var player = gameState.getPlayer();
        final var map = gameState.getCurrentMap();
        final var shots = gameState.getProjectiles();
        if (player == null || map == null || shots.isEmpty()) {
            return;
        }
        final var flightWorld = worldOf(map, player);
        for (var i = shots.size() - 1; i >= 0; i--) {
            final var shot = shots.get(i);
            shot.fly(deltaTime, flightWorld);
            if (shot.isDone()) {
                shots.remove(i);
                settle(shot);
            }
        }
    }

    /** Forgets every shot in flight and the count of hits, as when the world they flew in is gone. */
    public void clear() {
        gameState.getProjectiles().clear();
        hits = 0;
        world = null;
    }

    /** Gives what the shots see of the world, building it again only when the map or the player has changed. */
    private CreatureContext worldOf(TileMap map, Player player) {
        final var occupancy = gameState.getCreatureOccupancy();
        if (world == null || world.map() != map || world.player() != player || world.occupancy() != occupancy) {
            world = new CreatureContext(map, player, occupancy);
        }
        return world;
    }

    /** Brings a finished shot to its end: a hit lands on its target, any other end drops the ammunition. */
    private void settle(Projectile shot) {
        switch (shot.outcome()) {
            case HIT -> shot.target().ifPresent(target -> target.receive(shot, impacts));
            case BLOCKED, EXPIRED -> shot.recovery().onMiss(type -> dropAt(shot.tileX(), shot.tileY(), type));
            case FLYING -> {
                // A shot that is still flying is not settled
            }
        }
    }

    /** Leaves one unit of ammunition on a tile, joining a pile of the kind that lies close by, unless it is water. */
    private void dropAt(int tileX, int tileY, ItemType type) {
        final var tile = gameState.getCurrentMap().getTile(tileX, tileY);
        if (tile == null || !tile.isWalkable()) {
            return;
        }
        final var drops = gameState.getDroppedItems();
        final var now = gameState.getGameTime();
        final var unplaced = DropMerger.mergeInto(drops, DroppedItem.DropSource.OTHER, type, AMMO_PER_SHOT, tileX,
                tileY, now);
        if (unplaced > 0) {
            drops.add(new DroppedItem(tileX, tileY, new Item(type, unplaced), now, DroppedItem.DropSource.OTHER));
        }
    }

    /** What the world does when a shot lands: it hurts the target and leaves what the ammunition gives back. */
    private final class Impacts implements ShotImpacts {

        /** {@inheritDoc} */
        @Override
        public void onCreatureHit(Creature creature, Projectile shot) {
            combat.damage(creature, shot.damage(), shot.shooter());
            recoverAfterHit(shot, creature);
        }

        /** {@inheritDoc} */
        @Override
        public void onPlayerHit(Player player, Projectile shot) {
            player.takeDamage(shot.damage());
            recoverAfterHit(shot, player);
        }

        /** Draws the number from 0 up to but excluding 1 that decides whether ammunition survives a hit. */
        private double nextRoll() {
            hits++;
            final var bits = Hashes.scramble((gameState.getWorldSeed() ^ RECOVERY_SALT) + Hashes.GOLDEN_GAMMA * hits);
            return (bits >>> ROLL_SHIFT) * ROLL_UNIT;
        }

        /** Gives back what a shot that hit an entity leaves, on the tile of that entity. */
        private void recoverAfterHit(Projectile shot, Entity target) {
            shot.recovery().onHit(nextRoll(),
                    type -> dropAt(target.getCurrentTileX(), target.getCurrentTileY(), type));
        }
    }
}
