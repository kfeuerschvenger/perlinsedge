package com.feuerschvenger.perlinsedge.tools;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import com.feuerschvenger.perlinsedge.domain.world.model.MapType;

import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

/**
 * The command line of the capture tool, which must never overwrite the shipped images by accident, and its
 * publishing of a set of images.
 */
class CaptureToolTest {

    /** Checks that with no flags it asks for nothing. */
    @Test
    void withNoFlagsItAsksForNothing() {
        assertEquals(CaptureTool.Selection.NONE, CaptureTool.select(new String[0]));
    }

    /** Checks that the menu flag asks for the images of the menus. */
    @Test
    void theMenuFlagAsksForTheImagesOfTheMenus() {
        assertEquals(CaptureTool.Selection.MENU, CaptureTool.select(new String[]{"--menu"}));
    }

    /** Checks that the showcase flag asks for the images of the showcase. */
    @Test
    void theShowcaseFlagAsksForTheImagesOfTheShowcase() {
        assertEquals(CaptureTool.Selection.SHOWCASE, CaptureTool.select(new String[]{"--showcase"}));
    }

    /** Checks that types or seeds ask for single captures. */
    @Test
    void typesOrSeedsAskForSingleCaptures() {
        assertEquals(CaptureTool.Selection.CUSTOM, CaptureTool.select(new String[]{"--types=DESERT"}));
        assertEquals(CaptureTool.Selection.CUSTOM, CaptureTool.select(new String[]{"--seeds=3", "--zoom=2"}));
    }

    /** Checks that size flags alone ask for nothing. */
    @Test
    void sizeFlagsAloneAskForNothing() {
        assertEquals(CaptureTool.Selection.NONE, CaptureTool.select(new String[]{"--width=512"}));
    }

    /** Checks that an unknown flag is rejected. */
    @Test
    void anUnknownFlagIsRejected() {
        assertThrows(IllegalArgumentException.class, () -> CaptureTool.select(new String[]{"--type=DESERT"}));
        assertThrows(IllegalArgumentException.class, () -> CaptureTool.select(new String[]{"--menu=true"}));
        assertThrows(IllegalArgumentException.class, () -> CaptureTool.select(new String[]{"menu"}));
    }

    /** Checks that the menu flag cannot be mixed with a selection. */
    @Test
    void theMenuFlagCannotBeMixedWithASelection() {
        assertThrows(IllegalArgumentException.class,
                () -> CaptureTool.select(new String[]{"--menu", "--types=DESERT"}));
    }

    /** Checks that the menu flag refuses every other flag instead of ignoring it. */
    @Test
    void theMenuFlagRefusesEveryOtherFlagInsteadOfIgnoringIt() {
        for (var other : new String[]{"--out=x", "--width=512", "--height=512", "--zoom=2", "--hour=9",
                "--downscale=2", "--types=DESERT", "--seeds=3", "--hero", "--ffmpeg=x"}) {
            assertThrows(IllegalArgumentException.class, () -> CaptureTool.select(new String[]{"--menu", other}),
                    other);
            assertThrows(IllegalArgumentException.class, () -> CaptureTool.select(new String[]{other, "--menu"}),
                    other);
        }
    }

    /** Checks that the showcase flag refuses every other flag instead of ignoring it. */
    @Test
    void theShowcaseFlagRefusesEveryOtherFlagInsteadOfIgnoringIt() {
        for (var other : new String[]{"--menu", "--out=x", "--width=512", "--height=512", "--zoom=2", "--hour=9",
                "--downscale=2", "--types=DESERT", "--seeds=3", "--hero", "--ffmpeg=x"}) {
            assertThrows(IllegalArgumentException.class,
                    () -> CaptureTool.select(new String[]{"--showcase", other}), other);
            assertThrows(IllegalArgumentException.class,
                    () -> CaptureTool.select(new String[]{other, "--showcase"}), other);
        }
    }

    /** Checks that the showcase flag takes no value and cannot be repeated. */
    @Test
    void theShowcaseFlagTakesNoValueAndCannotBeRepeated() {
        assertThrows(IllegalArgumentException.class, () -> CaptureTool.select(new String[]{"--showcase=true"}));
        assertThrows(IllegalArgumentException.class, () -> CaptureTool.select(new String[]{"showcase"}));
        assertThrows(IllegalArgumentException.class,
                () -> CaptureTool.select(new String[]{"--showcase", "--showcase"}));
    }

    /** Checks that the hero flag asks for the animation of the showcase, with or without the path of ffmpeg. */
    @Test
    void theHeroFlagAsksForTheAnimationOfTheShowcase() {
        assertEquals(CaptureTool.Selection.HERO, CaptureTool.select(new String[]{"--hero"}));
        assertEquals(CaptureTool.Selection.HERO, CaptureTool.select(new String[]{"--hero", "--ffmpeg=tools/ffmpeg"}));
        assertEquals(CaptureTool.Selection.HERO, CaptureTool.select(new String[]{"--ffmpeg=tools/ffmpeg", "--hero"}));
    }

