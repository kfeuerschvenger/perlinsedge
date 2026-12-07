package com.feuerschvenger.perlinsedge.tools;

import com.feuerschvenger.perlinsedge.app.managers.InteractionManager;
import com.feuerschvenger.perlinsedge.domain.entities.creatures.Species;
import com.feuerschvenger.perlinsedge.domain.entities.items.ItemType;
import com.feuerschvenger.perlinsedge.domain.utils.Rgba;
import com.feuerschvenger.perlinsedge.domain.world.model.ResourceType;
import org.junit.jupiter.api.Test;

import java.util.List;

import static com.feuerschvenger.perlinsedge.tools.HeroGames.ANCHOR;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** The game of the animated hero: ticked by a fixed step, with the managers of the game in the order it runs them. */
class HeroGameTest {

    /** The number of ticks that make a second of game time. */
    private static final int TICKS_PER_SECOND = HeroSession.FRAMES_PER_SECOND * HeroSession.STEPS_PER_FRAME;

    /** Ticking advances the clock of the game by the sum of the steps. */
    @Test
    void tickingAdvancesTheClockOfTheGame() {
        final var game = HeroGames.start(stage -> stage.clearGround(1));

        HeroGames.tick(game, TICKS_PER_SECOND);

        assertEquals(1.0, game.state().getGameTime(), 1e-9);
    }

    /** The sky moves at the pace of the game until it is told otherwise, and then at the pace it is told. */
    @Test
    void theSkyMovesAtThePaceOfTheGameUntilItIsToldOtherwise() {
        final var game = HeroGames.start(stage -> stage.clearGround(1));
        final var sky = game.state().getDayCycle();
        final var start = sky.secondsIntoCycle();

        HeroGames.tick(game, TICKS_PER_SECOND);
        assertEquals(start + 1.0, sky.secondsIntoCycle(), 1e-6);

        game.setSkyRate(10.0);
        HeroGames.tick(game, TICKS_PER_SECOND);

        assertEquals(start + 1.0 + 10.0, sky.secondsIntoCycle(), 1e-6);
        assertEquals(10.0, game.skyRate());
    }

    /** A sky that does not move forward is refused. */
    @Test
    void aSkyThatDoesNotMoveForwardIsRefused() {
        final var game = HeroGames.start(stage -> stage.clearGround(1));

        assertThrows(IllegalArgumentException.class, () -> game.setSkyRate(0));
        assertThrows(IllegalArgumentException.class, () -> game.setSkyRate(-1));
        assertThrows(IllegalArgumentException.class, () -> game.setSkyRate(Double.NaN));
        assertEquals(1.0, game.skyRate());
    }

    /** A click on a resource is carried out by the game: it walks and hits, and the game is busy meanwhile. */
    @Test
    void aClickOnAResourceWalksAndHitsAndTheGameIsBusyMeanwhile() {
        final var game = HeroGames.start(stage -> stage.clearGround(3).plant(ResourceType.TREE, 3, 0)
                .give(ItemType.AXE, 1).hold(ItemType.AXE));

        final var outcome = game.click(ANCHOR.x() + 3, ANCHOR.y());

        assertEquals(InteractionManager.Outcome.ACCEPTED, outcome);
        assertTrue(game.isBusy());
        HeroGames.tick(game, TICKS_PER_SECOND * 3);
        assertFalse(game.isBusy());
    }

    /** Plays a script that chops a tree in a fresh game and lists what the tree dropped. */
    private static List<String> dropsOfAChoppedTree() {
        final var game = HeroGames.start(stage -> stage.clearGround(3).plant(ResourceType.TREE, 3, 0)
                .give(ItemType.AXE, 1).hold(ItemType.AXE));
        HeroGames.play(game, new HeroScript(List.of(new HeroChop(3, 0))));
        return game.state().getDroppedItems().stream()
                .map(drop -> drop.getItem().getType() + ":" + drop.getItem().getQuantity()).toList();
    }

    /** The drops of a tree come from a seeded source, so two games chopping the same tree get the same things. */
    @Test
    void theDropsOfAChoppedTreeAreTheSameInEveryGame() {
        final var first = dropsOfAChoppedTree();
        final var second = dropsOfAChoppedTree();

        assertFalse(first.isEmpty());
        assertEquals(first, second);
    }

    /** A click on bare ground is refused, since there is nothing to interact with. */
    @Test
    void aClickOnBareGroundIsRefused() {
        final var game = HeroGames.start(stage -> stage.clearGround(3));

        assertEquals(InteractionManager.Outcome.REFUSED, game.click(ANCHOR.x() + 2, ANCHOR.y()));
        assertFalse(game.isBusy());
    }

    /** An order to a tile walks the player there and cancels what it was doing. */
    @Test
    void anOrderToATileWalksThePlayerThere() {
        final var game = HeroGames.start(stage -> stage.clearGround(3));

        assertTrue(game.walkTo(ANCHOR.x() + 2, ANCHOR.y()));
        HeroGames.tick(game, TICKS_PER_SECOND * 2);

        assertEquals(ANCHOR.x() + 2, game.player().getCurrentTileX());
    }

    /** The nearest creature is the one closest to the player, and a dead one is no creature. */
    @Test
    void theNearestCreatureIsTheOneClosestToThePlayer() {
        final var game = HeroGames.start(stage -> stage.clearGround(8)
                .spawn(Species.SLIME, 6, 0, Rgba.LIGHT_GREEN).spawn(Species.SLIME, 3, 3, Rgba.LIGHT_GREEN));
        final var near = game.nearestCreature().orElseThrow();

        assertEquals(ANCHOR.x() + 3, near.getCurrentTileX());
        assertEquals(Math.hypot(3, 3), game.distanceToPlayer(near), 0.5);

        near.takeDamage(near.getHealth(), game.player());

        assertEquals(ANCHOR.x() + 6, game.nearestCreature().orElseThrow().getCurrentTileX());
    }
}
