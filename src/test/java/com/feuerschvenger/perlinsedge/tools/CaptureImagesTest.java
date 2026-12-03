package com.feuerschvenger.perlinsedge.tools;

import com.feuerschvenger.perlinsedge.ui.view.FxToolkitSupport;
import javafx.scene.image.WritableImage;
import javafx.scene.paint.Color;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import java.io.IOException;
import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;

class CaptureImagesTest {

    private static final int OPAQUE_RED = 0xFFFF0000;
    private static final int OPAQUE_BLUE = 0xFF0000FF;

    @Test
    void aJavaFxImageIsCopiedPixelForPixel() {
        final var copy = FxToolkitSupport.onFx(() -> {
            final var image = new WritableImage(2, 1);
            image.getPixelWriter().setColor(0, 0, Color.RED);
            image.getPixelWriter().setColor(1, 0, Color.BLUE);
            return CaptureImages.toBuffered(image);
        });

        assertEquals(2, copy.getWidth());
        assertEquals(OPAQUE_RED, copy.getRGB(0, 0));
        assertEquals(OPAQUE_BLUE, copy.getRGB(1, 0));
    }

    @Test
    void aDownscaleOfOneKeepsTheImage() {
        final var image = new BufferedImage(4, 4, BufferedImage.TYPE_INT_ARGB);

        assertSame(image, CaptureImages.downscale(image, 1));
    }

    @Test
    void aDownscaleAveragesEachBlockIntoOnePixel() {
        final var image = new BufferedImage(4, 2, BufferedImage.TYPE_INT_ARGB);
        for (var y = 0; y < 2; y++) {
            image.setRGB(0, y, OPAQUE_RED);
            image.setRGB(1, y, 0xFF000000);
            image.setRGB(2, y, OPAQUE_BLUE);
            image.setRGB(3, y, OPAQUE_BLUE);
        }

        final var shrunk = CaptureImages.downscale(image, 2);

        assertEquals(2, shrunk.getWidth());
        assertEquals(1, shrunk.getHeight());
        assertEquals(0xFF7F0000, shrunk.getRGB(0, 0), "a red and a black pixel average to half red");
        assertEquals(OPAQUE_BLUE, shrunk.getRGB(1, 0));
    }

    @Test
    void anImageIsWrittenAsAPngInAFolderThatDidNotExist(@TempDir Path folder) throws IOException {
        final var image = new BufferedImage(3, 2, BufferedImage.TYPE_INT_ARGB);
        image.setRGB(2, 1, OPAQUE_RED);
        final var file = folder.resolve("deep").resolve("capture.png");

        CaptureImages.write(image, file);

        final var read = ImageIO.read(file.toFile());
        assertEquals(3, read.getWidth());
        assertEquals(2, read.getHeight());
        assertEquals(OPAQUE_RED, read.getRGB(2, 1));
    }
}
