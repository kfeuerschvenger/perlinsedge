package com.feuerschvenger.perlinsedge.infra.fx.graphics.helpers;

import javafx.scene.canvas.GraphicsContext;

/**
 * Something queued for drawing that knows how to draw itself, so the drawer calls it without asking what kind of thing
 * it is, and a new kind of such thing needs no new branch there.
 */
public interface SelfDrawing {

    /**
     * Draws the thing.
     *
     * @param gc      the graphics context to draw on
     * @param screenX the screen X the thing was queued at
     * @param screenY the screen Y the thing was queued at
     * @param zoom    the camera zoom
     */
    void draw(GraphicsContext gc, double screenX, double screenY, double zoom);
}
