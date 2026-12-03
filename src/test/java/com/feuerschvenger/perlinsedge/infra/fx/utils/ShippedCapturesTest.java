package com.feuerschvenger.perlinsedge.infra.fx.utils;

import com.feuerschvenger.perlinsedge.domain.world.model.MapType;
import com.feuerschvenger.perlinsedge.tools.CaptureJob;
import com.feuerschvenger.perlinsedge.ui.view.FxToolkitSupport;
import javafx.scene.image.Image;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** The captures that ship with the game, which the capture tool writes and the menus load. */
class ShippedCapturesTest {

    private static MenuCaptures load() {
        return FxToolkitSupport.onFx(MenuCaptures::new);
    }

    @ParameterizedTest
    @EnumSource(MapType.class)
    void theGameShipsAThumbnailForEveryMapType(MapType type) {
        final var thumbnail = load().thumbnail(type);

        assertTrue(thumbnail.isPresent(), "no thumbnail for " + type + ", run the capture tool");
        assertTrue(thumbnail.get().getWidth() > 0 && thumbnail.get().getHeight() > 0);
    }

    @Test
    void theGameShipsAtLeastTwoBackgroundsToRotateAndNoMoreThanAreLoaded() {
        final var count = load().backgrounds().size();

        assertTrue(count >= 2);
        assertTrue(count <= MenuCaptures.MAX_BACKGROUNDS);
    }

    /** The ARGB value of every pixel of an image, so two pictures are equal only when they look the same. */
    private static List<Integer> pixelsOf(Image image) {
        final var reader = image.getPixelReader();
        final var pixels = new ArrayList<Integer>();
        for (var y = 0; y < (int) image.getHeight(); y++) {
            for (var x = 0; x < (int) image.getWidth(); x++) {
                pixels.add(reader.getArgb(x, y));
            }
        }
        return pixels;
    }

    @Test
    void theThumbnailsAreDistinctPictures() {
        final var captures = load();
        final var pictures = new HashSet<List<Integer>>();

        for (var type : MapType.values()) {
            pictures.add(pixelsOf(captures.thumbnail(type).orElseThrow()));
        }

        assertEquals(MapType.values().length, pictures.size());
    }

    @Test
    void everyImageTheCaptureToolWritesIsOnTheClasspathWhereTheMenusLoadIt() {
        for (var job : CaptureJob.menuSet()) {
            assertNotNull(MenuCaptures.class.getResource(AssetPaths.CAPTURES + job.file()),
                    "missing capture " + job.file() + ", run the capture tool");
        }
    }
}
