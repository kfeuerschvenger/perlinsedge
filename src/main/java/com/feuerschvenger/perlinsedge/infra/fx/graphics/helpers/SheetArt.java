package com.feuerschvenger.perlinsedge.infra.fx.graphics.helpers;

import com.feuerschvenger.perlinsedge.config.AppConfig;
import com.feuerschvenger.perlinsedge.domain.entities.creatures.Creature;
import com.feuerschvenger.perlinsedge.infra.fx.graphics.ShadowList;
import com.feuerschvenger.perlinsedge.infra.fx.graphics.ZoomSteps;
import com.feuerschvenger.perlinsedge.infra.fx.utils.CreaturePose;
import com.feuerschvenger.perlinsedge.infra.fx.utils.CreatureSheet;
import com.feuerschvenger.perlinsedge.infra.fx.utils.FxColors;
import com.feuerschvenger.perlinsedge.infra.fx.utils.SilhouetteSprites;
import com.feuerschvenger.perlinsedge.infra.fx.utils.SpriteManager;
import javafx.scene.canvas.GraphicsContext;
import javafx.scene.image.Image;
import javafx.scene.paint.Color;

/**
 * The art of a creature drawn from a {@link CreatureSheet}: the frame follows what the creature is doing and the way it
 * faces, it stands on the centre of its tile on whole screen pixels like the player, and its shadow is cast from the
 * frame itself. A creature whose sheet is missing is drawn as a circle in its own colour, so it stays visible and
 * clickable, and casts an oval.
 */
final class SheetArt implements CreatureArt {

    private static final AppConfig CONFIG = AppConfig.getInstance();
    private static final double HALF = 0.5;
    /** Diameter of the circle drawn for a creature without art, in pixels at zoom 1. */
    private static final double FALLBACK_SIZE = 30.0;
    /** Width of the oval shadow of the circle, as a share of its diameter. */
    private static final double FALLBACK_SHADOW_FRACTION = 0.8;

    private final CreatureSheet sheet;

    /**
     * Creates the art of a sheet.
     *
     * @param sheet the sheet the creatures of its species are drawn from
     */
    SheetArt(CreatureSheet sheet) {
        this.sheet = sheet;
    }

    /**
     * Picks the frame of the creature's pose and facing from the sheet.
     *
     * @param creature the creature
     * @param afloat   whether it stands on a water tile
     * @return the frame, or null when the sheet is missing
     */
    @Override
    public Image frame(Creature creature, boolean afloat) {
        return SpriteManager.getInstance().getCreatureFrame(sheet.species(),
                sheet.row(CreaturePose.of(creature, afloat)), creature.getFacing());
    }

    /** Draws the frame with its bottom centre on the tile centre, or the circle when there is no frame. */
    @Override
    public void draw(GraphicsContext gc, double screenX, double screenY, double zoom, Creature creature, Image frame,
                     double gameTime) {
        if (frame == null) {
            drawFallback(gc, screenX, screenY, zoom, creature);
            return;
        }
        final double scale = ZoomSteps.integerArtScale(zoom);
        final double width = frame.getWidth() * scale;
        final double height = frame.getHeight() * scale;
        final double halfTileHeight = CONFIG.graphics().getTileHalfHeight() * zoom;
        gc.drawImage(frame, PixelSnap.round(screenX - width * HALF),
                PixelSnap.round(screenY - height + halfTileHeight), width, height);
    }

    /** Adds the shadow cast from the frame, standing where its feet do, or the oval of the circle. */
    @Override
    public void addShadow(ShadowList shadows, double screenX, double screenY, double zoom, Creature creature,
                          Image frame, double gameTime) {
        if (frame == null) {
            final double size = FALLBACK_SIZE * zoom;
            shadows.add(screenX, screenY + size * HALF,
                    size * FALLBACK_SHADOW_FRACTION / ZoomSteps.integerArtScale(zoom), 1.0);
            return;
        }
        final double halfTileHeight = CONFIG.graphics().getTileHalfHeight() * zoom;
        final var silhouette = SilhouetteSprites.of(frame);
        shadows.addSilhouette(screenX, screenY + halfTileHeight, silhouette, silhouette.height(), 1.0, 1.0);
    }

    /** Draws a creature without art as a circle in its colour. */
    private static void drawFallback(GraphicsContext gc, double screenX, double screenY, double zoom,
                                     Creature creature) {
        final double size = FALLBACK_SIZE * zoom;
        gc.setFill(FxColors.toFx(creature.getColor()));
        gc.setStroke(Color.BLACK);
        gc.setLineWidth(zoom);
        gc.fillOval(screenX - size * HALF, screenY - size * HALF, size, size);
        gc.strokeOval(screenX - size * HALF, screenY - size * HALF, size, size);
    }
}
