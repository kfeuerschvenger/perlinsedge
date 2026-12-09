package com.feuerschvenger.perlinsedge.app.managers;

import com.feuerschvenger.perlinsedge.config.LootManager;
import com.feuerschvenger.perlinsedge.domain.entities.Player;
import com.feuerschvenger.perlinsedge.domain.entities.items.DroppedItem;
import com.feuerschvenger.perlinsedge.domain.entities.items.Item;
import com.feuerschvenger.perlinsedge.domain.entities.items.ItemType;
import com.feuerschvenger.perlinsedge.domain.entities.items.ToolStats;
import com.feuerschvenger.perlinsedge.domain.utils.DamageNumbers;
import com.feuerschvenger.perlinsedge.domain.world.model.Resource;
import com.feuerschvenger.perlinsedge.domain.world.model.Tile;
import com.feuerschvenger.perlinsedge.domain.world.model.TileMap;

import lombok.extern.slf4j.Slf4j;

import java.util.List;
import java.util.Locale;
import java.util.concurrent.ThreadLocalRandom;
import java.util.function.Consumer;
import java.util.function.Supplier;
import java.util.random.RandomGenerator;

/**
 * Manages resource interactions including harvesting, depletion, and loot generation.
 * Handles cooldowns between hits and player proximity checks.
 */
@Slf4j
public class ResourceManager {
    /** What a click on a resource did. */
    public enum HitResult {
        /** A hit landed. */
        HIT,
        /** The resource was hit too recently for another to land, so the click had no effect. */
        COOLDOWN,
        /** The click was not valid: no resource, out of reach or the tool is missing. */
        REFUSED
    }

    // Configuration constants
    private static final int MAX_INTERACTION_DISTANCE = 1; // Adjacent tiles only (8-direction)
    private static final double MILLIS_PER_SECOND = 1000.0;

    // Dependencies
    private final GameStateManager gameState;
    private final Consumer<String> hintSink;
    /** Gives the source of the quantities of a drop, asked for at every drop so a per-thread source stays valid. */
    private final Supplier<RandomGenerator> lootRandom;

    /**
     * Creates a manager that shows no hints to the player.
     *
     * @param gameState shared game state
     */
    public ResourceManager(GameStateManager gameState) {
        this(gameState, (String _) -> { });
    }

    /**
     * Creates a manager that reports why a harvest did nothing.
     *
     * @param gameState shared game state
     * @param hintSink  receives the short message to show the player
     */
    public ResourceManager(GameStateManager gameState, Consumer<String> hintSink) {
        this(gameState, hintSink, ThreadLocalRandom::current);
    }

    /**
     * Creates a manager that reports why a harvest did nothing and draws the quantities of a drop from a source of the
     * caller, so a seeded source gives the same drops every time.
     *
     * @param gameState  shared game state
     * @param hintSink   receives the short message to show the player
     * @param lootRandom gives the source of the quantities of a drop
     */
    public ResourceManager(GameStateManager gameState, Consumer<String> hintSink,
                           Supplier<RandomGenerator> lootRandom) {
        this.gameState = gameState;
        this.hintSink = hintSink;
        this.lootRandom = lootRandom;
    }

    /**
     * Handles player interaction with a tile containing a resource.
     * Validates proximity before processing resource hit.
     *
     * @param player Player attempting interaction
     * @param tile Target tile containing resource
     * @return {@link HitResult#HIT} when a hit landed, {@link HitResult#COOLDOWN} when the resource was hit too
     *         recently for another to land, {@link HitResult#REFUSED} when the tile has no resource, the player is out
     *         of reach or lacks the tool
     */
    public HitResult handleTileInteraction(Player player, Tile tile) {
        if (!isValidInteraction(player, tile)) {
            return HitResult.REFUSED;
        }
        if (!hasToolFor(player, tile)) {
            hintMissingTool(player, tile);
            return HitResult.REFUSED;
        }
        return handleResourceHit(player.getActiveItemType(), tile.getWorldResource(), tile.getX(), tile.getY())
                ? HitResult.HIT : HitResult.COOLDOWN;
    }

    /**
     * Checks that the player holds in hand the tool the resource on a tile needs. It only answers: the caller decides
     * whether to tell the player, with {@link #hintMissingTool(Player, Tile)}.
     * The distance is not checked, so it can be asked before the player walks up to the resource.
     *
     * @param player the player
     * @param tile   tile with a resource
     * @return true when the resource needs no tool or the item in the player's hand is that tool
     */
    public boolean hasToolFor(Player player, Tile tile) {
        if (tile == null || !tile.hasResource()) {
            return false;
        }
        return hasRequiredTool(player, tile.getWorldResource());
    }

