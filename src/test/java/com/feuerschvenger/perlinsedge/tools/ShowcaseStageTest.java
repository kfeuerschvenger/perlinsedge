package com.feuerschvenger.perlinsedge.tools;

import com.feuerschvenger.perlinsedge.app.managers.GameStateManager;
import com.feuerschvenger.perlinsedge.domain.entities.Entity;
import com.feuerschvenger.perlinsedge.domain.entities.Player;
import com.feuerschvenger.perlinsedge.domain.entities.buildings.BuildingType;
import com.feuerschvenger.perlinsedge.domain.entities.buildings.Campfire;
import com.feuerschvenger.perlinsedge.domain.entities.buildings.Chest;
import com.feuerschvenger.perlinsedge.domain.entities.creatures.Species;
import com.feuerschvenger.perlinsedge.domain.entities.items.Item;
import com.feuerschvenger.perlinsedge.domain.entities.items.ItemType;
import com.feuerschvenger.perlinsedge.domain.utils.Rgba;
import com.feuerschvenger.perlinsedge.domain.world.model.ResourceType;
import com.feuerschvenger.perlinsedge.domain.world.model.SpawnPoint;
import com.feuerschvenger.perlinsedge.domain.world.model.TileType;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.Objects;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** The hands of a showcase scene: everything it places goes through the rules of the game. */
class ShowcaseStageTest {

    /** The width and the height of the test map, in tiles. */
    private static final int MAP_SIZE = 40;

    /** The tile the stage is built around. */
    private static final SpawnPoint ANCHOR = new SpawnPoint(20, 20);

    /** The health a player starts with. */
    private static final double FULL_HEALTH = 100.0;

    /** The world the stage works on. */
    private GameStateManager state;

    /** The stage under test. */
    private ShowcaseStage stage;

    /** Builds a grass map with a player and a stage on it. */
    @BeforeEach
    void setUp() {
        state = new GameStateManager();
        state.setCurrentMap(Maps.filled(MAP_SIZE, MAP_SIZE, TileType.GRASS));
        state.setPlayer(new Player(1, 1));
        stage = new ShowcaseStage(state, ANCHOR);
    }

    /** Gives the tile the player stands on. */
    private SpawnPoint playerTile() {
        return new SpawnPoint(state.getPlayer().getCurrentTileX(), state.getPlayer().getCurrentTileY());
    }

    /** The stage starts with no creature, the player on the anchor and the camera on it. */
    @Test
    void theStageStartsEmptyWithThePlayerOnTheAnchorAndTheCameraOnIt() {
        assertEquals(ANCHOR, playerTile());
        assertEquals(ANCHOR, stage.focus());
        assertTrue(state.getCreatures().isEmpty());
        assertTrue(stage.ghost().isEmpty());
    }

    /** An offset is added to the anchor, whatever it is used for. */
    @Test
    void offsetsAreCountedFromTheAnchor() {
        assertEquals(new SpawnPoint(23, 18), stage.at(3, -2));
        stage.focusOn(1, 2).placePlayer(-4, 5);

        assertEquals(new SpawnPoint(21, 22), stage.focus());
        assertEquals(new SpawnPoint(16, 25), playerTile());
    }

    /** The cost of a structure comes out of a spare stock, never out of the pack of the player. */
    @Test
    void aStructureIsPlacedByTheBuildingManagerAndPaidForOutOfASpareStock() {
        stage.give(ItemType.AXE, 1);

        stage.place(BuildingType.WORKBENCH, 2, 0, 0);

        assertEquals(BuildingType.WORKBENCH, state.getCurrentMap().getTile(22, 20).getBuilding().getType());
        assertEquals(ItemType.AXE, state.getPlayer().getItemAt(0).getType());
        assertEquals(1, state.getPlayer().getItems().stream().filter(Objects::nonNull).count(),
                "the cost of the piece is not taken from the pack of the player");
    }

    /** A structure the game refuses is an exception, so a scene never has a silent gap. */
    @Test
    void aStructureTheGameRefusesIsAnErrorNotASilentGap() {
        stage.clearGround(1);
        state.getCurrentMap().getTile(22, 20).setType(TileType.DEEP_WATER);

        assertThrows(IllegalStateException.class, () -> stage.place(BuildingType.CHEST, 2, 0, 0));
        assertThrows(IllegalStateException.class, () -> stage.place(BuildingType.CHEST, 0, 0, 0),
                "the player stands on the tile");
    }

