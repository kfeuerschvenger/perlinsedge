package com.feuerschvenger.perlinsedge.tools;

import com.feuerschvenger.perlinsedge.domain.entities.buildings.BuildingType;
import com.feuerschvenger.perlinsedge.domain.entities.buildings.Campfire;
import com.feuerschvenger.perlinsedge.domain.entities.items.ItemType;
import com.feuerschvenger.perlinsedge.domain.world.model.MapType;
import com.feuerschvenger.perlinsedge.domain.world.time.DayPhase;
import com.feuerschvenger.perlinsedge.ui.view.FxToolkitSupport;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertNotSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** The story of the animated hero, played in its real world: every beat of it happens, in the time it is meant to. */
class HeroSceneTest {

    /** The shortest the story may last, in seconds of game time. */
    private static final double SHORTEST = 8.0;

    /** The longest the story may last, in seconds of game time. */
    private static final double LONGEST = 10.0;

    /** Stages the scene on its world and starts a game on it. */
    private static HeroGame start(HeroScene scene) {
        final var stage = new ShowcaseCapture().stage(scene);
        return FxToolkitSupport.onFx(() -> new HeroGame(stage,
                new ShowcaseScreen(stage, scene.world()).playerManager()));
    }

    /** The scene is a forest at the size of the showcase images, with a script of its own for every call. */
    @Test
    void theSceneIsAForestAtTheSizeOfTheShowcase() {
        final var scene = new HeroScene();

        assertEquals(MapType.DENSE_FOREST, scene.world().type());
        assertEquals(ShowcaseScenes.WIDTH, scene.world().width());
        assertEquals(ShowcaseScenes.HEIGHT, scene.world().height());
        assertEquals("hero", scene.file());
        assertNotSame(scene.script(), scene.script());
    }

    /** The story starts with the player at the start, a tree where the chopping is, the axe in hand and no creature. */
    @Test
    void theStoryStartsWithAnAxeInHandAndATreeToChop() {
        final var scene = new HeroScene();
        final var stage = new ShowcaseCapture().stage(scene);
        final var anchor = stage.anchor();

        assertTrue(stage.state().getCurrentMap().getTile(anchor.x(), anchor.y()).hasResource());
        assertEquals(ItemType.AXE, stage.state().getPlayer().getActiveItemType());
        assertTrue(stage.state().getCreatures().isEmpty());
        assertFalse(scene.script().isOver());
    }

    /** The whole story plays: the tree falls, the campfire stands, night comes and the slime is beaten. */
    @Test
    void theWholeStoryPlaysWithEveryBeatOfIt() {
        final var scene = new HeroScene();
        final var game = start(scene);
        final var anchor = game.stage().anchor();
        final var script = scene.script();

        final var seconds = HeroGames.play(game, script);

        assertTrue(seconds >= SHORTEST && seconds <= LONGEST, "seconds: " + seconds);
        assertFalse(game.state().getCurrentMap().getTile(anchor.x(), anchor.y()).hasResource(), "the tree fell");
        assertInstanceOf(Campfire.class, game.state().getCurrentMap().getTile(anchor.x() + 1, anchor.y() + 1)
                .getBuilding());
        assertEquals(BuildingType.CAMPFIRE, game.state().getCurrentMap().getTile(anchor.x() + 1, anchor.y() + 1)
                .getBuilding().getType());
        assertEquals(DayPhase.NIGHT, game.state().getDayCycle().phase(), "night has fallen");
        assertTrue(game.state().getCreatures().isEmpty(), "the slime is beaten");
        assertFalse(game.player().isDead());
        assertEquals(1.0, game.skyRate());
    }

    /** The same story plays out the same way twice. */
    @Test
    void theStoryPlaysOutTheSameWayTwice() {
        final var scene = new HeroScene();
        final var first = start(scene);
        final var second = start(scene);

        final var firstSeconds = HeroGames.play(first, scene.script());
        final var secondSeconds = HeroGames.play(second, scene.script());

        assertEquals(firstSeconds, secondSeconds, 0.0);
        assertEquals(first.player().getHealth(), second.player().getHealth(), 0.0);
        assertEquals(first.state().getDayCycle().secondsIntoCycle(), second.state().getDayCycle().secondsIntoCycle(),
                0.0);
    }
}
