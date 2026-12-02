package com.feuerschvenger.perlinsedge.infra.fx.utils;

import com.feuerschvenger.perlinsedge.domain.entities.creatures.Facing;
import javafx.scene.image.Image;
import javafx.scene.image.PixelReader;
import javafx.scene.image.WritableImage;

import java.util.ArrayList;
import java.util.List;

/**
 * Cuts a creature sheet into the frame of every pose and facing. The sheet holds the creature from the front and from
 * behind; the frames that look to the left are the mirror of those, made once here so the drawing code never flips
 * anything, and so a shadow can be cast from the very image that is drawn.
 */
public final class CreatureFrames {

    /** Not instantiable: the class only holds the cutting rules. */
    private CreatureFrames() {}

    /**
     * Cuts a sheet into frames.
     *
     * @param sheet the sheet, {@link CreatureSheet#COLUMNS} columns by one row for each pose
     * @param poses how many rows of poses the sheet has
     * @return one list for each pose, holding one frame for each {@link Facing} in ordinal order, or an empty list
     *         when the sheet is not a whole number of cells in both directions
     */
    public static List<List<Image>> slice(Image sheet, int poses) {
        final int width = (int) sheet.getWidth();
        final int height = (int) sheet.getHeight();
        final PixelReader reader = sheet.getPixelReader();
        if (reader == null || poses <= 0 || width % CreatureSheet.COLUMNS != 0 || height % poses != 0) {
            return List.of();
        }
        final int cellWidth = width / CreatureSheet.COLUMNS;
        final int cellHeight = height / poses;
        final List<List<Image>> rows = new ArrayList<>(poses);
        for (int row = 0; row < poses; row++) {
            rows.add(facings(reader, row * cellHeight, cellWidth, cellHeight));
        }
        return List.copyOf(rows);
    }

    /** Cuts the front and the back of one row and lays out its four facings. */
    private static List<Image> facings(PixelReader reader, int top, int cellWidth, int cellHeight) {
        final Image front = new WritableImage(reader, 0, top, cellWidth, cellHeight);
        final Image back = new WritableImage(reader, cellWidth, top, cellWidth, cellHeight);
        final List<Image> frames = new ArrayList<>(Facing.values().length);
        for (Facing facing : Facing.values()) {
            final Image drawn = facing.facesAway() ? back : front;
            frames.add(facing.facesLeft() ? mirrored(drawn) : drawn);
        }
        return List.copyOf(frames);
    }

    /** Returns the image flipped from left to right. */
    private static Image mirrored(Image source) {
        final int width = (int) source.getWidth();
        final int height = (int) source.getHeight();
        final PixelReader reader = source.getPixelReader();
        final WritableImage flipped = new WritableImage(width, height);
        final var writer = flipped.getPixelWriter();
        for (int y = 0; y < height; y++) {
            for (int x = 0; x < width; x++) {
                writer.setArgb(width - 1 - x, y, reader.getArgb(x, y));
            }
        }
        return flipped;
    }
}
