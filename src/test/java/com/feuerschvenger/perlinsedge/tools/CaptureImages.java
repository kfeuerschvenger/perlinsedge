package com.feuerschvenger.perlinsedge.tools;

import javafx.scene.image.Image;

import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

/** Turns a rendered JavaFX image into the PNG files of the captures. */
public final class CaptureImages {

    /** The bit position of the alpha, red, green and blue channels in a packed ARGB value. */
    private static final int[] CHANNEL_SHIFTS = {24, 16, 8, 0};
    /** The mask of one 8 bit channel. */
    private static final int CHANNEL_MASK = 0xFF;
    /** The format the captures are written in. */
    private static final String FORMAT = "png";

    /** Not instantiable: the class only holds static helpers. */
    private CaptureImages() {
    }

    /**
     * Copies a JavaFX image into an AWT image, which {@code ImageIO} can write.
     *
     * @param image the image, which must be loaded
     * @return the copy, as large as the image
     */
    public static BufferedImage toBuffered(Image image) {
        final var width = (int) image.getWidth();
        final var height = (int) image.getHeight();
        final var buffered = new BufferedImage(width, height, BufferedImage.TYPE_INT_ARGB);
        final var reader = image.getPixelReader();
        for (var y = 0; y < height; y++) {
            for (var x = 0; x < width; x++) {
                buffered.setRGB(x, y, reader.getArgb(x, y));
            }
        }
        return buffered;
    }

    /**
     * Shrinks an image by a whole factor, averaging each block of pixels into one, which keeps pixel art clean where
     * a smooth scale would blur it.
     *
     * @param source the image
     * @param factor how many pixels of the source make one pixel of the result along each side, at least 1
     * @return the shrunk image, or the source itself for a factor of 1
     */
    public static BufferedImage downscale(BufferedImage source, int factor) {
        if (factor == 1) {
            return source;
        }
        final var width = source.getWidth() / factor;
        final var height = source.getHeight() / factor;
        final var shrunk = new BufferedImage(width, height, BufferedImage.TYPE_INT_ARGB);
        for (var y = 0; y < height; y++) {
            for (var x = 0; x < width; x++) {
                shrunk.setRGB(x, y, average(source, x * factor, y * factor, factor));
            }
        }
        return shrunk;
    }

    /** Averages each channel over the square block of pixels whose top left corner is given. */
    private static int average(BufferedImage source, int left, int top, int factor) {
        final long count = (long) factor * factor;
        var packed = 0;
        for (var shift : CHANNEL_SHIFTS) {
            long sum = 0;
            for (var y = top; y < top + factor; y++) {
                for (var x = left; x < left + factor; x++) {
                    sum += (source.getRGB(x, y) >>> shift) & CHANNEL_MASK;
                }
            }
            packed |= (int) (sum / count) << shift;
        }
        return packed;
    }

    /**
     * Writes an image as a PNG, creating the folder when it is missing.
     *
     * @param image the image
     * @param file  the file to write
     * @throws IOException when the file cannot be written
     */
    public static void write(BufferedImage image, Path file) throws IOException {
        Files.createDirectories(file.toAbsolutePath().getParent());
        if (!ImageIO.write(image, FORMAT, file.toFile())) {
            throw new IOException("No " + FORMAT + " writer for " + file);
        }
    }
}
