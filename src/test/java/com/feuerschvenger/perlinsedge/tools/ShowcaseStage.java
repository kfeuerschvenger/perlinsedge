package com.feuerschvenger.perlinsedge.tools;

import com.feuerschvenger.perlinsedge.app.managers.BuildingManager;
import com.feuerschvenger.perlinsedge.app.managers.CombatManager;
import com.feuerschvenger.perlinsedge.app.managers.ContainerManager;
import com.feuerschvenger.perlinsedge.app.managers.GameStateManager;
import com.feuerschvenger.perlinsedge.config.RecipeManager;
import com.feuerschvenger.perlinsedge.domain.combat.Projectile;
import com.feuerschvenger.perlinsedge.domain.combat.ProjectileProfile;
import com.feuerschvenger.perlinsedge.domain.entities.Entity;
import com.feuerschvenger.perlinsedge.domain.entities.Player;
import com.feuerschvenger.perlinsedge.domain.entities.buildings.BuildingType;
import com.feuerschvenger.perlinsedge.domain.entities.creatures.Creature;
import com.feuerschvenger.perlinsedge.domain.entities.creatures.CreatureFactory;
import com.feuerschvenger.perlinsedge.domain.entities.creatures.Species;
import com.feuerschvenger.perlinsedge.domain.entities.items.Item;
import com.feuerschvenger.perlinsedge.domain.entities.items.ItemType;
import com.feuerschvenger.perlinsedge.domain.utils.Rgba;
import com.feuerschvenger.perlinsedge.domain.world.model.Resource;
import com.feuerschvenger.perlinsedge.domain.world.model.ResourceType;
import com.feuerschvenger.perlinsedge.domain.world.model.SpawnPoint;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.function.BooleanSupplier;

/**
 * The hands of a {@link ShowcaseScene}: it places the player, the creatures, the structures and the items of a scene on
 * a world, with the managers the game itself uses, so a scene holds only what the game can hold. Every position is an
 * offset in tiles from the anchor of the scene, along the axes of the map: a larger X is down and to the right on the
 * screen and a larger Y is down and to the left. The stage keeps no randomness of its own, and the colour a creature
 * would pick at random is named by the scene, so the same calls give the same world.
 */
final class ShowcaseStage {

    /** How many fixed steps a walk of the player may take before it is cut short, which ends any path of the scenes. */
    private static final int MAX_WALK_STEPS = 600;

    /** The seconds of game time of one step of a walk or of a flight, a frame of a game at 60 per second. */
    private static final double STEP_SECONDS = 1.0 / 60.0;

    /** The seconds the player rests after a hit, which is longer than the flash of a hit lasts. */
    private static final double HURT_REST_SECONDS = 5.0;

    /** How far from the wanted tile, in tiles, a tile for a creature is looked for. */
    private static final int SPAWN_REACH = 8;

    /** The steps a shot is flown for at most, which ends any flight of the scenes. */
    private static final int MAX_FLIGHT_STEPS = 600;

    /** The factor that spreads the visual seed of a planted resource over the tiles, so neighbours look different. */
    private static final long PLANT_SEED = 7919;

    /** The world the scene is staged on. */
    private final GameStateManager state;

    /** The tile the scene is built around. */
    private final SpawnPoint anchor;

    /** The recipes the structures are paid with. */
    private final RecipeManager recipes;

    /** Places the structures with the rules of the game. */
    private final BuildingManager buildings;

    /** Opens the containers the player interacts with, which is how a chest is reached. */
    private final ContainerManager containers = new ContainerManager();

    /** Flies the shots of the scene. */
    private final CombatManager combat;

    /** The tile the camera is centred on. */
    private SpawnPoint focus;

    /** The structure the building preview shows, or null for none. */
    private Ghost ghost;

    /**
     * One structure the player is about to place: where it would stand and the colour the game tints it with.
     *
     * @param type     the kind of structure
     * @param tileX    the column of the tile
     * @param tileY    the row of the tile
     * @param rotation the way it faces
     * @param colour   the tint that tells whether it can be placed
     */
    record Ghost(BuildingType type, int tileX, int tileY, int rotation, Rgba colour) {
    }

