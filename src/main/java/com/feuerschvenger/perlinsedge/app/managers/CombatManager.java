package com.feuerschvenger.perlinsedge.app.managers;

import com.feuerschvenger.perlinsedge.config.LootManager;
import com.feuerschvenger.perlinsedge.domain.combat.LineOfSight;
import com.feuerschvenger.perlinsedge.domain.combat.Projectile;
import com.feuerschvenger.perlinsedge.domain.combat.ProjectileSink;
import com.feuerschvenger.perlinsedge.domain.entities.Entity;
import com.feuerschvenger.perlinsedge.domain.entities.creatures.Creature;
import com.feuerschvenger.perlinsedge.domain.entities.creatures.CreatureContext;
import com.feuerschvenger.perlinsedge.domain.entities.items.DroppedItem;
import com.feuerschvenger.perlinsedge.domain.entities.items.Item;
import com.feuerschvenger.perlinsedge.domain.entities.items.RangedWeapon;
import com.feuerschvenger.perlinsedge.domain.pathfinding.InteractionPlanner;
import com.feuerschvenger.perlinsedge.domain.pathfinding.PathNode;
import com.feuerschvenger.perlinsedge.domain.utils.DamageNumbers;
import com.feuerschvenger.perlinsedge.domain.utils.Hashes;
import com.feuerschvenger.perlinsedge.domain.world.model.TileMap;
import lombok.extern.slf4j.Slf4j;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;

/**
 * Manages combat interactions between the player and the creatures.
 * Handles attack direction calculation, the swings and the shots of the player, damage application, creature updates,
 * and death processing. Every blow on a creature, a swing and an arrow alike, ends in {@link #damage}. The manager is
 * also the {@link ProjectileSink} of the world: whatever fires a shot, the player or a creature, puts it into flight
 * through {@link #launch(Projectile)}.
 */
@Slf4j
public class CombatManager implements ProjectileSink {
    private static final double FULL_CIRCLE_RADIANS = 2 * Math.PI;
    private static final double DIRECTION_SECTOR_SIZE = Math.PI / 4; // 45-degree sectors
    private static final double HALF_SECTOR_ADJUSTMENT = DIRECTION_SECTOR_SIZE / 2;

    private final GameStateManager gameState;
    /** Flies the shots of the world and settles where they end, through the damage path of this manager. */
    private final ProjectileManager projectiles;
    /** How many creatures have died, which steps the seed of the loot draws. */
    private long deaths;

    /**
     * Creates the manager, together with the projectile manager whose hits go through {@link #damage}.
     *
     * @param gameState the state the combat reads and changes
     */
    public CombatManager(GameStateManager gameState) {
        this.gameState = gameState;
        this.projectiles = new ProjectileManager(gameState, this);
    }

    /**
     * Puts a shot into flight, unless the world holds as many shots as it allows.
     *
     * @param projectile the shot
     * @return true when the shot is in flight, false when it was refused
     */
    @Override
    public boolean launch(Projectile projectile) {
        return projectiles.launch(projectile);
    }

    /**
     * Flies every shot in the world for a stretch of time and settles the ones that are done.
     *
     * @param deltaTime Time since last update in seconds
     */
    public void updateProjectiles(double deltaTime) {
        projectiles.update(deltaTime);
    }

    /** Forgets every shot in flight, as when the world they flew in is gone. */
    public void clearProjectiles() {
        projectiles.clear();
    }

    /**
     * Updates all creatures in the game world. The attack of a creature belongs to its attack strategy, which runs
     * inside {@link Creature#update(double, CreatureContext)}, so nothing here strikes the player.
     *
     * @param deltaTime Time since last update in seconds
     */
    public void updateCreatures(double deltaTime) {
        var player = gameState.getPlayer();
        TileMap map = gameState.getCurrentMap();

        if (player == null || map == null) {
            return;
        }

        // Create a safe copy to avoid concurrent modification
        List<Creature> creatures = new ArrayList<>(gameState.getCreatures());
        final var occupancy = gameState.getCreatureOccupancy();
        final var context = new CreatureContext(map, player, occupancy, this);

        for (Creature creature : creatures) {
            // Skip dead creatures (should be removed but just in case), which hold no tile
            if (creature.isDead()) {
                occupancy.release(creature);
                continue;
            }

            creature.update(deltaTime, context);
        }
    }

