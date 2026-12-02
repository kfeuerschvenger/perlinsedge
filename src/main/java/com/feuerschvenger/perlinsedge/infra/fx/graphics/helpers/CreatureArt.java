package com.feuerschvenger.perlinsedge.infra.fx.graphics.helpers;

import com.feuerschvenger.perlinsedge.domain.entities.creatures.Creature;
import com.feuerschvenger.perlinsedge.infra.fx.graphics.ShadowList;
import javafx.scene.canvas.GraphicsContext;
import javafx.scene.image.Image;

/**
 * How one kind of creature is drawn and shadowed. The renderer asks the art of a species for the frame, draws it, and
 * casts its shadow, and never looks at which species it holds, so a new way of drawing is a new implementation and not
 * a new branch.
 */
public interface CreatureArt {

    /**
     * Picks the image that shows a creature as it is now.
     *
     * @param creature the creature
     * @param afloat   whether it stands on a water tile
     * @return the frame, or null when this art draws from its own strip, or has no art for the creature
     */
    Image frame(Creature creature, boolean afloat);

    /**
     * Draws a creature.
     *
     * @param gc       the graphics context to draw on
     * @param screenX  screen X of the tile top vertex the creature stands on
     * @param screenY  screen Y of the tile top vertex the creature stands on
     * @param zoom     the current zoom factor
     * @param creature the creature
     * @param frame    the frame {@link #frame} gave for it this frame
     * @param gameTime the game clock in seconds
     */
    void draw(GraphicsContext gc, double screenX, double screenY, double zoom, Creature creature, Image frame,
              double gameTime);

    /**
     * Adds the ground shadow of a creature to the shadow pass.
     *
     * @param shadows  the shadows of the frame
     * @param screenX  screen X of the tile top vertex the creature stands on
     * @param screenY  screen Y of the tile top vertex the creature stands on
     * @param zoom     the current zoom factor
     * @param creature the creature
     * @param frame    the frame {@link #frame} gave for it this frame
     * @param gameTime the game clock in seconds
     */
    void addShadow(ShadowList shadows, double screenX, double screenY, double zoom, Creature creature, Image frame,
                   double gameTime);
}
