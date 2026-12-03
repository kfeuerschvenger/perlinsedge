package com.feuerschvenger.perlinsedge.tools;

import com.feuerschvenger.perlinsedge.config.AppConfig;
import com.feuerschvenger.perlinsedge.ui.view.FxToolkitSupport;
import org.junit.jupiter.api.Test;

import java.awt.image.BufferedImage;
import java.util.HashSet;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** The images of the showcase: drawn with the screen of the game, and the same every time. */
class ShowcaseCaptureTest {

    private static BufferedImage render(ShowcaseScene scene) {
        return FxToolkitSupport.onFx(() -> CaptureImages.toBuffered(new ShowcaseCapture().render(scene)));
    }

    private static int distinctColours(BufferedImage image) {
        final var colours = new HashSet<Integer>();
        for (var y = 0; y < image.getHeight(); y++) {
            for (var x = 0; x < image.getWidth(); x++) {
                colours.add(image.getRGB(x, y));
            }
        }
        return colours.size();
    }

    @Test
    void everySceneIsDrawnAtTheSizeOfTheShowcaseWithMoreThanAFlatFill() {
        for (var scene : ShowcaseScenes.all()) {
            final var image = render(scene);

            assertEquals(ShowcaseScenes.WIDTH, image.getWidth(), scene.file());
            assertEquals(ShowcaseScenes.HEIGHT, image.getHeight(), scene.file());
            assertTrue(distinctColours(image) > 64, scene.file());
        }
    }

    @Test
    void theSameSceneIsDrawnPixelForPixelTheSameEveryTime() {
        for (var scene : ShowcaseScenes.all()) {
            final var first = render(scene);
            final var second = render(scene);

            for (var y = 0; y < first.getHeight(); y++) {
                for (var x = 0; x < first.getWidth(); x++) {
                    assertEquals(first.getRGB(x, y), second.getRGB(x, y), scene.file() + " at " + x + "," + y);
                }
            }
        }
    }

    @Test
    void drawingASceneLeavesTheConfiguredMapTypeAsItWas() {
        final var before = AppConfig.getInstance().world().getCurrentMapType();

        render(new CombatScene());

        assertEquals(before, AppConfig.getInstance().world().getCurrentMapType());
    }

    @Test
    void theCraftingSceneShowsTheOpenPanelOverTheWorld() {
        final var open = render(new CraftingScene());
        final var closed = render(new ClosedCrafting());

        // The panel is dark and sits in the middle of the view, so that part of the image differs from the bare world
        var differing = 0;
        for (var y = ShowcaseScenes.HEIGHT / 3; y < ShowcaseScenes.HEIGHT / 2; y++) {
            for (var x = ShowcaseScenes.WIDTH / 3; x < ShowcaseScenes.WIDTH / 2; x++) {
                if (open.getRGB(x, y) != closed.getRGB(x, y)) {
                    differing++;
                }
            }
        }
        assertTrue(differing > 1000, "pixels that differ: " + differing);
    }

    /** The crafting scene with its panel left closed. */
    private static final class ClosedCrafting implements ShowcaseScene {
        private final CraftingScene scene = new CraftingScene();

        @Override
        public String file() {
            return scene.file();
        }

        @Override
        public CaptureSpec world() {
            return scene.world();
        }

        @Override
        public int siteRadius() {
            return scene.siteRadius();
        }

        @Override
        public void stage(ShowcaseStage stage) {
            scene.stage(stage);
        }
    }
}
