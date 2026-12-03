package com.feuerschvenger.perlinsedge.infra.fx.utils;

import com.feuerschvenger.perlinsedge.domain.world.model.MapType;
import com.feuerschvenger.perlinsedge.ui.view.FxToolkitSupport;
import org.junit.jupiter.api.Test;

import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.UncheckedIOException;
import java.util.function.Function;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class MenuCapturesTest {

    /** A valid one pixel PNG, which stands for any capture file. */
    private static final byte[] PNG = onePixelPng();

    /** Opens a valid image for every capture. */
    private static final Function<String, InputStream> EVERYTHING = _ -> new ByteArrayInputStream(PNG);

    private static byte[] onePixelPng() {
        try (var out = new ByteArrayOutputStream()) {
            ImageIO.write(new BufferedImage(1, 1, BufferedImage.TYPE_INT_ARGB), "png", out);
            return out.toByteArray();
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }

    private static MenuCaptures load(Function<String, InputStream> opener) {
        return FxToolkitSupport.onFx(() -> new MenuCaptures(opener));
    }

    @Test
    void everyMapTypeGetsItsThumbnailAndTheBackgroundsAreLoadedUpToTheLimit() {
        final var captures = load(EVERYTHING);

        for (var type : MapType.values()) {
            assertTrue(captures.thumbnail(type).isPresent());
        }
        assertEquals(MenuCaptures.MAX_BACKGROUNDS, captures.backgrounds().size());
    }

    @Test
    void withNoFilesThereAreNoThumbnailsAndNoBackgrounds() {
        final var captures = load(_ -> null);

        for (var type : MapType.values()) {
            assertTrue(captures.thumbnail(type).isEmpty());
        }
        assertTrue(captures.backgrounds().isEmpty());
    }

    @Test
    void noneIsAnEmptySet() {
        final var captures = FxToolkitSupport.onFx(MenuCaptures::none);

        assertTrue(captures.thumbnail(MapType.DESERT).isEmpty());
        assertTrue(captures.backgrounds().isEmpty());
    }

    @Test
    void aFileThatIsNotAnImageIsLeftOutInsteadOfFailing() {
        final var captures = load(_ -> new ByteArrayInputStream(new byte[]{1, 2, 3}));

        assertTrue(captures.thumbnail(MapType.SWAMP).isEmpty());
        assertTrue(captures.backgrounds().isEmpty());
    }

    @Test
    void aMissingThumbnailLeavesTheOthersAlone() {
        final var missing = MenuCaptures.thumbnailFile(MapType.TUNDRA);
        final var captures = load(path -> path.endsWith(missing) ? null : EVERYTHING.apply(path));

        assertTrue(captures.thumbnail(MapType.TUNDRA).isEmpty());
        assertTrue(captures.thumbnail(MapType.DESERT).isPresent());
    }

    @Test
    void theBackgroundsEndAtTheFirstNumberWithNoFile() {
        final var gap = MenuCaptures.backgroundFile(2);
        final var captures = load(path -> path.endsWith(gap) ? null : EVERYTHING.apply(path));

        assertEquals(1, captures.backgrounds().size());
    }

    @Test
    void theFilesAreNamedByMapTypeAndByPosition() {
        assertEquals("thumb-dense_forest.png", MenuCaptures.thumbnailFile(MapType.DENSE_FOREST));
        assertEquals("menu-3.png", MenuCaptures.backgroundFile(3));
    }
}
