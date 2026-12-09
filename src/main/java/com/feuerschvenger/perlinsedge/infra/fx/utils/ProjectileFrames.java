package com.feuerschvenger.perlinsedge.infra.fx.utils;

import javafx.scene.image.Image;
import javafx.scene.image.WritableImage;

import java.util.ArrayList;
import java.util.List;

/**
 * Cuts the strip of an arrow into one frame for each direction and picks the frame that matches the way a shot flies.
 * The frames are drawn one by one, not turned, so each direction keeps clean pixels. They run clockwise on the screen
 * from the right: right, down right, down, down left, left, up left, up and up right.
 */
public final class ProjectileFrames {

    /** How many directions the strip holds a frame for. */
    public static final int DIRECTIONS = 8;
    /** The width and height of a frame, in art pixels. */
    public static final int CELL = 16;

    /** The angle between two neighbouring directions, in radians. */
    private static final double SECTOR = Math.TAU / DIRECTIONS;

    /** Not instantiable: the class only holds the cutting and picking rules. */
    private ProjectileFrames() {}

    /**
     * Cuts a strip into frames.
     *
     * @param strip the strip, {@link #DIRECTIONS} frames of {@link #CELL} by {@link #CELL} pixels side by side
     * @return the frames in order, or an empty list when the strip is not exactly that size
     */
    public static List<Image> slice(Image strip) {
        final var reader = strip.getPixelReader();
        if (reader == null || (int) strip.getWidth() != CELL * DIRECTIONS || (int) strip.getHeight() != CELL) {
            return List.of();
        }
        final var frames = new ArrayList<Image>(DIRECTIONS);
        for (var direction = 0; direction < DIRECTIONS; direction++) {
            frames.add(new WritableImage(reader, direction * CELL, 0, CELL, CELL));
        }
        return List.copyOf(frames);
    }

    /**
     * Picks the frame for the way a shot flies, as it looks on the screen. The isometric view turns the map, so a
     * direction in tile space is stretched to the shape of a tile before it is measured.
     *
     * @param directionX    the X component of the direction in tile space
     * @param directionY    the Y component of the direction in tile space
     * @param halfTileWidth half the width of a tile on the screen
     * @param halfTileHeight half the height of a tile on the screen
     * @return the index of the frame, 0 for right and then clockwise
     */
    public static int frameOf(double directionX, double directionY, double halfTileWidth, double halfTileHeight) {
        final double screenX = (directionX - directionY) * halfTileWidth;
        final double screenY = (directionX + directionY) * halfTileHeight;
        return Math.floorMod(Math.round(Math.atan2(screenY, screenX) / SECTOR), DIRECTIONS);
    }
}