    /** A refused structure leaves the pack and the hand of the player as they were. */
    @Test
    void aRefusedStructureLeavesThePackAndTheHandAsTheyWere() {
        stage.give(ItemType.AXE, 1).give(ItemType.BOW, 1).hold(ItemType.BOW);
        state.getCurrentMap().getTile(22, 20).setType(TileType.DEEP_WATER);

        assertThrows(IllegalStateException.class, () -> stage.place(BuildingType.CHEST, 2, 0, 0));

        assertEquals(ItemType.AXE, state.getPlayer().getItemAt(0).getType());
        assertEquals(ItemType.BOW, state.getPlayer().getActiveItemType());
        assertEquals(2, state.getPlayer().getItems().stream().filter(Objects::nonNull).count());
    }

    /** A structure is placed facing the way the scene asks. */
    @Test
    void aStructureThatTurnsIsPlacedFacingTheWayAsked() {
        stage.place(BuildingType.CHEST, 3, 0, 2);

        assertEquals(2, state.getCurrentMap().getTile(23, 20).getBuilding().getRotation());
    }

    /** A campfire given logs through a click on it burns and lights the world. */
    @Test
    void aCampfireThatIsGivenLogsBurnsAndLightsTheWorld() {
        stage.place(BuildingType.CAMPFIRE, 2, 0, 0);
        assertEquals(1, state.getLights().size());

        stage.load(2, 0, ItemType.WOOD_LOG, 2);

        final var campfire = assertInstanceOf(Campfire.class, state.getCurrentMap().getTile(22, 20).getBuilding());
        assertTrue(campfire.isLit());
        assertEquals(2, campfire.count(ItemType.WOOD_LOG));
    }

    /** The units of a load come from a spare stock, so the pack and the hand are what they were. */
    @Test
    void loadingLeavesThePackAndTheHandAsTheyWere() {
        stage.give(ItemType.AXE, 1).give(ItemType.BOW, 1).hold(ItemType.BOW);
        stage.place(BuildingType.CAMPFIRE, 2, 0, 0);

        stage.load(2, 0, ItemType.WOOD_LOG, 2);

        assertEquals(ItemType.BOW, state.getPlayer().getActiveItemType());
        assertEquals(2, state.getPlayer().getItems().stream().filter(Objects::nonNull).count());
    }

    /** Loading where there is no station, more than it takes or what it refuses is an exception. */
    @Test
    void loadingWhereThereIsNoStationOrMoreThanItTakesIsAnError() {
        stage.place(BuildingType.CAMPFIRE, 2, 0, 0);

        assertThrows(IllegalStateException.class, () -> stage.load(5, 5, ItemType.WOOD_LOG, 1));
        assertThrows(IllegalStateException.class, () -> stage.load(2, 0, ItemType.WOOD_LOG, 1000));
        assertThrows(IllegalStateException.class, () -> stage.load(2, 0, ItemType.AXE, 1));
    }

    /** A chest is opened with a click and receives the items. */
    @Test
    void aChestIsFilledWithItems() {
        stage.place(BuildingType.CHEST, 2, 0, 0);
        final var stone = new Item(ItemType.STONE, 5);

        stage.fillChest(2, 0, stone);

        final var chest = (Chest) state.getCurrentMap().getTile(22, 20).getBuilding();
        assertEquals(ItemType.STONE, chest.getItemAt(0).getType());
    }

    /** Filling a tile that holds no chest is an exception. */
    @Test
    void fillingWhereThereIsNoChestIsAnError() {
        final var stone = new Item(ItemType.STONE, 1);

        assertThrows(IllegalStateException.class, () -> stage.fillChest(5, 5, stone));
    }

    /** Clearing the ground removes the resources on the square and leaves the rest. */
    @Test
    void clearingGroundTakesTheResourcesOffTheSquare() {
        Maps.place(state.getCurrentMap(), 21, 21, ResourceType.TREE);
        Maps.place(state.getCurrentMap(), 25, 25, ResourceType.TREE);

        stage.clearGround(2);

        assertFalse(state.getCurrentMap().getTile(21, 21).hasResource());
        assertTrue(state.getCurrentMap().getTile(25, 25).hasResource(), "outside the square nothing changes");
    }

