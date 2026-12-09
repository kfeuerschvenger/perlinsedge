package com.feuerschvenger.perlinsedge.ui.view;

import javafx.beans.binding.Bindings;
import javafx.beans.binding.DoubleBinding;
import javafx.beans.value.ObservableValue;
import javafx.geometry.Bounds;
import javafx.scene.control.Button;
import javafx.scene.image.Image;
import javafx.scene.image.ImageView;
import javafx.scene.shape.Rectangle;

/**
 * The capture of a map shown on its card: scaled to the room the card has, keeping its ratio, with rounded corners like
 * the card around it.
 */
final class CaptureThumbnail extends ImageView {

    /** The radius of the corners of the thumbnail, a little below the radius of the card so the two nest. */
    private static final double CORNER_RADIUS = 6;
    /** The room kept on each side of the thumbnail inside the card. */
    private static final double SIDE_INSET = 10;
    /** The height of the card kept for the name under the thumbnail and the padding around the card. */
    private static final double TEXT_ALLOWANCE = 60;
    /** The smallest size the thumbnail is fitted to, because a fit of zero means no limit to an image view. */
    private static final double MIN_FIT = 1;
    /** The diameter of a corner, which is twice its radius. */
    private static final double CORNER_DIAMETER = 2 * CORNER_RADIUS;
    /** The number of sides of the card the inset is kept on. */
    private static final int SIDES = 2;

    /** The rounded outline the thumbnail is cut to. */
    private final Rectangle outline = new Rectangle();

    /**
     * Creates the thumbnail of a card and ties its size to the size of the card.
     *
     * @param image the capture
     * @param card  the card the thumbnail is shown on
     */
    CaptureThumbnail(Image image, Button card) {
        super(image);
        setPreserveRatio(true);
        setSmooth(true);
        outline.setArcWidth(CORNER_DIAMETER);
        outline.setArcHeight(CORNER_DIAMETER);
        setClip(outline);
        fitWidthProperty().bind(room(card.widthProperty(), SIDE_INSET * SIDES));
        fitHeightProperty().bind(room(card.heightProperty(), TEXT_ALLOWANCE));
        fitOutline(getLayoutBounds());
        layoutBoundsProperty().addListener((ObservableValue<? extends Bounds> _, Bounds _, Bounds bounds) ->
                fitOutline(bounds));
    }

    /** Sizes the rounded outline to the bounds of the thumbnail. */
    private void fitOutline(Bounds bounds) {
        outline.setWidth(bounds.getWidth());
        outline.setHeight(bounds.getHeight());
    }

    /** The span of the card that is left for the thumbnail once the margin is taken off. */
    private static DoubleBinding room(ObservableValue<? extends Number> span, double margin) {
        return Bindings.createDoubleBinding(
                () -> Math.max(MIN_FIT, span.getValue().doubleValue() - margin), span);
    }
}
