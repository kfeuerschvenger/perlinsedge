package com.feuerschvenger.perlinsedge.infra.fx.utils;

import com.feuerschvenger.perlinsedge.domain.entities.creatures.Facing;
import com.feuerschvenger.perlinsedge.ui.view.FxToolkitSupport;
import javafx.scene.image.Image;
import javafx.scene.image.WritableImage;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Cutting a creature sheet into the frame of every pose and facing, with the left facing ones mirrored. */
class CreatureFramesTest {

    private static final int CELL_WIDTH = 3;
    private static final int CELL_HEIGHT = 2;
    private static final int POSES = 2;
    /** A colour for every pixel of a cell, so a mirrored frame can be told from the original. */
    private static final int FRONT_BASE = 0xFF100000;
    private static final int BACK_BASE = 0xFF001000;

    /** A sheet where every pixel has its own colour: the column, the cell and the position tell where it came from. */
    private static WritableImage sheet() {
        final var image = new WritableImage(CELL_WIDTH * CreatureSheet.COLUMNS, CELL_HEIGHT * POSES);
        final var writer = image.getPixelWriter();
        for (int row = 0; row < POSES; row++) {
            for (int y = 0; y < CELL_HEIGHT; y++) {
                for (int x = 0; x < CELL_WIDTH; x++) {
                    writer.setArgb(x, row * CELL_HEIGHT + y, FRONT_BASE + row * 0x100 + y * CELL_WIDTH + x);
                    writer.setArgb(CELL_WIDTH + x, row * CELL_HEIGHT + y,
                            BACK_BASE + row * 0x100 + y * CELL_WIDTH + x);
                }
            }
        }
        return image;
    }

    private static int argb(Image image, int x, int y) {
        return image.getPixelReader().getArgb(x, y);
    }

    @Test
    void everyPoseGetsAFrameForEachFacing() {
        final List<List<Image>> frames = FxToolkitSupport.onFx(() -> CreatureFrames.slice(sheet(), POSES));

        assertEquals(POSES, frames.size());
        for (List<Image> row : frames) {
            assertEquals(Facing.values().length, row.size());
            for (Image frame : row) {
                assertEquals(CELL_WIDTH, (int) frame.getWidth());
                assertEquals(CELL_HEIGHT, (int) frame.getHeight());
            }
        }
    }

    @Test
    void theRightFacingFramesAreTheCellsAsDrawnAndTheLeftFacingOnesTheirMirror() {
        final List<List<Image>> frames = FxToolkitSupport.onFx(() -> CreatureFrames.slice(sheet(), POSES));
        final int row = 1;

        final Image front = frames.get(row).get(Facing.DOWN_RIGHT.ordinal());
        final Image back = frames.get(row).get(Facing.UP_RIGHT.ordinal());
        final Image frontLeft = frames.get(row).get(Facing.DOWN_LEFT.ordinal());
        final Image backLeft = frames.get(row).get(Facing.UP_LEFT.ordinal());

        for (int y = 0; y < CELL_HEIGHT; y++) {
            for (int x = 0; x < CELL_WIDTH; x++) {
                final int source = row * 0x100 + y * CELL_WIDTH + x;
                assertEquals(FRONT_BASE + source, argb(front, x, y));
                assertEquals(BACK_BASE + source, argb(back, x, y));
                assertEquals(FRONT_BASE + source, argb(frontLeft, CELL_WIDTH - 1 - x, y));
                assertEquals(BACK_BASE + source, argb(backLeft, CELL_WIDTH - 1 - x, y));
            }
        }
    }

    @Test
    void aSheetThatIsNotWholeCellsGivesNoFramesInsteadOfCutRaggedOnes() {
        final List<List<Image>> oddWidth = FxToolkitSupport.onFx(
                () -> CreatureFrames.slice(new WritableImage(CELL_WIDTH * CreatureSheet.COLUMNS + 1, 4), 2));
        final List<List<Image>> oddHeight = FxToolkitSupport.onFx(
                () -> CreatureFrames.slice(new WritableImage(CELL_WIDTH * CreatureSheet.COLUMNS, 5), 2));

        assertTrue(oddWidth.isEmpty());
        assertTrue(oddHeight.isEmpty());
    }
}
