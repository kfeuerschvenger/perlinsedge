package com.feuerschvenger.perlinsedge.infra.fx.graphics.helpers;

import com.feuerschvenger.perlinsedge.config.AppConfig;
import com.feuerschvenger.perlinsedge.infra.fx.graphics.ZoomSteps;
import javafx.scene.canvas.GraphicsContext;
import javafx.scene.image.Image;
import javafx.scene.paint.Color;

/**
 * Draws a projectile from the frame that matches the way it flies. The frame is centred on the point the projectile is
 * at, raised to the height an arrow flies at above the ground and placed on whole screen pixels like the sprites of the
 * creatures. A projectile whose art is missing is drawn as a small dot, so it stays visible.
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

    /** Not instantiable: the class only holds the drawing. */
    private FxProjectilePainter() {}

    /**
     * Draws a projectile.
     *
     * @param gc      the graphics context to draw on
     * @param screenX the screen X of the tile centre the projectile is over
     * @param screenY the screen Y of the top vertex of the tile the projectile is over, where creatures are anchored
     * @param zoom    the camera zoom
     * @param frame   the frame for the direction of flight, or null when the art is missing
     */
    public static void draw(GraphicsContext gc, double screenX, double screenY, double zoom, Image frame) {
        final double scale = ZoomSteps.integerArtScale(zoom);
        final double halfTileHeight = CONFIG.graphics().getTileHalfHeight() * zoom;
        final double centreY = screenY + halfTileHeight - FLIGHT_HEIGHT_ART_PIXELS * scale;
        if (frame == null) {
            final double size = FALLBACK_DOT_ART_PIXELS * scale;
            gc.setFill(FALLBACK_COLOR);
            gc.fillOval(screenX - size * HALF, centreY - size * HALF, size, size);
            return;
        }
        final double width = frame.getWidth() * scale;
        final double height = frame.getHeight() * scale;
        gc.drawImage(frame, PixelSnap.round(screenX - width * HALF), PixelSnap.round(centreY - height * HALF), width,
                height);
    }
}
