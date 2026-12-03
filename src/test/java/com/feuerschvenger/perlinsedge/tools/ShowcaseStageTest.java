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
import com.feuerschvenger.perlinsedge.domain.world.model.ResourceType;
import com.feuerschvenger.perlinsedge.domain.world.model.SpawnPoint;
import com.feuerschvenger.perlinsedge.domain.world.model.TileType;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** The hands of a showcase scene: everything it places goes through the rules of the game. */
class ShowcaseStageTest {

    private static final int MAP_SIZE = 40;
    private static final SpawnPoint ANCHOR = new SpawnPoint(20, 20);
    private static final double FULL_HEALTH = 100.0;

    private GameStateManager state;
    private ShowcaseStage stage;

    @BeforeEach
    void setUp() {
        state = new GameStateManager();
        state.setCurrentMap(Maps.filled(MAP_SIZE, MAP_SIZE, TileType.GRASS));
        state.setPlayer(new Player(1, 1));
        stage = new ShowcaseStage(state, ANCHOR);
    }

    private SpawnPoint playerTile() {
        return new SpawnPoint(state.getPlayer().getCurrentTileX(), state.getPlayer().getCurrentTileY());
    }

    @Test
    void theStageStartsEmptyWithThePlayerOnTheAnchorAndTheCameraOnIt() {
        assertEquals(ANCHOR, playerTile());
        assertEquals(ANCHOR, stage.focus());
        assertTrue(state.getCreatures().isEmpty());
        assertTrue(stage.ghost().isEmpty());
    }

    @Test
    void offsetsAreCountedFromTheAnchor() {
        assertEquals(new SpawnPoint(23, 18), stage.at(3, -2));
        stage.focusOn(1, 2).placePlayer(-4, 5);

        assertEquals(new SpawnPoint(21, 22), stage.focus());
        assertEquals(new SpawnPoint(16, 25), playerTile());
    }

    @Test
    void aStructureIsPlacedByTheBuildingManagerAndPaidForOutOfASpareStock() {
        stage.give(ItemType.AXE, 1);

        stage.place(BuildingType.WORKBENCH, 2, 0, 0);

        assertEquals(BuildingType.WORKBENCH, state.getCurrentMap().getTile(22, 20).getBuilding().getType());
        assertEquals(ItemType.AXE, state.getPlayer().getItemAt(0).getType());
        assertEquals(1, state.getPlayer().getItems().stream().filter(item -> item != null).count(),
                "the cost of the piece is not taken from the pack of the player");
    }

    @Test
    void aStructureTheGameRefusesIsAnErrorNotASilentGap() {
        stage.clearGround(1);
        state.getCurrentMap().getTile(22, 20).setType(TileType.DEEP_WATER);

        assertThrows(IllegalStateException.class, () -> stage.place(BuildingType.CHEST, 2, 0, 0));
        assertThrows(IllegalStateException.class, () -> stage.place(BuildingType.CHEST, 0, 0, 0),
                "the player stands on the tile");
    }

    @Test
    void aStructureThatTurnsIsPlacedFacingTheWayAsked() {
        stage.place(BuildingType.CHEST, 3, 0, 2);

        assertEquals(2, state.getCurrentMap().getTile(23, 20).getBuilding().getRotation());
    }

    @Test
    void aCampfireThatIsGivenLogsBurnsAndLightsTheWorld() {
        stage.place(BuildingType.CAMPFIRE, 2, 0, 0);
        assertEquals(1, state.getLights().size());

        stage.load(2, 0, ItemType.WOOD_LOG, 2);

        final var campfire = assertInstanceOf(Campfire.class, state.getCurrentMap().getTile(22, 20).getBuilding());
        assertTrue(campfire.isLit());
        assertEquals(2, campfire.count(ItemType.WOOD_LOG));
    }

    @Test
    void loadingWhereThereIsNoStationOrMoreThanItTakesIsAnError() {
        stage.place(BuildingType.CAMPFIRE, 2, 0, 0);

        assertThrows(IllegalStateException.class, () -> stage.load(5, 5, ItemType.WOOD_LOG, 1));
        assertThrows(IllegalStateException.class, () -> stage.load(2, 0, ItemType.WOOD_LOG, 1000));
        assertThrows(IllegalStateException.class, () -> stage.load(2, 0, ItemType.AXE, 1));
    }

    @Test
    void aChestIsFilledWithItems() {
        stage.place(BuildingType.CHEST, 2, 0, 0);

        stage.fillChest(2, 0, new Item(ItemType.STONE, 5));

        final var chest = (Chest) state.getCurrentMap().getTile(22, 20).getBuilding();
        assertEquals(ItemType.STONE, chest.getItemAt(0).getType());
        assertThrows(IllegalStateException.class, () -> stage.fillChest(5, 5, new Item(ItemType.STONE, 1)));
    }

    @Test
    void clearingGroundTakesTheResourcesOffTheSquare() {
        Maps.place(state.getCurrentMap(), 21, 21, ResourceType.TREE);
        Maps.place(state.getCurrentMap(), 25, 25, ResourceType.TREE);

        stage.clearGround(2);

        assertFalse(state.getCurrentMap().getTile(21, 21).hasResource());
        assertTrue(state.getCurrentMap().getTile(25, 25).hasResource(), "outside the square nothing changes");
    }

    @Test
    void theHotbarFillsInOrderAndTheHandHoldsWhatIsAsked() {
        stage.give(ItemType.AXE, 1).give(ItemType.BOW, 1).give(ItemType.ARROW, 12).hold(ItemType.BOW);

        assertEquals(1, state.getPlayer().getSelectedHotbarIndex());
        assertEquals(ItemType.BOW, state.getPlayer().getActiveItemType());
        assertThrows(IllegalStateException.class, () -> stage.hold(ItemType.TORCH));
        stage.emptyPack();
        assertNull(state.getPlayer().getActiveItem());
    }

    @Test
    void aHurtPlayerKeepsTheHealthAndLosesTheFlashOfTheHit() {
        stage.hurtPlayerTo(70);

        assertEquals(70, state.getPlayer().getHealth(), 1e-9);
        assertTrue(state.getPlayer().getSecondsSinceHurt() > 1.0);
        assertEquals(FULL_HEALTH, state.getPlayer().getMaxHealth(), 1e-9);
    }

    @Test
    void aWalkLeavesThePlayerOnTheTileFacingTheWayItWent() {
        stage.walkPlayerTo(4, 0);

        assertEquals(stage.at(4, 0), playerTile());
        assertEquals(Entity.DIR_RIGHT, state.getPlayer().getDirection());
    }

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

    @Test
    void twoCreaturesNeverShareATileOrTheTileOfThePlayer() {
        stage.spawn(Species.SLIME, 0, 0).spawn(Species.SLIME, 0, 0).spawn(Species.SLIME, 0, 0);

        final var tiles = state.getCreatures().stream()
                .map(c -> new SpawnPoint(c.getCurrentTileX(), c.getCurrentTileY())).distinct().toList();
        assertEquals(3, tiles.size());
        assertFalse(tiles.contains(ANCHOR));
    }

    @Test
    void aCreatureWithNoTileWithinReachIsAnError() {
        for (var y = 0; y < MAP_SIZE; y++) {
            for (var x = 0; x < MAP_SIZE; x++) {
                state.getCurrentMap().getTile(x, y).setType(TileType.DEEP_WATER);
            }
        }

        assertThrows(IllegalStateException.class, () -> stage.spawn(Species.SKELETON, 0, 0));
    }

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
}