    /**
     * Creates a stage on a world. The creatures a world is born with are removed, so a scene shows only what it places,
     * and the player is put on the anchor.
     *
     * @param state  the world, with a map and a player
     * @param anchor the tile the scene is built around
     */
    ShowcaseStage(GameStateManager state, SpawnPoint anchor) {
        this.state = state;
        this.anchor = anchor;
        this.focus = anchor;
        this.recipes = new RecipeManager();
        this.buildings = new BuildingManager(state, recipes, containers);
        this.combat = new CombatManager(state);
        state.setCreatures(List.of());
        state.getPlayer().setPosition(anchor.x(), anchor.y());
    }

    /** @return the world the scene is staged on */
    GameStateManager state() {
        return state;
    }

    /** @return the recipes of the game, which the panels of the scene list */
    RecipeManager recipes() {
        return recipes;
    }

    /** @return the manager that places and uses the structures, which a scene that plays out in time drives too */
    BuildingManager buildings() {
        return buildings;
    }

    /** @return the manager that flies the shots and hurts the creatures */
    CombatManager combat() {
        return combat;
    }

    /** @return the manager that opens the containers the player interacts with */
    ContainerManager containers() {
        return containers;
    }

    /** @return the tile the scene is built around */
    SpawnPoint anchor() {
        return anchor;
    }

    /** @return the tile the camera is centred on */
    SpawnPoint focus() {
        return focus;
    }

    /** @return the structure the building preview shows, when the scene asked for one */
    Optional<Ghost> ghost() {
        return Optional.ofNullable(ghost);
    }

    /**
     * Gives the player the tile an offset from the anchor stands for.
     *
     * @param dx the columns from the anchor
     * @param dy the rows from the anchor
     * @return the tile
     */
    SpawnPoint at(int dx, int dy) {
        return new SpawnPoint(anchor.x() + dx, anchor.y() + dy);
    }

    /**
     * Centres the camera on a tile.
     *
     * @param dx the columns from the anchor
     * @param dy the rows from the anchor
     * @return this stage
     */
    ShowcaseStage focusOn(int dx, int dy) {
        this.focus = at(dx, dy);
        return this;
    }

    /**
     * Makes the square of ground around the anchor free: no resource and no structure stands on it.
     *
     * @param radius how many tiles the square reaches from the anchor in each direction
     * @return this stage
     */
    ShowcaseStage clearGround(int radius) {
        for (var dy = -radius; dy <= radius; dy++) {
            for (var dx = -radius; dx <= radius; dx++) {
                final var tile = state.getCurrentMap().getTile(anchor.x() + dx, anchor.y() + dy);
                tile.setWorldResource(null);
                tile.setBuilding(null);
            }
        }
        return this;
    }

    /**
     * Walks the player to a tile with the pathfinding and the walk cycle of the game, so it ends up facing the way it
     * went.
     *
     * @param dx the columns from the anchor
     * @param dy the rows from the anchor
     * @return this stage
     * @throws IllegalStateException when the walk cannot start
     */
    ShowcaseStage walkPlayerTo(int dx, int dy) {
        final var player = state.getPlayer();
        final var target = at(dx, dy);
        if (!player.moveTo(state.getCurrentMap(), target.x(), target.y())) {
            throw new IllegalStateException("The player cannot walk to " + target);
        }
        for (var step = 0; step < MAX_WALK_STEPS && player.isMoving(); step++) {
            player.update(STEP_SECONDS);
        }
        return this;
    }

    /**
     * Grows a resource on a tile, the way the generator of the world puts one there.
     *
     * @param type the kind of resource
     * @param dx   the columns from the anchor
     * @param dy   the rows from the anchor
     * @return this stage
     */
    ShowcaseStage plant(ResourceType type, int dx, int dy) {
        final var tile = at(dx, dy);
        state.getCurrentMap().getTile(tile.x(), tile.y()).setWorldResource(new Resource(type, tile.x() * PLANT_SEED
                + tile.y()));
        return this;
    }

    /**
     * Puts the player on a tile at once.
     *
     * @param dx the columns from the anchor
     * @param dy the rows from the anchor
     * @return this stage
     */
    ShowcaseStage placePlayer(int dx, int dy) {
        final var tile = at(dx, dy);
        state.getPlayer().setPosition(tile.x(), tile.y());
        return this;
    }

