package com.feuerschvenger.perlinsedge.infra.fx.graphics.helpers;

import com.feuerschvenger.perlinsedge.domain.entities.creatures.Creature;
import com.feuerschvenger.perlinsedge.infra.fx.graphics.ShadowList;
import javafx.scene.canvas.GraphicsContext;
import javafx.scene.image.Image;

/**
 * The art of the slime, which is not a sheet of poses: it squashes, breathes and jumps from its own strip, so it draws
 * itself through {@link FxEnemyDrawingHelper}. It reads the jump, the breath and the windup of the creature through the
 * body of the creature, so it needs no knowledge of the class behind the species.
 */
final class SlimeArt implements CreatureArt {

    /** The one instance, since the art holds no state. */
    public static final SlimeArt INSTANCE = new SlimeArt();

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
        FxEnemyDrawingHelper.drawSlime(gc, screenX, screenY, zoom, creature, gameTime);
    }

    /** Adds the shadow of the slime, which narrows and fades as it jumps. */
    @Override
    public void addShadow(ShadowList shadows, double screenX, double screenY, double zoom, Creature creature,
                          Image frame, double gameTime) {
        FxEnemyDrawingHelper.addSlimeShadow(shadows, screenX, screenY, zoom, creature, gameTime);
    }
}
