package com.feuerschvenger.perlinsedge.tools;

import com.feuerschvenger.perlinsedge.domain.utils.GameMode;
import com.feuerschvenger.perlinsedge.ui.view.FxToolkitSupport;
import org.junit.jupiter.api.Test;

import java.awt.image.BufferedImage;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** The screen of a running game, drawn frame after frame for the animation. */
class ShowcaseScreenTest {

    /** The scene the screens of the tests are built on. */
    private static final HeroScene SCENE = new HeroScene();

    /**
     * A freshly staged scene and the screen drawn over it.
     *
     * @param stage  the stage
     * @param screen the screen
     */
    private record Fixture(ShowcaseStage stage, ShowcaseScreen screen) {

        /** Stages the scene and builds the screen on the JavaFX thread. */
        static Fixture build() {
            final var stage = new ShowcaseCapture().stage(SCENE);
            return new Fixture(stage, FxToolkitSupport.onFx(() -> new ShowcaseScreen(stage, SCENE.world())));
        }

        /** Takes the next frame with the camera on the tile of the stage. */
        BufferedImage next() {
            return ShowcaseScreenTest.next(screen, stage.focus().x(), stage.focus().y());
        }
    }

    /** Counts the pixels that differ between two images of the same size. */
    private static int differing(BufferedImage first, BufferedImage second) {
        var count = 0;
        for (var y = 0; y < first.getHeight(); y++) {
            for (var x = 0; x < first.getWidth(); x++) {
                if (first.getRGB(x, y) != second.getRGB(x, y)) {
                    count++;
                }
            }
        }
        return count;
    }

    /** Takes the next frame of a screen with the camera on a tile. */
    private static BufferedImage next(ShowcaseScreen screen, double x, double y) {
        return FxToolkitSupport.onFx(() -> CaptureImages.toBuffered(screen.nextFrame(x, y, HeroSession.FRAME_SECONDS)));
    }

    /** The first frame of a running game is drawn the way the still image of a scene is. */
    @Test
    void theFirstFrameIsDrawnTheWayAStillImageIs() {
        final var still = Fixture.build();
        final var running = Fixture.build();

        final var expected = FxToolkitSupport.onFx(() -> CaptureImages.toBuffered(still.screen().render()));

        assertEquals(0, differing(expected, running.next()));
    }

    /** A frame drawn again with nothing changed is the same, so a still moment of the game gives equal frames. */
    @Test
    void aFrameDrawnAgainWithNothingChangedIsTheSame() {
        final var fixture = Fixture.build();

        final var first = fixture.next();
        final var second = fixture.next();

        assertEquals(0, differing(first, second));
    }

    /** The camera can rest between two tiles, and moving it moves the picture. */
    @Test
    void theCameraCanRestBetweenTwoTiles() {
        final var fixture = Fixture.build();
        final var focus = fixture.stage().focus();

        final var onTile = fixture.next();
        final var between = next(fixture.screen(), focus.x() + 0.5, focus.y());

        assertTrue(differing(onTile, between) > 1000);
    }

    /** The palette of the structures is shown while the game is in building mode, and hidden when it is not. */
    @Test
    void thePaletteIsShownInBuildingModeAndHiddenOtherwise() {
        final var fixture = Fixture.build();
        final var state = fixture.stage().state();
        final var plain = fixture.next();

        state.setCurrentGameMode(GameMode.BUILDING_MODE);
        sync(fixture.screen());
        final var building = fixture.next();
        state.setCurrentGameMode(GameMode.EXPLORATION);
        sync(fixture.screen());
        final var back = fixture.next();

        assertTrue(differing(plain, building) > 1000);
        assertEquals(0, differing(plain, back));
    }

    /** The manager of the player is built on the panels of the screen, a new one for each call. */
    @Test
    void theManagerOfThePlayerIsBuiltOnThePanelsOfTheScreen() {
        final var screen = Fixture.build().screen();

        final var first = FxToolkitSupport.onFx(screen::playerManager);
        final var second = FxToolkitSupport.onFx(screen::playerManager);

        assertNotNull(first);
        assertNotEquals(first, second);
    }

    /** Shows or hides the palette according to the mode of the game, on the JavaFX thread. */
    private static void sync(ShowcaseScreen screen) {
        FxToolkitSupport.onFx(() -> {
            screen.syncBuildingPalette();
            return null;
        });
    }
}
