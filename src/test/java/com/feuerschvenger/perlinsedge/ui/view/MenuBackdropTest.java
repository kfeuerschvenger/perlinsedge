package com.feuerschvenger.perlinsedge.ui.view;

import javafx.animation.SequentialTransition;
import javafx.event.ActionEvent;
import javafx.scene.Scene;
import javafx.scene.image.Image;
import javafx.scene.image.ImageView;
import javafx.scene.image.WritableImage;
import javafx.scene.layout.StackPane;
import javafx.util.Duration;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Supplier;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

class MenuBackdropTest {

    private static final double WIDTH = 400;
    private static final double HEIGHT = 300;

    /** A hold so long that the rotation never moves on by itself while a test runs. */
    private static final Duration LONG_HOLD = Duration.hours(1);

    /** The fade of the backdrops that are built by hand. */
    private static final Duration SHORT_FADE = Duration.millis(20);

    /** The backdrops this test put on a scene, whose rotation is stopped when the test ends. */
    private final List<MenuBackdrop> shown = new ArrayList<>();

    @AfterEach
    void stopEveryRotation() {
        onFx(() -> {
            shown.forEach(backdrop -> {
                final var rotation = backdrop.rotation();
                if (rotation != null) {
                    rotation.stop();
                }
            });
            return null;
        });
        shown.clear();
    }

    private static <T> T onFx(Supplier<T> supplier) {
        return FxToolkitSupport.onFx(supplier::get);
    }

    private static List<Image> pictures(int count) {
        return onFx(() -> {
            final var list = new ArrayList<Image>();
            for (var index = 0; index < count; index++) {
                list.add(new WritableImage(80, 60));
            }
            return list;
        });
    }

    /** Puts the backdrop on a scene of its own, as the root pane of the game does. */
    private StackPane show(MenuBackdrop backdrop) {
        shown.add(backdrop);
        return onFx(() -> {
            final var root = new StackPane(backdrop);
            new Scene(root);
            root.resize(WIDTH, HEIGHT);
            root.applyCss();
            root.layout();
            return root;
        });
    }

    private static List<ImageView> views(MenuBackdrop backdrop) {
        return backdrop.getChildren().stream().filter(ImageView.class::isInstance).map(ImageView.class::cast)
                .toList();
    }

    @Test
    void withNoImageItShowsNothingAndDoesNotRotate() {
        final var backdrop = onFx(() -> new MenuBackdrop(List.of()));
        show(backdrop);

        assertEquals(0, backdrop.imageCount());
        assertNull(backdrop.shownImage());
        assertNull(backdrop.showNext());
        assertFalse(backdrop.isRotating());
    }

    @Test
    void withOneImageItShowsItStillAndDoesNotRotate() {
        final var images = pictures(1);
        final var backdrop = onFx(() -> new MenuBackdrop(images));
        show(backdrop);

        assertSame(images.getFirst(), backdrop.shownImage());
        assertFalse(backdrop.isRotating());
        assertSame(images.getFirst(), backdrop.showNext());
    }

    @Test
    void theRotationRunsWhileTheBackdropIsOnASceneAndStopsWhenItLeaves() {
        final var images = pictures(3);
        final var backdrop = onFx(() -> new MenuBackdrop(images));
        assertFalse(backdrop.isRotating(), "nothing runs before the backdrop is shown");

        final var root = show(backdrop);
        assertTrue(backdrop.isRotating());

        onFx(() -> {
            root.getChildren().clear();
            return null;
        });
        assertFalse(backdrop.isRotating());
    }

    @Test
    void showingTheNextImageWrapsAroundTheList() {
        final var images = pictures(3);
        final var backdrop = onFx(() -> new MenuBackdrop(images));

        assertSame(images.get(0), backdrop.shownImage());
        assertSame(images.get(1), onFx(backdrop::showNext));
        assertSame(images.get(2), onFx(backdrop::showNext));
        assertSame(images.get(0), onFx(backdrop::showNext));
    }

    @Test
    void theImageBelowIsTheOneThatComesNext() {
        final var images = pictures(3);
        final var backdrop = onFx(() -> new MenuBackdrop(images));

        final var below = views(backdrop).getFirst();
        assertSame(images.get(1), below.getImage());
        onFx(backdrop::showNext);
        assertSame(images.get(2), below.getImage());
    }

    @Test
    void theEndOfTheFadeOfTheRotationBringsTheNextImageToTheFront() {
        final var images = pictures(2);
        final var backdrop = onFx(() -> new MenuBackdrop(images, LONG_HOLD, SHORT_FADE));
        show(backdrop);

        final var loop = assertInstanceOf(SequentialTransition.class, backdrop.rotation());
        final var fade = loop.getChildren().getLast();
        onFx(() -> {
            fade.getOnFinished().handle(new ActionEvent());
            return null;
        });

        assertSame(images.get(1), backdrop.shownImage());
    }

    @Test
    void everyImageCoversTheWholeNodeAndIsCentred() {
        final var images = pictures(2);
        final var backdrop = onFx(() -> new MenuBackdrop(images));
        show(backdrop);

        for (var view : views(backdrop)) {
            // The images are 4:3 and the node is 4:3, so the cover is exact
            assertEquals(WIDTH, view.getFitWidth(), 1e-6);
            assertEquals(HEIGHT, view.getFitHeight(), 1e-6);
            assertEquals(0, view.getLayoutX(), 1e-6);
            assertEquals(0, view.getLayoutY(), 1e-6);
        }
    }

    @Test
    void anImageWiderThanTheNodeOverflowsOnTheSidesInsteadOfLeavingGaps() {
        final var wide = onFx(() -> List.<Image>of(new WritableImage(160, 60)));
        final var backdrop = onFx(() -> new MenuBackdrop(wide));
        show(backdrop);

        final var view = views(backdrop).getLast();
        assertEquals(HEIGHT, view.getFitHeight(), 1e-6);
        assertTrue(view.getFitWidth() > WIDTH);
        assertTrue(view.getLayoutX() < 0);
    }

    @Test
    void theDimLayerSitsOnTopSoThePanelStaysReadable() {
        final var images = pictures(2);
        final var backdrop = onFx(() -> new MenuBackdrop(images));

        final var top = backdrop.getChildren().getLast();
        assertTrue(top.getStyleClass().contains(UiTheme.MENU_DIM));
    }
}
