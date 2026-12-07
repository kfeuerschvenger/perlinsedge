package com.feuerschvenger.perlinsedge.tools;

import com.feuerschvenger.perlinsedge.domain.entities.buildings.BuildingType;
import com.feuerschvenger.perlinsedge.domain.entities.buildings.Campfire;
import com.feuerschvenger.perlinsedge.domain.entities.creatures.Species;
import com.feuerschvenger.perlinsedge.domain.entities.items.Item;
import com.feuerschvenger.perlinsedge.domain.entities.items.ItemType;
import com.feuerschvenger.perlinsedge.domain.utils.GameMode;
import com.feuerschvenger.perlinsedge.domain.utils.Rgba;
import com.feuerschvenger.perlinsedge.domain.world.model.ResourceType;
import com.feuerschvenger.perlinsedge.domain.world.model.TileType;
import com.feuerschvenger.perlinsedge.ui.view.FxToolkitSupport;
import org.junit.jupiter.api.Test;

import java.util.List;

import static com.feuerschvenger.perlinsedge.tools.HeroGames.ANCHOR;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** The steps of the animated hero, each played in a real game: what they do is what the game does. */
class HeroStepsTest {

    /** The columns from the anchor the tree of the tests stands at. */
    private static final int TREE_X = 4;

    /** How many logs a campfire costs. */
    private static final int CAMPFIRE_LOGS = 3;

    /** The seconds the preview of a structure is held in the tests. */
    private static final double PREVIEW = 0.25;

    /** The colour of the slimes of the tests. */
    private static final Rgba GREEN = Rgba.LIGHT_GREEN;

    /** Starts a game with a tree on the ground and the tools a story needs in the hotbar. */
    private static HeroGame gameWithTree() {
        return HeroGames.start(stage -> stage.clearGround(2).plant(ResourceType.TREE, TREE_X, 0)
                .give(ItemType.AXE, 1).give(ItemType.HAMMER, 1).give(ItemType.SWORD, 1).give(ItemType.FLINT, 1)
                .hold(ItemType.AXE));
    }

    /** Counts the logs the player carries. */
    private static int logs(HeroGame game) {
        return game.player().getItemCount(new Item(ItemType.WOOD_LOG, 1));
    }

    /** Chopping goes on until the tree is gone, and the tree leaves logs on the ground. */
    @Test
    void choppingGoesOnUntilTheTreeIsGoneAndLeavesLogsOnTheGround() {
        final var game = gameWithTree();
        final var tile = game.state().getCurrentMap().getTile(ANCHOR.x() + TREE_X, ANCHOR.y());
        assertTrue(tile.hasResource());

        final var seconds = HeroGames.play(game, new HeroScript(List.of(new HeroChop(TREE_X, 0))));

        assertFalse(tile.hasResource());
        assertTrue(game.state().getDroppedItems().stream()
                .anyMatch(drop -> drop.getItem().getType() == ItemType.WOOD_LOG));
        assertTrue(seconds > 0.5 && seconds < 5.0, "seconds: " + seconds);
    }

    /** The player has to walk to the tree before the first hit, and ends next to it. */
    @Test
    void thePlayerWalksToTheTreeBeforeTheFirstHit() {
        final var game = gameWithTree();

        HeroGames.play(game, new HeroScript(List.of(new HeroChop(TREE_X, 0))));

        assertEquals(1, Math.abs(game.player().getCurrentTileX() - (ANCHOR.x() + TREE_X)));
    }

    /** Walking onto the tile where the tree fell picks its logs up. */
    @Test
    void walkingOntoTheTileWhereTheTreeFellPicksItsLogsUp() {
        final var game = gameWithTree();

        HeroGames.play(game, new HeroScript(List.of(new HeroChop(TREE_X, 0),
                new HeroCollect(TREE_X, 0, ItemType.WOOD_LOG, CAMPFIRE_LOGS))));

        assertTrue(logs(game) >= CAMPFIRE_LOGS, "logs: " + logs(game));
        assertEquals(ANCHOR.x() + TREE_X, game.player().getCurrentTileX());
    }

    /** A walk to a tile the player cannot reach, with nothing to collect, is an error and not a hang. */
    @Test
    void aWalkToATileThePlayerCannotReachIsAnError() {
        final var game = HeroGames.start(stage -> {
            stage.clearGround(2);
            stage.state().getCurrentMap().getTile(ANCHOR.x() + 2, ANCHOR.y()).setType(TileType.DEEP_WATER);
        });
        final var script = new HeroScript(List.of(new HeroCollect(2, 0, ItemType.WOOD_LOG, 1)));

        assertThrows(IllegalStateException.class, () -> HeroGames.play(game, script));
    }