    /**
     * Turns the player toward a direction the way an attack does, which also draws the pose of the attack.
     *
     * @param direction one of the direction constants of {@link Entity}
     * @param cooldown  the seconds the pose lasts
     * @return this stage
     */
    ShowcaseStage aimPlayer(int direction, double cooldown) {
        state.getPlayer().startAttack(direction, cooldown);
        return this;
    }

    /**
     * Stores items in the pack of the player, which fills the hotbar first and then the inventory.
     *
     * @param type     the kind of item
     * @param quantity how many
     * @return this stage
     */
    ShowcaseStage give(ItemType type, int quantity) {
        state.getPlayer().addItem(new Item(type, quantity));
        return this;
    }

    /**
     * Takes everything out of the pack of the player.
     *
     * @return this stage
     */
    ShowcaseStage emptyPack() {
        state.getPlayer().clearInventory();
        return this;
    }

    /**
     * Holds the hotbar slot that carries a kind of item in hand.
     *
     * @param type the kind of item, which must be in the hotbar
     * @return this stage
     * @throws IllegalStateException when the hotbar holds no such item
     */
    ShowcaseStage hold(ItemType type) {
        final var player = state.getPlayer();
        for (var slot = 0; slot < Player.HOTBAR_SIZE; slot++) {
            final var item = player.getItemAt(slot);
            if (item != null && item.getType() == type) {
                player.selectHotbarSlot(slot);
                return this;
            }
        }
        throw new IllegalStateException("The hotbar holds no " + type);
    }

    /**
     * Sets the health of the player.
     *
     * @param health the health the player has left
     * @return this stage
     */
    ShowcaseStage hurtPlayerTo(double health) {
        final var player = state.getPlayer();
        player.takeDamage(player.getHealth() - health);
        // The red flash of a fresh hit has faded by the time the scene is taken
        player.update(HURT_REST_SECONDS);
        return this;
    }

    /**
     * Puts a creature on the tile nearest to an offset that its habitat accepts and that is free, so a duck is on the
     * water, a boar on the woodland and no creature stands on the player or on another creature.
     *
     * @param species the kind of creature
     * @param dx      the columns from the anchor
     * @param dy      the rows from the anchor
     * @return this stage
     * @throws IllegalStateException when no tile within {@link #SPAWN_REACH} of the offset suits the species
     */
    ShowcaseStage spawn(Species species, int dx, int dy) {
        create(species, dx, dy);
        return this;
    }

    /**
     * Puts a creature on the tile nearest to an offset, as {@link #spawn(Species, int, int)} does, and gives it a
     * colour, for a species whose colour the game picks at random.
     *
     * @param species the kind of creature
     * @param dx      the columns from the anchor
     * @param dy      the rows from the anchor
     * @param colour  the colour of the creature
     * @return this stage
     * @throws IllegalStateException when no tile within {@link #SPAWN_REACH} of the offset suits the species
     */
    ShowcaseStage spawn(Species species, int dx, int dy, Rgba colour) {
        create(species, dx, dy).setColor(colour);
        return this;
    }

    /** Adds a creature of a species to the world on the free tile of its habitat nearest to an offset. */
    private Creature create(Species species, int dx, int dy) {
        final var tile = habitatTileNear(species, at(dx, dy));
        final var all = new ArrayList<>(state.getCreatures());
        final var creature = CreatureFactory.create(species, tile.x(), tile.y(), all.size());
        all.add(creature);
        state.setCreatures(all);
        return creature;
    }

    /** Finds the free tile of the habitat of a species nearest to a tile, ring by ring and row by row. */
    private SpawnPoint habitatTileNear(Species species, SpawnPoint wanted) {
        final var map = state.getCurrentMap();
        for (var ring = 0; ring <= SPAWN_REACH; ring++) {
            for (var y = wanted.y() - ring; y <= wanted.y() + ring; y++) {
                for (var x = wanted.x() - ring; x <= wanted.x() + ring; x++) {
                    final var onRing = Math.max(Math.abs(x - wanted.x()), Math.abs(y - wanted.y())) == ring;
                    if (onRing && map.isValidCoordinate(x, y) && species.habitat().accepts(map, x, y)
                            && isFree(x, y)) {
                        return new SpawnPoint(x, y);
                    }
                }
            }
        }
        throw new IllegalStateException("No tile for a " + species + " within " + SPAWN_REACH + " tiles of " + wanted);
    }

