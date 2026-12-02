package com.feuerschvenger.perlinsedge.infra.fx.graphics.helpers;

import com.feuerschvenger.perlinsedge.infra.fx.utils.ProjectileFrames;
import com.feuerschvenger.perlinsedge.infra.fx.utils.SpriteManager;
import com.feuerschvenger.perlinsedge.ui.view.CanvasProbe;
import com.feuerschvenger.perlinsedge.ui.view.FxToolkitSupport;
import javafx.scene.image.Image;
import javafx.scene.paint.Color;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Renders the arrow through the painter into a small canvas. A sheet frame is told from the stand-in dot by painting the
 * same arrow again with the frame withheld: the dot is filled with a colour no frame uses, and the frame paints its
 * opaque pixels and nothing else.
 */
class FxProjectilePainterRenderTest {

    private static final int SIZE = 160;
    private static final int ANCHOR_X = SIZE / 2;
    private static final int ANCHOR_Y = SIZE / 2;
    private static final double ZOOM = 1.0;
    private static final int ALPHA_SHIFT = 24;
    private static final int ART_SCALE = 2;
    private static final int HALF_TILE_HEIGHT = 16;
    /** Share of the expected pixel count a pipeline may be off by at the edges of a scaled image. */
    private static final double EDGE_TOLERANCE = 0.05;
    /** The colour of the stand-in dot. */
    private static final Color DOT = Color.rgb(0xa0, 0x64, 0x3f);
    /** Colour tolerance when looking for the dot. */
    private static final int DOT_TOLERANCE = 8;

    private static CanvasProbe draw(Image frame) {
        return CanvasProbe.render(SIZE, SIZE, gc -> {
            gc.setImageSmoothing(false);
            FxProjectilePainter.draw(gc, ANCHOR_X, ANCHOR_Y, ZOOM, frame);
        });
    }

    private static int opaquePixels(Image frame) {
        return FxToolkitSupport.onFx(() -> {
            final var reader = frame.getPixelReader();
            var count = 0;
            for (var y = 0; y < (int) frame.getHeight(); y++) {
                for (var x = 0; x < (int) frame.getWidth(); x++) {
                    if ((reader.getArgb(x, y) >>> ALPHA_SHIFT) != 0) {
                        count++;
                    }
                }
            }
            return count;
        });
    }

    @ParameterizedTest
    @ValueSource(ints = {0, 1, 2, 3, 4, 5, 6, 7})
    void everyDirectionDrawsItsSheetFrameAndNotTheStandInDot(int direction) {
        final Image frame = SpriteManager.getInstance().getArrowFrame(direction);

        assertNotNull(frame, "no arrow frame for direction " + direction);
        final CanvasProbe sprite = draw(frame);
        final CanvasProbe dot = draw(null);

        final double expected = opaquePixels(frame) * ART_SCALE * ART_SCALE;
        assertEquals(expected, sprite.painted(), expected * EDGE_TOLERANCE,
                "direction " + direction + " is not its frame");
        assertTrue(dot.near(DOT, DOT_TOLERANCE) > 0, "there is no stand-in dot to tell");
        assertEquals(0, sprite.near(DOT, DOT_TOLERANCE), "direction " + direction + " was drawn as the dot");
    }

    @Test
    void theArrowIsCentredOnTheTileAndRaisedAboveTheGround() {
        final Image frame = SpriteManager.getInstance().getArrowFrame(0);

        final CanvasProbe sprite = draw(frame);

        final int half = ProjectileFrames.CELL * ART_SCALE / 2;
        final int inCell = sprite.painted(ANCHOR_X - half, ANCHOR_Y - half, ANCHOR_X + half, ANCHOR_Y + half);
        assertEquals(sprite.painted(), inCell,
                "the arrow stays within its cell around the tile centre");
        assertEquals(0, sprite.painted(0, ANCHOR_Y + HALF_TILE_HEIGHT, SIZE, SIZE), "the arrow is above the ground");
    }

    @Test
    void theStandInDotIsDrawnWhenTheArtIsMissing() {
        assertTrue(draw(null).painted() > 0);
    }
}
