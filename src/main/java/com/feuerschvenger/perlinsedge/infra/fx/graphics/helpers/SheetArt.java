package com.feuerschvenger.perlinsedge.infra.fx.graphics.helpers;

import com.feuerschvenger.perlinsedge.config.AppConfig;
import com.feuerschvenger.perlinsedge.domain.entities.creatures.Creature;
import com.feuerschvenger.perlinsedge.infra.fx.graphics.ShadowList;
import com.feuerschvenger.perlinsedge.infra.fx.graphics.ZoomSteps;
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
 * frame itself. A creature whose sheet is missing is drawn as a circle in the colour of its species, so it stays
 * visible and clickable, and casts an oval.
 */
final class SheetArt implements CreatureArt {

    /** The configuration, read for the tile proportions. */
    private static final AppConfig CONFIG = AppConfig.getInstance();
    /** One half, to centre a frame on its tile. */
    private static final double HALF = 0.5;
    /** Diameter of the circle drawn for a creature without art, in pixels at zoom 1. */
    private static final double FALLBACK_SIZE = 30.0;
    /** Width of the oval shadow of the circle, as a share of its diameter. */
    private static final double FALLBACK_SHADOW_FRACTION = 0.8;
    /** The share of the shadow opacity the oval of the circle casts: all of it. */
    private static final double FALLBACK_SHADOW_OPACITY = 1.0;
    /** How wide the shadow of a sheet frame is relative to the frame: the whole width. */
    private static final double SILHOUETTE_WIDTH_FACTOR = 1.0;
    /** The share of the shadow opacity a sheet frame casts: all of it. */
    private static final double SILHOUETTE_FADE = 1.0;

    /** The sheet the creatures of the species are drawn from. */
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
        final var stride = CreatureSheet.strideOf(creature.getDistanceWalked());
        return SpriteManager.getInstance().getCreatureFrame(sheet.species(),
                sheet.row(creature.getAction(), stride, afloat), creature.getFacing());
    }

    /** Draws the frame with its bottom centre on the tile centre, or the circle when there is no frame. */
    @Override
    public void draw(GraphicsContext gc, double screenX, double screenY, double zoom, Creature creature, Image frame,
                     double gameTime) {
        if (frame == null) {
            drawFallback(gc, screenX, screenY, zoom);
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
                    size * FALLBACK_SHADOW_FRACTION / ZoomSteps.integerArtScale(zoom), FALLBACK_SHADOW_OPACITY);
            return;
        }
        final double halfTileHeight = CONFIG.graphics().getTileHalfHeight() * zoom;
        final var silhouette = SilhouetteSprites.of(frame);
        shadows.addSilhouette(screenX, screenY + halfTileHeight, silhouette, silhouette.height(),
                SILHOUETTE_WIDTH_FACTOR, SILHOUETTE_FADE);
    }

    /** Draws a creature without art as a circle in the colour of its species. */
    private void drawFallback(GraphicsContext gc, double screenX, double screenY, double zoom) {
        final double size = FALLBACK_SIZE * zoom;
        gc.setFill(FxColors.toFx(sheet.fallbackColor()));
        gc.setStroke(Color.BLACK);
        gc.setLineWidth(zoom);
        gc.fillOval(screenX - size * HALF, screenY - size * HALF, size, size);
        gc.strokeOval(screenX - size * HALF, screenY - size * HALF, size, size);
    }
}
