package com.feuerschvenger.perlinsedge.infra.fx.utils;

import com.feuerschvenger.perlinsedge.ui.view.FxToolkitSupport;
import javafx.scene.image.Image;
import javafx.scene.image.PixelReader;
import javafx.scene.image.WritableImage;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** How the arrow strip is cut and which frame points the way a shot flies. */
class ProjectileFramesTest {

    /** Half the width and height of a tile at zoom 1, which fix the shape of the view. */
    private static final double HALF_WIDTH = 16.0;
    private static final double HALF_HEIGHT = 8.0;
    /** The colours of the head of the arrow and of its feathers, as ARGB. */
    private static final int[] HEAD_COLOURS = {0xFFDCECF8, 0xFFAEADB8};
    private static final int[] FEATHER_COLOURS = {0xFFFCF4E4, 0xFFBCD0E6};

    @ParameterizedTest(name = "{0},{1} points {2}")
    @CsvSource({
            "1, -1, 0", "1, 0, 1", "1, 1, 2", "0, 1, 3", "-1, 1, 4", "-1, 0, 5", "-1, -1, 6", "0, -1, 7",
            "3, -3, 0", "0.2, 0.2, 2", "-0.01, -0.01, 6"
    })
    void aDirectionInTileSpaceGetsTheFrameThatPointsThatWayOnScreen(double dx, double dy, int frame) {
        assertEquals(frame, ProjectileFrames.frameOf(dx, dy, HALF_WIDTH, HALF_HEIGHT));
    }

    @Test
    void aStripOfTheWrongSizeIsNotCut() {
        final List<Image> frames = FxToolkitSupport.onFx(() -> ProjectileFrames.slice(new WritableImage(100, 16)));

        assertTrue(frames.isEmpty());
    }

    @Test
    void aStripOfEightCellsIsCutIntoEightFramesOfOneCell() {
        final List<Image> frames = FxToolkitSupport.onFx(() -> ProjectileFrames.slice(
                new WritableImage(ProjectileFrames.CELL * ProjectileFrames.DIRECTIONS, ProjectileFrames.CELL)));

        assertEquals(ProjectileFrames.DIRECTIONS, frames.size());
        assertEquals(ProjectileFrames.CELL, (int) frames.get(0).getWidth());
        assertEquals(ProjectileFrames.CELL, (int) frames.get(0).getHeight());
    }

    @Test
    void theSpriteManagerHoldsAFrameForEveryDirectionAndNoneBeyond() {
        for (var direction = 0; direction < ProjectileFrames.DIRECTIONS; direction++) {
            assertNotNull(SpriteManager.getInstance().getArrowFrame(direction), "direction " + direction);
        }
        assertNull(SpriteManager.getInstance().getArrowFrame(-1));
        assertNull(SpriteManager.getInstance().getArrowFrame(ProjectileFrames.DIRECTIONS));
    }

    /** The mean position of the pixels of an image that have one of the colours. */
    private static double[] centroid(Image image, int[] colours) {
        final PixelReader reader = image.getPixelReader();
        double sumX = 0;
        double sumY = 0;
        var count = 0;
        for (var y = 0; y < (int) image.getHeight(); y++) {
            for (var x = 0; x < (int) image.getWidth(); x++) {
                final int argb = reader.getArgb(x, y);
                for (int colour : colours) {
                    if (argb == colour) {
                        sumX += x;
                        sumY += y;
                        count++;
                    }
                }
            }
        }
        assertTrue(count > 0, "the frame has none of the colours");
        return new double[]{sumX / count, sumY / count};
    }

    @Test
    void everyFrameHasItsHeadOnTheLeadingSideAndItsFeathersOnTheTrailingSide() {
        for (var direction = 0; direction < ProjectileFrames.DIRECTIONS; direction++) {
            final int index = direction;
            final boolean headLeads = FxToolkitSupport.onFx(() -> {
                final Image frame = SpriteManager.getInstance().getArrowFrame(index);
                final double[] head = centroid(frame, HEAD_COLOURS);
                final double[] feathers = centroid(frame, FEATHER_COLOURS);
                final double angle = Math.toRadians(45.0 * index);
                return (head[0] - feathers[0]) * Math.cos(angle) + (head[1] - feathers[1]) * Math.sin(angle) > 0;
            });
            assertTrue(headLeads, "the head trails the feathers in direction " + direction);
        }
    }
}
