package com.feuerschvenger.perlinsedge.ui.view;

import javafx.animation.Animation;
import javafx.animation.FadeTransition;
import javafx.animation.PauseTransition;
import javafx.animation.SequentialTransition;
import javafx.beans.value.ObservableValue;
import javafx.scene.Scene;
import javafx.scene.image.Image;
import javafx.scene.image.ImageView;
import javafx.scene.layout.Region;
import javafx.scene.layout.StackPane;
import javafx.scene.shape.Rectangle;
import javafx.util.Duration;

import java.util.List;

/**
 * The world views behind the main menu: captures of the game that rotate with a soft crossfade, covering the window
 * and dimmed so the panel above them stays readable. The rotation runs only while the node is on a scene. With no image
 * it shows nothing and the plain background of the window stays visible, and with one image it shows it still.
 */
public final class MenuBackdrop extends StackPane {

    /** How long a capture stays before the next one fades in. */
    private static final Duration HOLD = Duration.seconds(8);
    /** How long the crossfade between two captures lasts. */
    private static final Duration FADE = Duration.seconds(1.5);
    /** The opacity of an image that is fully shown. */
    private static final double OPAQUE = 1.0;
    /** The opacity of an image that is gone. */
    private static final double GONE = 0.0;
    /** The divisor that turns a free span into the offset that centres an image. */
    private static final double CENTER_DIVISOR = 2;

    /** The captures in the order they rotate. */
    private final List<Image> images;
    /** The capture on show, which fades out to uncover the one below it. */
    private final ImageView front = new ImageView();
    /** The capture below the front one, which the front one uncovers. */
    private final ImageView back = new ImageView();
    /** The edge of the node, which keeps a capture that overflows it from drawing outside. */
    private final Rectangle edge = new Rectangle();
    /** The rotation, or null when there are fewer than two captures to rotate. */
    private final Animation rotation;
    /** The position in the list of the capture on the front. */
    private int shown;

    /**
     * Creates a backdrop that rotates the given captures with the default pace.
     *
     * @param images the captures, in the order they rotate, which may be empty
     */
    public MenuBackdrop(List<Image> images) {
        this(images, HOLD, FADE);
    }

    /**
     * Creates a backdrop with its own pace.
     *
     * @param images the captures, in the order they rotate, which may be empty
     * @param hold   how long a capture stays before the next one fades in
     * @param fade   how long the crossfade lasts
     */
    public MenuBackdrop(List<Image> images, Duration hold, Duration fade) {
        this.images = List.copyOf(images);
        setMouseTransparent(true);
        setClip(edge);
        for (var view : List.of(back, front)) {
            view.setSmooth(true);
            view.setManaged(false);
            getChildren().add(view);
        }
        final var dim = new Region();
        dim.getStyleClass().add(UiTheme.MENU_DIM);
        getChildren().add(dim);
        showFrom(0);
        rotation = this.images.size() > 1 ? createRotation(hold, fade) : null;
        sceneProperty().addListener((ObservableValue<? extends Scene> _, Scene _, Scene scene) ->
                setRunning(scene != null));
    }

    /**
     * Tells how many captures the backdrop rotates.
     *
     * @return the number of captures
     */
    public int imageCount() {
        return images.size();
    }

    /**
     * Tells whether the rotation is running, which it does while the backdrop is on a scene and has two captures or
     * more.
     *
     * @return true while the captures rotate
     */
    public boolean isRotating() {
        return rotation != null && rotation.getStatus() == Animation.Status.RUNNING;
    }

    /**
     * Puts the next capture on the front, as the end of a crossfade does.
     *
     * @return the capture now on the front, or null when there are none
     */
    Image showNext() {
        if (images.isEmpty()) {
            return null;
        }
        showFrom((shown + 1) % images.size());
        return front.getImage();
    }

    /** @return the rotation, or null when there are fewer than two captures to rotate */
    Animation rotation() {
        return rotation;
    }

    /** @return the capture on the front, or null when there are none */
    Image shownImage() {
        return front.getImage();
    }

    /** Puts the capture at a position on the front and the one after it below, and makes the front opaque. */
    private void showFrom(int position) {
        shown = position;
        front.setOpacity(OPAQUE);
        if (images.isEmpty()) {
            return;
        }
        front.setImage(images.get(position));
        back.setImage(images.get((position + 1) % images.size()));
        requestLayout();
    }

    /** Builds the loop of a pause and a fade that uncovers the next capture. */
    private Animation createRotation(Duration hold, Duration fade) {
        final var fadeOut = new FadeTransition(fade, front);
        fadeOut.setFromValue(OPAQUE);
        fadeOut.setToValue(GONE);
        fadeOut.setOnFinished(_ -> showNext());
        final var loop = new SequentialTransition(new PauseTransition(hold), fadeOut);
        loop.setCycleCount(Animation.INDEFINITE);
        return loop;
    }

    /** Starts or stops the rotation. */
    private void setRunning(boolean running) {
        if (rotation == null) {
            return;
        }
        if (running) {
            rotation.play();
        } else {
            rotation.stop();
            showFrom(shown);
        }
    }

    /** Scales each capture to cover the node, centred, and sizes the dim layer and the edge. */
    @Override
    protected void layoutChildren() {
        final var width = getWidth();
        final var height = getHeight();
        edge.setWidth(width);
        edge.setHeight(height);
        for (var view : List.of(back, front)) {
            cover(view, width, height);
        }
        super.layoutChildren();
    }

    /** Fits an image view to the smallest size that covers the node with the ratio of its image kept. */
    private static void cover(ImageView view, double width, double height) {
        final var image = view.getImage();
        if (image == null) {
            return;
        }
        final var scale = Math.max(width / image.getWidth(), height / image.getHeight());
        final var fitWidth = image.getWidth() * scale;
        final var fitHeight = image.getHeight() * scale;
        view.setFitWidth(fitWidth);
        view.setFitHeight(fitHeight);
        view.relocate((width - fitWidth) / CENTER_DIVISOR, (height - fitHeight) / CENTER_DIVISOR);
    }
}