    /** The hotbar fills in order and the hand holds the item asked for. */
    @Test
    void theHotbarFillsInOrderAndTheHandHoldsWhatIsAsked() {
        stage.give(ItemType.AXE, 1).give(ItemType.BOW, 1).give(ItemType.ARROW, 12).hold(ItemType.BOW);

        assertEquals(1, state.getPlayer().getSelectedHotbarIndex());
        assertEquals(ItemType.BOW, state.getPlayer().getActiveItemType());
        assertThrows(IllegalStateException.class, () -> stage.hold(ItemType.TORCH));
        stage.emptyPack();
        assertNull(state.getPlayer().getActiveItem());
    }

    /** A hurt player keeps the health and loses the flash of the hit. */
    @Test
    void aHurtPlayerKeepsTheHealthAndLosesTheFlashOfTheHit() {
        stage.hurtPlayerTo(70);

        assertEquals(70, state.getPlayer().getHealth(), 1e-9);
        assertTrue(state.getPlayer().getSecondsSinceHurt() > 1.0);
        assertEquals(FULL_HEALTH, state.getPlayer().getMaxHealth(), 1e-9);
    }

    /** A walk ends on the tile, facing the way the player went. */
    @Test
    void aWalkLeavesThePlayerOnTheTileFacingTheWayItWent() {
        stage.walkPlayerTo(4, 0);

        assertEquals(stage.at(4, 0), playerTile());
        assertEquals(Entity.DIR_RIGHT, state.getPlayer().getDirection());
    }

    /** A walk to a tile the player cannot reach is an exception. */
    @Test
    void aWalkThatCannotStartIsAnError() {
        state.getCurrentMap().getTile(24, 20).setType(TileType.DEEP_WATER);

        assertThrows(IllegalStateException.class, () -> stage.walkPlayerTo(4, 0));
        assertEquals(ANCHOR, playerTile());
    }

    /** A creature goes to the nearest tile its habitat accepts. */
    @Test
    void aCreatureSnapsToTheNearestTileOfItsHabitat() {
        // Ducks keep to the water and the shore, so the duck goes to the stream two tiles away, not to the open grass
        for (var y = 0; y < MAP_SIZE; y++) {
            state.getCurrentMap().getTile(22, y).setType(TileType.SHALLOW_WATER);
        }

        stage.spawn(Species.DUCK, 0, 0);

        final var duck = state.getCreatures().getFirst();
        assertEquals(Species.DUCK, duck.species());
        assertTrue(Species.DUCK.habitat().accepts(state.getCurrentMap(), duck.getCurrentTileX(),
                duck.getCurrentTileY()));
        assertNotEquals(playerTile(), new SpawnPoint(duck.getCurrentTileX(), duck.getCurrentTileY()));
        assertEquals(1, Math.abs(duck.getCurrentTileX() - ANCHOR.x()), "the nearest tile of the shore");
    }

    /** A creature named with a colour has that colour, whatever the game would have picked at random. */
    @Test
    void aCreatureIsGivenTheColourTheSceneNames() {
        final var colour = Rgba.LIGHT_PINK;

        stage.spawn(Species.SLIME, 3, 0, colour);

        assertEquals(colour, state.getCreatures().getFirst().getColor());
    }

    /** Two creatures never share a tile, nor does one stand on the player. */
    @Test
    void twoCreaturesNeverShareATileOrTheTileOfThePlayer() {
        stage.spawn(Species.SLIME, 0, 0).spawn(Species.SLIME, 0, 0).spawn(Species.SLIME, 0, 0);

        final var tiles = state.getCreatures().stream()
                .map(c -> new SpawnPoint(c.getCurrentTileX(), c.getCurrentTileY())).distinct().toList();
        assertEquals(3, tiles.size());
        assertFalse(tiles.contains(ANCHOR));
    }

    /** A creature with no suitable tile within reach is an exception. */
    @Test
    void aCreatureWithNoTileWithinReachIsAnError() {
        for (var y = 0; y < MAP_SIZE; y++) {
            for (var x = 0; x < MAP_SIZE; x++) {
                state.getCurrentMap().getTile(x, y).setType(TileType.DEEP_WATER);
            }
        }

        assertThrows(IllegalStateException.class, () -> stage.spawn(Species.SKELETON, 0, 0));
    }

    /** An arrow is caught in flight, between the shooter and the target. */
    @Test
    void anArrowIsCaughtInFlightBetweenTheShooterAndTheTarget() {
        stage.give(ItemType.BOW, 1).placePlayer(4, 0).spawn(Species.SKELETON, -4, 0);
        final var skeleton = state.getCreatures().getFirst();

        stage.loose(state.getPlayer(), skeleton, 2.0);

        assertEquals(1, state.getProjectiles().size());
        final var arrow = state.getProjectiles().getFirst();
        assertFalse(arrow.isDone());
        assertTrue(Math.hypot(arrow.getX() - 24, arrow.getY() - 20) >= 2.0);
        assertTrue(arrow.getX() > skeleton.getPosX(), "it has not reached the skeleton");
    }