    /** Tells whether neither the player nor a creature stands on a tile. */
    private boolean isFree(int x, int y) {
        final var player = state.getPlayer();
        return (player.getCurrentTileX() != x || player.getCurrentTileY() != y)
                && state.getCreatures().stream().noneMatch(c -> c.getCurrentTileX() == x && c.getCurrentTileY() == y);
    }

    /**
     * Places a structure with the building manager of the game, paying for it with a stock of its ingredients that is
     * taken back afterwards, so the pack of the player is what it was. The structure is refused, with an exception,
     * when the game would refuse it.
     *
     * @param type     the kind of structure
     * @param dx       the columns from the anchor
     * @param dy       the rows from the anchor
     * @param rotation the way it faces
     * @return this stage
     * @throws IllegalStateException when the game refuses the structure on that tile
     */
    ShowcaseStage place(BuildingType type, int dx, int dy, int rotation) {
        final var tile = at(dx, dy);
        final var stock = new ArrayList<Item>();
        recipes.getBuildingRecipeByType(type).ifPresent(recipe -> recipe.ingredients()
                .forEach(ingredient -> stock.add(new Item(ingredient.itemType(), ingredient.quantity()))));
        final var placed = withPack(stock, () -> {
            select(type, rotation);
            try {
                return buildings.placeBuilding(tile.x(), tile.y());
            } finally {
                buildings.setSelectedBuildingType(null);
            }
        });
        if (!placed) {
            throw new IllegalStateException("The game refuses a " + type + " at " + tile);
        }
        return this;
    }

    /**
     * Runs an action with the pack of the player replaced by a stock, and puts the items and the hand back afterwards,
     * also when the action fails. The items keep their order but the slots may be compacted.
     */
    private boolean withPack(List<Item> stock, BooleanSupplier action) {
        final var player = state.getPlayer();
        final var saved = new ArrayList<>(player.getInventory());
        final var hand = player.getSelectedHotbarIndex();
        player.clearInventory();
        stock.forEach(player::addItem);
        try {
            return action.getAsBoolean();
        } finally {
            player.setItems(saved);
            player.selectHotbarSlot(hand);
        }
    }

    /**
     * Loads units into the station on a tile, the fuel and the things it processes, one unit at a time with a click on
     * the station as the player does, so a campfire that is given logs burns and shows its light. The units come from a
     * spare stock, so the pack of the player is what it was.
     *
     * @param dx    the columns from the anchor
     * @param dy    the rows from the anchor
     * @param type  the kind of item
     * @param units how many units
     * @return this stage
     * @throws IllegalStateException when there is no station on the tile or it takes fewer units than asked
     */
    ShowcaseStage load(int dx, int dy, ItemType type, int units) {
        final var tile = at(dx, dy);
        final var player = state.getPlayer();
        final var loaded = withPack(List.of(new Item(type, units)), () -> {
            player.selectHotbarSlot(0);
            for (var unit = 0; unit < units && player.getActiveItem() != null; unit++) {
                buildings.interactWithBuilding(tile.x(), tile.y());
            }
            return player.getItemCount(new Item(type, 1)) == 0;
        });
        if (!loaded) {
            throw new IllegalStateException("There is no station at " + tile + " that takes " + units + " " + type);
        }
        return this;
    }

    /**
     * Stores items in the chest on a tile, which is opened with a click as the player does.
     *
     * @param dx    the columns from the anchor
     * @param dy    the rows from the anchor
     * @param items what the chest holds
     * @return this stage
     * @throws IllegalStateException when there is no chest on the tile
     */
    ShowcaseStage fillChest(int dx, int dy, Item... items) {
        final var tile = at(dx, dy);
        containers.closeContainer();
        buildings.interactWithBuilding(tile.x(), tile.y());
        if (!containers.isContainerOpen()) {
            throw new IllegalStateException("There is no chest at " + tile);
        }
        final var chest = containers.getOpenContainer();
        containers.closeContainer();
        for (var item : items) {
            chest.addItem(item);
        }
        return this;
    }