    /** The preview of a structure is held in building mode, and the structure is then placed and paid for. */
    @Test
    void theStructureIsPreviewedInBuildingModeThenPlacedAndPaidFor() {
        final var game = HeroGames.start(stage -> stage.clearGround(2)
                .give(ItemType.HAMMER, 1).give(ItemType.FLINT, 1).give(ItemType.WOOD_LOG, CAMPFIRE_LOGS));
        final var script = new HeroScript(List.of(new HeroPitch(BuildingType.CAMPFIRE, 2, 1, PREVIEW)));

        FxToolkitSupport.onFx(() -> {
            script.tick(game, HeroSession.STEP_SECONDS);
            return null;
        });
        assertEquals(GameMode.BUILDING_MODE, game.state().getCurrentGameMode());
        assertTrue(game.stage().ghost().isPresent());
        assertEquals(ItemType.HAMMER, game.player().getActiveItemType());

        HeroGames.play(game, script);

        assertEquals(GameMode.EXPLORATION, game.state().getCurrentGameMode());
        assertTrue(game.stage().ghost().isEmpty());
        assertInstanceOf(Campfire.class,
                game.state().getCurrentMap().getTile(ANCHOR.x() + 2, ANCHOR.y() + 1).getBuilding());
        assertEquals(0, logs(game), "the logs of the pack paid for it");
        assertEquals(0, game.player().getItemCount(new Item(ItemType.FLINT, 1)));
    }

    /** A structure the pack cannot pay for is an error, never a gap in the story. */
    @Test
    void aStructureThePackCannotPayForIsAnError() {
        final var game = HeroGames.start(stage -> stage.clearGround(2).give(ItemType.HAMMER, 1));
        final var script = new HeroScript(List.of(new HeroPitch(BuildingType.CAMPFIRE, 2, 1, PREVIEW)));

        assertThrows(IllegalStateException.class, () -> HeroGames.play(game, script));
    }

    /** Fuel fed to a campfire makes it burn. */
    @Test
    void fuelFedToACampfireMakesItBurn() {
        final var game = HeroGames.start(stage -> stage.clearGround(2).place(BuildingType.CAMPFIRE, 2, 1, 0));

        HeroGames.play(game, new HeroScript(List.of(new HeroFuel(2, 1, ItemType.WOOD_LOG, 2))));

        final var campfire = assertInstanceOf(Campfire.class,
                game.state().getCurrentMap().getTile(ANCHOR.x() + 2, ANCHOR.y() + 1).getBuilding());
        assertTrue(campfire.isLit());
    }

    /** The night falls over the seconds of the step and the sky goes back to its own pace. */
    @Test
    void theNightFallsOverTheSecondsOfTheStepAndTheSkyGoesBackToItsPace() {
        final var game = HeroGames.start(stage -> stage.clearGround(1));
        final var sky = game.state().getDayCycle();
        final var before = sky.clockHours();

        final var seconds = HeroGames.play(game, new HeroScript(List.of(new HeroNightfall(2.0, 1.0))));

        assertEquals(1.0, seconds, HeroSession.STEP_SECONDS);
        assertEquals(before + 2.0, sky.clockHours(), 0.1);
        assertEquals(1.0, game.skyRate());
    }

    /** A creature turns up and the player waits until it is near, then fights it until it is gone. */
    @Test
    void aCreatureTurnsUpAndThePlayerFightsItUntilItIsGone() {
        final var game = HeroGames.start(stage -> stage.clearGround(5).give(ItemType.SWORD, 1));
        final var script = new HeroScript(List.of(new HeroHold(ItemType.SWORD),
                new HeroSpawn(Species.SLIME, 4, -2, GREEN), new HeroAwait(3.0), new HeroDuel()));

        HeroGames.play(game, script);

        assertEquals(ItemType.SWORD, game.player().getActiveItemType());
        assertTrue(game.state().getCreatures().isEmpty());
        assertTrue(game.nearestCreature().isEmpty());
    }

    /** Waiting for a creature ends at once when there is none, so a story never waits for nothing. */
    @Test
    void waitingForACreatureEndsAtOnceWhenThereIsNone() {
        final var game = HeroGames.start(stage -> stage.clearGround(1));

        assertTrue(new HeroAwait(3.0).advance(game, 0.0));
        assertTrue(new HeroDuel().advance(game, 0.0));
    }

    /** Waiting for a creature goes on while it is farther than the distance. */
    @Test
    void waitingForACreatureGoesOnWhileItIsFar() {
        final var game = HeroGames.start(stage -> stage.clearGround(8).spawn(Species.SLIME, 6, 0, GREEN));

        assertFalse(new HeroAwait(2.0).advance(game, 0.0));
        assertTrue(new HeroAwait(7.0).advance(game, 0.0));
        assertEquals(6.0, game.distanceToPlayer(game.nearestCreature().orElseThrow()), 0.5);
    }

    /** The same steps in the same world play out the same way, whatever the machine does around them. */
    @Test
    void theSameStepsPlayOutTheSameWay() {
        final var first = gameWithTree();
        final var second = gameWithTree();

        final var firstSeconds = HeroGames.play(first, new HeroScript(List.of(new HeroChop(TREE_X, 0))));
        final var secondSeconds = HeroGames.play(second, new HeroScript(List.of(new HeroChop(TREE_X, 0))));

        assertEquals(firstSeconds, secondSeconds, 0.0);
        assertEquals(first.player().getPosX(), second.player().getPosX(), 0.0);
        assertEquals(first.player().getPosY(), second.player().getPosY(), 0.0);
        assertEquals(first.state().getGameTime(), second.state().getGameTime(), 0.0);
    }

    /** Holding an item the hotbar does not carry is an error. */
    @Test
    void holdingAnItemTheHotbarDoesNotCarryIsAnError() {
        final var game = HeroGames.start(stage -> stage.clearGround(1));
        final var hold = new HeroHold(ItemType.TORCH);

        assertThrows(IllegalStateException.class, () -> hold.begin(game));
        assertNotEquals(ItemType.TORCH, game.player().getActiveItemType());
    }
}
