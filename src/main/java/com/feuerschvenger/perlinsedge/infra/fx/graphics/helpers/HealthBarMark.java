package com.feuerschvenger.perlinsedge.infra.fx.graphics.helpers;

import com.feuerschvenger.perlinsedge.infra.fx.graphics.ZoomSteps;
import javafx.scene.canvas.GraphicsContext;

/**
 * The health bar of a building, queued for drawing over it.
 *
 * @param centerX  screen X of the middle of the bar
 * @param topY     screen Y of the top of the building, which the bar floats above
 * @param fraction the share of the health left, from 0 to 1
 */
public record HealthBarMark(double centerX, double topY, double fraction) implements SelfDrawing {

    /** Draws the bar where the mark says, which ignores the queued position. */
    @Override
    public void draw(GraphicsContext gc, double screenX, double screenY, double zoom) {
        FxBuildingHealthBar.draw(gc, this, ZoomSteps.integerArtScale(zoom));
    }
}
