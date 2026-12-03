package com.feuerschvenger.perlinsedge.tools;

import com.feuerschvenger.perlinsedge.domain.world.model.MapType;
import com.feuerschvenger.perlinsedge.domain.world.time.DayCycleSettings;

import java.util.Objects;

/**
 * What one capture shows and how large it is: the world of a map type and a seed, seen from the centre
 * {@link CameraFraming} picks, at a zoom and a time of day.
 *
 * @param type       the map type of the world
 * @param seed       the seed of the world
 * @param width      the width in pixels of the view that is rendered
 * @param height     the height in pixels of the view that is rendered
 * @param zoom       the camera zoom
 * @param clockHours the time of day on the 24 hour clock, for example 10.5 for half past ten
 * @param downscale  how many rendered pixels make one pixel of the written image, 1 keeps the render as it is
 */
public record CaptureSpec(MapType type, long seed, int width, int height, double zoom, double clockHours,
                          int downscale) {

    /** The width of a capture in pixels when none is asked for, which is the default window of the game. */
    public static final int DEFAULT_WIDTH = 1024;

    /** The height of a capture in pixels when none is asked for, which is the default window of the game. */
    public static final int DEFAULT_HEIGHT = 768;

    /** The zoom of a capture when none is asked for. */
    public static final double DEFAULT_ZOOM = 1.0;

    /** The time of day of a capture when none is asked for: the morning, when the shadows are long and soft. */
    public static final double DEFAULT_CLOCK_HOURS = 10.0;

    /** The downscale of a capture when none is asked for. */
    public static final int DEFAULT_DOWNSCALE = 1;

    /** The largest zoom of a capture, far past anything the camera of the game allows. */
    public static final double MAX_ZOOM = 16.0;

    /** Checks that the type is set and that every size, the zoom and the time of day are in range. */
    public CaptureSpec {
        Objects.requireNonNull(type, "type");
        if (!(zoom > 0 && zoom <= MAX_ZOOM)) {
            throw new IllegalArgumentException("The zoom must be above 0 and at most " + MAX_ZOOM + ": " + zoom);
        }
        if (width < 1 || height < 1) {
            throw new IllegalArgumentException("The view must be at least 1x1: " + width + "x" + height);
        }
        if (downscale < 1 || width % downscale != 0 || height % downscale != 0) {
            throw new IllegalArgumentException("The downscale " + downscale + " must be at least 1 and divide the "
                    + "view " + width + "x" + height);
        }
        if (!(clockHours >= 0 && clockHours < DayCycleSettings.HOURS_PER_DAY)) {
            throw new IllegalArgumentException("The time of day must be from 0 up to but excluding 24: "
                    + clockHours);
        }
    }

    /**
     * Describes a capture of a world at the default size, zoom and time of day.
     *
     * @param type the map type
     * @param seed the seed
     * @return the capture
     */
    public static CaptureSpec of(MapType type, long seed) {
        return new CaptureSpec(type, seed, DEFAULT_WIDTH, DEFAULT_HEIGHT, DEFAULT_ZOOM, DEFAULT_CLOCK_HOURS,
                DEFAULT_DOWNSCALE);
    }

    /**
     * Gives the same capture at another size.
     *
     * @param newWidth     the width of the rendered view
     * @param newHeight    the height of the rendered view
     * @param newDownscale how many rendered pixels make one written pixel
     * @return the resized capture
     */
    public CaptureSpec sized(int newWidth, int newHeight, int newDownscale) {
        return new CaptureSpec(type, seed, newWidth, newHeight, zoom, clockHours, newDownscale);
    }

    /** @return the width in pixels of the image that is written */
    public int outputWidth() {
        return width / downscale;
    }

    /** @return the height in pixels of the image that is written */
    public int outputHeight() {
        return height / downscale;
    }
}