    /**
     * Shows the structure the player is about to place as the game does while the hammer is in hand: the pointer rests
     * on the tile and a tinted copy stands over it, whose colour tells whether the structure can be placed there with
     * what the player carries.
     *
     * @param type     the kind of structure
     * @param dx       the columns from the anchor
     * @param dy       the rows from the anchor
     * @param rotation the way it faces
     * @return this stage
     */
    ShowcaseStage previewBuilding(BuildingType type, int dx, int dy, int rotation) {
        final var tile = at(dx, dy);
        select(type, rotation);
        // The preview stands on the tile under the pointer
        state.setMouseOverTile(tile.x(), tile.y());
        ghost = new Ghost(type, tile.x(), tile.y(), rotation, buildings.getPlacementPreviewColor(tile.x(), tile.y()));
        return this;
    }

    /**
     * Places the structure the preview shows, paying for it from the pack of the player as the game does when the
     * pointer clicks, and takes the preview and the hammer mode away.
     *
     * @return this stage
     * @throws IllegalStateException when no preview is shown or the game refuses the structure, for example because
     *                               the pack of the player cannot pay for it
     */
    ShowcaseStage placePreviewed() {
        if (ghost == null) {
            throw new IllegalStateException("No structure is previewed");
        }
        final var shown = ghost;
        try {
            if (!buildings.placeBuilding(shown.tileX(), shown.tileY())) {
                throw new IllegalStateException("The game refuses a " + shown.type() + " at " + shown.tileX() + ","
                        + shown.tileY());
            }
        } finally {
            buildings.setSelectedBuildingType(null);
            buildings.deactivateBuildingMode();
            clearPreview();
        }
        return this;
    }

    /** Takes the structure preview away, as the game does when the piece is placed or the hammer leaves the hand. */
    void clearPreview() {
        ghost = null;
    }

    /** Chooses a structure in building mode, turned the way the rotation key would have turned it. */
    private void select(BuildingType type, int rotation) {
        buildings.activateBuildingMode();
        buildings.setSelectedBuildingType(type);
        final var turns = Math.floorMod(rotation, type.rotationCount());
        while (buildings.getRotation(type) != turns) {
            buildings.rotateSelected();
        }
    }

    /** @return the type of the structure the player has chosen in building mode, or null */
    BuildingType selectedBuilding() {
        return buildings.getSelectedBuildingType();
    }

    /**
     * Gives the way the next piece of a type would face, which the palette shows on its card.
     *
     * @param type the kind of structure
     * @return the rotation
     */
    int rotationOf(BuildingType type) {
        return buildings.getRotation(type);
    }

    /**
     * Looses an arrow of the weapon in hand from a shooter toward a target and lets it fly for a number of tiles, so it
     * is caught in flight, with the flight of the game.
     *
     * @param shooter the entity that looses it
     * @param target  the entity it flies toward
     * @param tiles   how many tiles it has flown when the scene is taken
     * @return this stage
     * @throws IllegalStateException when the world refuses the shot
     */
    ShowcaseStage loose(Entity shooter, Entity target, double tiles) {
        final var profile = ProjectileProfile.playerArrow(1, tiles + 1, ItemType.ARROW);
        final var arrow = Projectile.aimedAt(shooter, target.getPosX(), target.getPosY(), profile);
        if (!combat.launch(arrow)) {
            throw new IllegalStateException("The world refuses another shot");
        }
        for (var step = 0; step < MAX_FLIGHT_STEPS && flownTiles(arrow, shooter) < tiles; step++) {
            combat.updateProjectiles(STEP_SECONDS);
        }
        return this;
    }

    /** Measures how far a shot has flown from its shooter, in tiles. */
    private static double flownTiles(Projectile arrow, Entity shooter) {
        return Math.hypot(arrow.getX() - shooter.getPosX(), arrow.getY() - shooter.getPosY());
    }
}
