package com.feuerschvenger.perlinsedge.infra.fx.graphics.helpers;

import com.feuerschvenger.perlinsedge.domain.entities.creatures.Creature;
import com.feuerschvenger.perlinsedge.domain.entities.enemies.Slime;
import com.feuerschvenger.perlinsedge.infra.fx.graphics.ShadowList;
import javafx.scene.canvas.GraphicsContext;
import javafx.scene.image.Image;

/**
 * The art of the slime, which is not a sheet of poses: it squashes, breathes and jumps from its own strip, so it draws
 * itself through {@link FxEnemyDrawingHelper}. It is registered for the slime species alone, and the creature factory
 * builds a {@link Slime} for that species, which is what makes the cast safe.
 */
final class SlimeArt implements CreatureArt {

    /** The one instance, since the art holds no state. */
    static final SlimeArt INSTANCE = new SlimeArt();

    /** Not instantiable from outside: the art holds no state. */
    private SlimeArt() {}

    /**
     * A slime has no single frame to pick ahead of drawing: its frame follows its jump while it is drawn.
     *
     * @param creature the slime
     * @param afloat   ignored
     * @return always null
     */
    @Override
    public Image frame(Creature creature, boolean afloat) {
        return null;
    }

    /** Draws the slime from its strip. */
    @Override
    public void draw(GraphicsContext gc, double screenX, double screenY, double zoom, Creature creature, Image frame,
                     double gameTime) {
        FxEnemyDrawingHelper.drawSlime(gc, screenX, screenY, zoom, (Slime) creature, gameTime);
    }

    /** Adds the shadow of the slime, which narrows and fades as it jumps. */
    @Override
    public void addShadow(ShadowList shadows, double screenX, double screenY, double zoom, Creature creature,
                          Image frame, double gameTime) {
        FxEnemyDrawingHelper.addSlimeShadow(shadows, screenX, screenY, zoom, (Slime) creature, gameTime);
    }
}