    /** The preview stands on the tile under the pointer, tinted by the colour the game gives it. */
    @Test
    void thePreviewStandsOnTheTileUnderThePointerAndIsTintedByWhatTheGameSays() {
        stage.give(ItemType.HAMMER, 1).give(ItemType.WOOD_PLANK, 4);

        stage.previewBuilding(BuildingType.WORKBENCH, 3, 1, 0);

        final var ghost = stage.ghost().orElseThrow();
        assertEquals(BuildingType.WORKBENCH, ghost.type());
        assertEquals(stage.at(3, 1), new SpawnPoint(ghost.tileX(), ghost.tileY()));
        assertEquals(23, state.getMouseOverTile()[0]);
        assertEquals(21, state.getMouseOverTile()[1]);
        assertEquals(BuildingType.WORKBENCH, stage.selectedBuilding());
        assertTrue(ghost.colour().g() > ghost.colour().r(), "green: the piece can be placed and is paid for");
    }

    /** A resource is grown on a tile the way the generator puts one there, with the health of its kind. */
    @Test
    void aPlantedResourceStandsOnTheTileWithTheHealthOfItsKind() {
        stage.plant(ResourceType.TREE, 2, -1).plant(ResourceType.TREE, 3, -1);

        final var first = state.getCurrentMap().getTile(22, 19).getWorldResource();
        final var second = state.getCurrentMap().getTile(23, 19).getWorldResource();
        assertEquals(ResourceType.TREE, first.getType());
        assertTrue(first.getHealth() > 0);
        assertNotEquals(first.getVisualSeed(), second.getVisualSeed(), "neighbours look different");
    }

    /** The structure of a preview is placed and paid for out of the pack of the player, and the preview goes. */
    @Test
    void thePreviewedStructureIsPlacedAndPaidForOutOfThePackAndThePreviewGoes() {
        stage.give(ItemType.HAMMER, 1).give(ItemType.WOOD_PLANK, 4).hold(ItemType.HAMMER);
        stage.previewBuilding(BuildingType.WORKBENCH, 3, 1, 0);
        final var planks = state.getPlayer().getItemCount(new Item(ItemType.WOOD_PLANK, 1));

        stage.placePreviewed();

        assertEquals(BuildingType.WORKBENCH, state.getCurrentMap().getTile(23, 21).getBuilding().getType());
        assertTrue(state.getPlayer().getItemCount(new Item(ItemType.WOOD_PLANK, 1)) < planks);
        assertTrue(stage.ghost().isEmpty());
        assertNull(stage.selectedBuilding());
    }

    /** With nothing previewed there is nothing to place. */
    @Test
    void withNothingPreviewedThereIsNothingToPlace() {
        assertThrows(IllegalStateException.class, stage::placePreviewed);
    }

    /** A previewed structure the pack cannot pay for is refused, and the preview and the mode are cleared anyway. */
    @Test
    void aPreviewedStructureThePackCannotPayForIsRefusedAndTheModeIsCleared() {
        stage.give(ItemType.HAMMER, 1);
        stage.previewBuilding(BuildingType.WORKBENCH, 3, 1, 0);

        assertThrows(IllegalStateException.class, stage::placePreviewed);

        assertTrue(stage.ghost().isEmpty());
        assertNull(stage.selectedBuilding());
        assertNull(state.getCurrentMap().getTile(23, 21).getBuilding());
    }

    /** The preview can be taken away without placing anything. */
    @Test
    void thePreviewCanBeTakenAwayWithoutPlacingAnything() {
        stage.give(ItemType.HAMMER, 1).previewBuilding(BuildingType.WORKBENCH, 3, 1, 0);

        stage.clearPreview();

        assertTrue(stage.ghost().isEmpty());
    }

    /** The managers the stage places things with are the ones a running game drives. */
    @Test
    void theManagersOfTheStageAreTheOnesARunningGameDrives() {
        assertNotNull(stage.buildings());
        assertNotNull(stage.combat());
        assertNotNull(stage.containers());
        assertSame(stage.buildings(), stage.buildings());
    }
}