    /** Checks that the hero flag refuses every flag but the path of ffmpeg instead of ignoring it. */
    @Test
    void theHeroFlagRefusesEveryOtherFlagInsteadOfIgnoringIt() {
        for (var other : new String[]{"--menu", "--showcase", "--out=x", "--width=512", "--height=512", "--zoom=2",
                "--hour=9", "--downscale=2", "--types=DESERT", "--seeds=3"}) {
            assertThrows(IllegalArgumentException.class, () -> CaptureTool.select(new String[]{"--hero", other}),
                    other);
            assertThrows(IllegalArgumentException.class, () -> CaptureTool.select(new String[]{other, "--hero"}),
                    other);
        }
    }

    /** Checks that the hero flag takes no value and cannot be repeated, and that its companion cannot be either. */
    @Test
    void theHeroFlagTakesNoValueAndNeitherItNorItsCompanionCanBeRepeated() {
        assertThrows(IllegalArgumentException.class, () -> CaptureTool.select(new String[]{"--hero=true"}));
        assertThrows(IllegalArgumentException.class, () -> CaptureTool.select(new String[]{"hero"}));
        assertThrows(IllegalArgumentException.class, () -> CaptureTool.select(new String[]{"--hero", "--hero"}));
        assertThrows(IllegalArgumentException.class,
                () -> CaptureTool.select(new String[]{"--hero", "--ffmpeg=a", "--ffmpeg=b"}));
    }

    /** Checks that the path of ffmpeg is refused with every selection but the hero, and on its own. */
    @Test
    void thePathOfFfmpegIsRefusedWithoutTheHeroFlag() {
        for (var selection : new String[][]{{"--menu"}, {"--showcase"}, {"--types=DESERT"}, {"--width=512"}, {}}) {
            final var args = Stream.concat(Stream.of(selection), Stream.of("--ffmpeg=tools/ffmpeg"))
                    .toArray(String[]::new);

            assertThrows(IllegalArgumentException.class, () -> CaptureTool.select(args), String.join(" ", args));
        }
    }

    /** Checks that a repeated flag is rejected. */
    @Test
    void aRepeatedFlagIsRejected() {
        assertThrows(IllegalArgumentException.class,
                () -> CaptureTool.select(new String[]{"--menu", "--menu"}));
        assertThrows(IllegalArgumentException.class,
                () -> CaptureTool.select(new String[]{"--types=DESERT", "--types=SWAMP"}));
    }

    /** Checks that the menu images are only written from the repository root. */
    @Test
    void theMenuImagesAreOnlyWrittenFromTheRepositoryRoot(@TempDir Path folder) throws IOException {
        assertThrows(IllegalStateException.class, () -> CaptureTool.requireRepositoryRoot(folder));

        Files.createFile(folder.resolve("pom.xml"));

        assertDoesNotThrow(() -> CaptureTool.requireRepositoryRoot(folder));
    }

    /** Checks that publishing replaces the existing files with the new images and leaves no temporary file behind. */
    @Test
    void publishReplacesTheExistingFilesAndLeavesNoTemporaryFiles(@TempDir Path folder) throws IOException {
        final var first = folder.resolve("a").resolve("one.png");
        final var second = folder.resolve("b").resolve("two.png");
        Files.createDirectories(first.getParent());
        Files.write(first, new byte[]{1, 2, 3});

        CaptureTool.publish(List.of(output(first, 0xFF0000), output(second, 0x00FF00)));

        assertEquals(0xFF0000, ImageIO.read(first.toFile()).getRGB(0, 0) & 0xFFFFFF);
        assertEquals(0x00FF00, ImageIO.read(second.toFile()).getRGB(0, 0) & 0xFFFFFF);
        assertEquals(List.of("one.png"), names(first.getParent()));
        assertEquals(List.of("two.png"), names(second.getParent()));
    }

    /** Checks that a failure while staging the images leaves every existing target untouched and no temporary file. */
    @Test
    void publishLeavesEveryTargetUntouchedWhenStagingFails(@TempDir Path folder) throws IOException {
        final var target = folder.resolve("one.png");
        final var original = new byte[]{9, 8, 7};
        Files.write(target, original);
        final var blocker = Files.createFile(folder.resolve("blocker"));
        final var unreachable = blocker.resolve("two.png");

        assertThrows(IOException.class,
                () -> CaptureTool.publish(List.of(output(target, 0xFF0000), output(unreachable, 0x00FF00))));

        assertArrayEquals(original, Files.readAllBytes(target));
        assertEquals(List.of("blocker", "one.png"), names(folder));
    }

    /** Builds an output of a single pixel of a colour. */
    private static CaptureTool.Output output(Path file, int rgb) {
        final var image = new BufferedImage(1, 1, BufferedImage.TYPE_INT_RGB);
        image.setRGB(0, 0, rgb);
        return new CaptureTool.Output(CaptureSpec.of(MapType.DESERT, 1), image, file);
    }

    /** Lists the names of the entries of a folder, sorted. */
    private static List<String> names(Path folder) throws IOException {
        try (Stream<Path> entries = Files.list(folder)) {
            return entries.map(entry -> entry.getFileName().toString()).sorted().toList();
        }
    }
}