    /** What came of an order to hit one creature, with a swing or with a shot. */
    public enum Strike {
        /** The swing landed on the creature, or the shot was loosed at it. */
        HIT,
        /** The player attacked too recently to attack again. */
        COOLDOWN,
        /** The attack cannot happen: no player, a dead player or creature, a paused game, or nothing in reach. */
        REFUSED
    }

    /**
     * Swings at one creature with the item in hand. The player turns toward the creature and the swing lands on that
     * creature alone, for the damage of the active item, so a click on a creature never depends on where the mouse
     * rests after the click. The player's own cooldown gates the swing.
     *
     * @param target the creature to hit
     * @return {@link Strike#HIT} when the swing landed, {@link Strike#COOLDOWN} when it must wait, and
     *         {@link Strike#REFUSED} when the creature is not within melee reach of the tile the player stands on
     */
    public Strike strikeCreature(Creature target) {
        if (!isValidAttackState() || target == null || target.isDead()) {
            return Strike.REFUSED;
        }

        final var player = gameState.getPlayer();
        if (!InteractionPlanner.inReach(player.getCurrentTileX(), player.getCurrentTileY(),
                target.getCurrentTileX(), target.getCurrentTileY())) {
            return Strike.REFUSED;
        }
        if (!player.startAttack(directionTo(player, target))) {
            return Strike.COOLDOWN;
        }

        damage(target, player.getAttackDamage(), player);
        return Strike.HIT;
    }

    /**
     * Looses an arrow at one creature with the weapon in hand. The player turns toward the creature, spends one unit
     * of ammunition and the arrow flies at the position the creature has now, with no lead, so a creature that moves
     * on can be missed. The draw time of the weapon gates the shot, and a shot that is refused spends nothing.
     *
     * @param target the creature to shoot at
     * @param weapon what the weapon shoots: the damage, the draw time, the range and the ammunition
     * @return {@link Strike#HIT} when the arrow was loosed, {@link Strike#COOLDOWN} when the weapon is not drawn yet,
     *         and {@link Strike#REFUSED} when there is no ammunition, the creature is out of range or out of sight,
     *         or the world holds too many shots
     */
    public Strike shootCreature(Creature target, RangedWeapon weapon) {
        if (!isValidAttackState() || target == null || target.isDead() || !canShootAt(target, weapon)) {
            return Strike.REFUSED;
        }
        final var player = gameState.getPlayer();
        if (!player.startAttack(directionTo(player, target), weapon.cooldownSeconds())) {
            return Strike.COOLDOWN;
        }
        final var arrow = Projectile.aimedAt(player, target.getPosX(), target.getPosY(), weapon.projectile());
        if (!launch(arrow)) {
            return Strike.REFUSED;
        }
        player.removeItem(weapon.ammoPerShot(), RangedWeapon.AMMO_PER_SHOT);
        return Strike.HIT;
    }

    /**
     * Tells whether the player could shoot at a creature now, apart from the draw time: it has ammunition, the creature
     * stands away from the player and within the range of the weapon, and no tile that stops shots lies between them.
     */
    private boolean canShootAt(Creature target, RangedWeapon weapon) {
        final var player = gameState.getPlayer();
        return player.getItemCount(weapon.ammoPerShot()) >= RangedWeapon.AMMO_PER_SHOT
                && canShootFrom(new PathNode(player.getCurrentTileX(), player.getCurrentTileY()), target, weapon);
    }