    /**
     * Tells the player which tool the resource on a tile needs: the kind of tool when the item in hand is not one, and
     * that it is too hard for the tool in hand when it is the right kind but of a lower tier, such as a stone pickaxe
     * on crystals.
     *
     * @param player the player
     * @param tile   tile with a resource that needs a tool; anything else does nothing
     */
    public void hintMissingTool(Player player, Tile tile) {
        if (tile == null || !tile.hasResource()) {
            return;
        }
        var resource = tile.getWorldResource();
        ItemType tool = resource.getType().getRequiredTool();
        if (tool == null) {
            return;
        }
        var held = player.getActiveItemType();
        log.debug("Cannot harvest {} at ({}, {}): the player holds {}",
                resource.getType(), tile.getX(), tile.getY(), held);
        if (resource.getType().isToolKind(held)) {
            hintSink.accept("Too hard for a " + held.getDisplayName().toLowerCase(Locale.ROOT)
                    + ", you need an iron " + tool.name().toLowerCase(Locale.ROOT));
            return;
        }
        hintSink.accept("Hold a " + tool.name().toLowerCase(Locale.ROOT) + " to mine this");
    }

    /**
     * Checks that the item in hand is a tool good enough for a resource, such as a pickaxe for iron ore or an iron
     * pickaxe for crystals. A tool in the bag outside the hotbar slot held in hand does not count.
     */
    private static boolean hasRequiredTool(Player player, Resource resource) {
        return resource.getType().canBeHarvestedWith(player.getActiveItemType());
    }

    /**
     * Processes a hit on a resource, applying damage and handling depletion.
     * The damage and the time before the next hit come from {@link ToolStats} for the item in hand.
     *
     * @param tool the item in hand, null for a bare hand
     * @param resource Resource being harvested
     * @param tileX Resource's X coordinate
     * @param tileY Resource's Y coordinate
     * @return true when the hit landed, false when the cooldown blocked it
     */
    private boolean handleResourceHit(ItemType tool, Resource resource, int tileX, int tileY) {
        // The cooldown runs on the game clock, which stands still while paused, so a pause neither skips nor ends it
        double currentTime = gameState.getGameTime();
        double cooldown = ToolStats.resourceCooldownMs(tool, resource.getType()) / MILLIS_PER_SECOND;

        if (isOnCooldown(resource, currentTime, cooldown)) {
            return false;
        }

        resource.startFlashing(currentTime);
        updateHitTimestamp(resource, currentTime);

        // The number shows what the hit took off, so the last hit on a nearly broken resource shows what was left
        final int healthBefore = resource.getHealth();
        boolean depleted = resource.takeDamage(ToolStats.resourceDamage(tool, resource.getType()));
        gameState.getDamageNumbers().spawn(DamageNumbers.Kind.RESOURCE, (double) healthBefore - resource.getHealth(),
                tileX, tileY, currentTime);
        if (depleted) {
            processResourceDepletion(resource, tileX, tileY);
        }
        return true;
    }

    /**
     * Handles depleted resource:
     * 1. Generates loot drops
     * 2. Places drops in world
     * 3. Removes resource from tile
     */
    private void processResourceDepletion(Resource resource, int tileX, int tileY) {
        List<Item> drops = LootManager.getInstance().generateLootForResource(resource.getType(), lootRandom.get());
        for (Item item : drops) {
            gameState.getDroppedItems().add(
                    new DroppedItem(
                            tileX, tileY, item,
                            gameState.getGameTime(),
                            DroppedItem.DropSource.RESOURCE
                    )
            );
        }

        removeResourceFromTile(tileX, tileY);
        clearResourceCooldown(resource);
    }

    /**
     * Validates resource interaction conditions:
     * - Tile exists and contains resource
     * - Player is within interaction distance
     */
    private static boolean isValidInteraction(Player player, Tile tile) {
        return tile != null && tile.hasResource() && isWithinInteractionDistance(player, tile);
    }

    /**
     * Checks if player is adjacent to resource tile.
     */
    private static boolean isWithinInteractionDistance(Player player, Tile tile) {
        int dx = Math.abs(player.getCurrentTileX() - tile.getX());
        int dy = Math.abs(player.getCurrentTileY() - tile.getY());
        return dx <= MAX_INTERACTION_DISTANCE &&
                dy <= MAX_INTERACTION_DISTANCE;
    }

    /**
     * Checks if resource is on cooldown from previous hit.
     */
    private boolean isOnCooldown(Resource resource, double currentTime, double cooldown) {
        double lastHit = gameState.getResourceHitTimes().getOrDefault(resource, Double.NEGATIVE_INFINITY);
        return (currentTime - lastHit) < cooldown;
    }

    /**
     * Updates last hit game time for resource.
     */
    private void updateHitTimestamp(Resource resource, double timestamp) {
        gameState.getResourceHitTimes().put(resource, timestamp);
    }

    /**
     * Removes resource from tile after depletion.
     */
    private void removeResourceFromTile(int tileX, int tileY) {
        TileMap map = gameState.getCurrentMap();
        if (map != null) {
            var tile = map.getTile(tileX, tileY);
            if (tile != null) {
                tile.setWorldResource(null);
            }
        }
    }

    /**
     * Clears cooldown tracking for depleted resource.
     */
    private void clearResourceCooldown(Resource resource) {
        gameState.getResourceHitTimes().remove(resource);
    }

}
