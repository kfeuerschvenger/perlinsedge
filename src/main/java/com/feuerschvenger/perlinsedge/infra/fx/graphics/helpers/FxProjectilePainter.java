package com.feuerschvenger.perlinsedge.infra.fx.graphics.helpers;

import com.feuerschvenger.perlinsedge.config.AppConfig;
import com.feuerschvenger.perlinsedge.infra.fx.graphics.ZoomSteps;
import javafx.scene.canvas.GraphicsContext;
import javafx.scene.image.Image;
import javafx.scene.paint.Color;

/**
 * Gives the art a projectile is drawn with. The art of a projectile is the frame that matches the way it flies, centred
 * on the point the projectile is at, raised to the height an arrow flies at above the ground and placed on whole screen
 * pixels like the sprites of the creatures. A projectile whose frame is missing gets the art of a small dot instead, so
 * it stays visible and no caller meets a missing frame.
 */
public final class FxProjectilePainter {

    /** The configuration, read for the tile proportions. */
    private static final AppConfig CONFIG = AppConfig.getInstance();
    /** How high above the ground an arrow flies, in art pixels: about the chest of the player. */
    private static final double FLIGHT_HEIGHT_ART_PIXELS = 10.0;
    /** One half, to centre a frame. */
    private static final double HALF = 0.5;
    /** The diameter of the dot drawn for a projectile without art, in art pixels. */
    private static final double FALLBACK_DOT_ART_PIXELS = 3.0;
    /** The colour of the dot drawn for a projectile without art, a wood brown that no frame of the arrow uses. */
    private static final Color FALLBACK_COLOR = Color.rgb(0xa0, 0x64, 0x3f);
    /** The art of a projectile without a frame, which holds no state and so is shared. */
    private static final SelfDrawing DOT = new Dot();

    /** Not instantiable: the class only holds the art. */
    private FxProjectilePainter() {}

    /**
     * Gives the art that draws a projectile from a frame.
     *
     * @param frame the frame for the direction of flight
     * @return the art, which draws the frame
     */
    public static SelfDrawing framed(Image frame) {
        return new Framed(frame);
    }

    /**
     * Gives the art of a projectile without a frame: a small dot.
     *
     * @return the art, which draws the dot
     */
    public static SelfDrawing dot() {
        return DOT;
    }

    /** Gives the screen Y of the centre of a projectile over the tile whose top vertex is at a screen Y. */
    private static double centreY(double screenY, double zoom) {
        final var halfTileHeight = CONFIG.graphics().getTileHalfHeight() * zoom;
        return screenY + halfTileHeight - FLIGHT_HEIGHT_ART_PIXELS * ZoomSteps.integerArtScale(zoom);
    }

    /**
     * Draws the frame of the direction of flight.
     *
     * @param frame the frame for the direction of flight
     */
    private record Framed(Image frame) implements SelfDrawing {

        /** Draws the frame centred on the point of the projectile. */
        @Override
        public void draw(GraphicsContext gc, double screenX, double screenY, double zoom) {
            final var scale = ZoomSteps.integerArtScale(zoom);
            final var width = frame.getWidth() * scale;
            final var height = frame.getHeight() * scale;
            gc.drawImage(frame, PixelSnap.round(screenX - width * HALF),
                    PixelSnap.round(centreY(screenY, zoom) - height * HALF), width, height);
        }
    }

    /** Draws a small dot where the frame would be. */
    private static final class Dot implements SelfDrawing {

        /** Draws the dot centred on the point of the projectile. */
        @Override
        public void draw(GraphicsContext gc, double screenX, double screenY, double zoom) {
            final var size = FALLBACK_DOT_ART_PIXELS * ZoomSteps.integerArtScale(zoom);
            gc.setFill(FALLBACK_COLOR);
            gc.fillOval(screenX - size * HALF, centreY(screenY, zoom) - size * HALF, size, size);
        }
    }
}