    /**
     * Tells whether a creature could be shot at from a tile: it is away from that tile and within the range of the
     * weapon, and no tile that stops shots lies between them. Ammunition and the draw time are not asked, so the
     * click that walks the player into position can use it for a tile the player is only heading to.
     *
     * @param from   the tile the shot would leave from
     * @param target the creature to shoot at
     * @param weapon what the weapon shoots
     * @return true when a shot from that tile would be in range and in sight
     */
    public boolean canShootFrom(PathNode from, Creature target, RangedWeapon weapon) {
        final var map = gameState.getCurrentMap();
        if (map == null) {
            return false;
        }
        final double distance = Math.hypot(target.getPosX() - from.x, target.getPosY() - from.y);
        return distance > 0 && distance <= weapon.rangeTiles()
                && LineOfSight.clear(map, from.x, from.y, target.getCurrentTileX(), target.getCurrentTileY());
    }

    /** Gives the attack direction from the tile the player stands on toward the tile of a creature. */
    private static int directionTo(Entity from, Entity to) {
        return calculateAttackDirection(to.getCurrentTileX() - from.getCurrentTileX(),
                to.getCurrentTileY() - from.getCurrentTileY());
    }

    /**
     * Calculates attack direction based on vector components.
     * Divides the circle into 8 directional sectors (45° each).
     * @return Direction index (0-7) corresponding to compass directions
     */
    private static int calculateAttackDirection(int dx, int dy) {
        double angle = Math.atan2(dy, dx);
        double normalizedAngle = (angle < 0) ? angle + FULL_CIRCLE_RADIANS : angle;
        double adjustedAngle = (normalizedAngle + HALF_SECTOR_ADJUSTMENT) % FULL_CIRCLE_RADIANS;

        return (int) (adjustedAngle / DIRECTION_SECTOR_SIZE);
    }

    /**
     * Hurts a creature, which every blow on a creature goes through, a swing of the player and an arrow alike: the
     * creature reacts to the source, takes the damage, the number that shows what the blow took off floats up, and a
     * creature that died drops its loot and lets go of its tile.
     *
     * @param creature the creature that is hit
     * @param amount   the damage of the blow
     * @param source   who dealt it, or null when unknown, which decides how the creature reacts; a creature that is
     *                 already dead is not hurt again
     */
    public void damage(Creature creature, double amount, Entity source) {
        if (creature.isDead()) {
            return;
        }
        // The number shows what the hit took off, so a blow that kills a creature shows only the health it had left
        final double healthBefore = creature.getHealth();
        creature.takeDamage(amount, source);
        gameState.getDamageNumbers().spawn(DamageNumbers.Kind.CREATURE, healthBefore - creature.getHealth(),
                creature.getPosX(), creature.getPosY(), gameState.getGameTime());
        if (creature.isDead()) {
            handleCreatureDeath(creature);
        }
    }

    /**
     * Handles creature death sequence:
     * 1. Generates loot drops
     * 2. Creates dropped items in world
     * 3. Removes creature from active list
     */
    private void handleCreatureDeath(Creature creature) {
        generateLootDrops(creature);
        gameState.getCreatures().remove(creature);
        gameState.getCreatureOccupancy().release(creature);
        log.debug("{} defeated", creature.getClass().getSimpleName());
    }

    /**
     * Generates and registers loot drops at the creature's position.
     */
    private void generateLootDrops(Creature creature) {
        List<Item> drops = LootManager.getInstance().generateLootForCreature(creature.species(),
                new Random(nextLootSeed()));

        for (Item item : drops) {
            gameState.getDroppedItems().add(
                    new DroppedItem(
                            creature.getCurrentTileX(),
                            creature.getCurrentTileY(),
                            item,
                            gameState.getGameTime(),
                            DroppedItem.DropSource.ENEMY
                    )
            );
        }
    }

    /**
     * Gives the seed of the next loot draw: the world seed stepped once per death and scrambled, so the drops of a
     * world follow from its seed and from the order of the kills, and two deaths draw unrelated quantities.
     *
     * @return the seed of the draw of the death that is being processed
     */
    long nextLootSeed() {
        deaths++;
        return Hashes.scramble(gameState.getWorldSeed() + Hashes.GOLDEN_GAMMA * deaths);
    }

    /**
     * Validates conditions for player attack.
     * @return true if attack should proceed, false otherwise
     */
    private boolean isValidAttackState() {
        var player = gameState.getPlayer();
        return player != null &&
                !player.isDead() &&
                !gameState.isGamePaused();
    }

}
