package com.feuerschvenger.perlinsedge.tools;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** The encoder of the animated hero: where it finds ffmpeg, and the commands it runs. */
class HeroEncoderTest {

    /** The width of the GIF in the tests. */
    private static final int WIDTH = 960;

    /** The folder of the frames in the tests, which the commands only name. */
    private static final Path FRAMES = Path.of("frames");

    /** An encoder over a program that is never run. */
    private final HeroEncoder encoder = new HeroEncoder(Path.of("tools", "ffmpeg"), WIDTH);

    /** Joins a command so a test can look for a piece of it. */
    private static String joined(List<String> command) {
        return String.join(" ", command);
    }

    /** The flag names the program, and wins over the environment. */
    @Test
    void theFlagNamesTheProgramAndWinsOverTheEnvironment(@TempDir Path folder) throws IOException {
        final var flagged = Files.createFile(folder.resolve("flagged"));
        final var environment = Files.createFile(folder.resolve("environment"));

        final var found = HeroEncoder.locate(Optional.of(flagged.toString()),
                Map.of(HeroEncoder.ENVIRONMENT_VARIABLE, environment.toString()));

        assertEquals(flagged, found);
    }

    /** With no flag the environment variable names the program. */
    @Test
    void withNoFlagTheEnvironmentVariableNamesTheProgram(@TempDir Path folder) throws IOException {
        final var program = Files.createFile(folder.resolve("program"));

        final var found = HeroEncoder.locate(Optional.empty(), Map.of(HeroEncoder.ENVIRONMENT_VARIABLE,
                program.toString()));

        assertEquals(program, found);
    }

    /** With neither, the error says how to name the program. */
    @Test
    void withNeitherTheErrorSaysHowToNameTheProgram() {
        final var noEnvironment = Map.<String, String>of();
        final var blankEnvironment = Map.of(HeroEncoder.ENVIRONMENT_VARIABLE, " ");
        final var none = Optional.<String>empty();

        final var missing = assertThrows(IllegalStateException.class, () -> HeroEncoder.locate(none, noEnvironment));
        final var blank = assertThrows(IllegalStateException.class, () -> HeroEncoder.locate(none, blankEnvironment));

        assertTrue(missing.getMessage().contains("--ffmpeg"), missing.getMessage());
        assertTrue(missing.getMessage().contains(HeroEncoder.ENVIRONMENT_VARIABLE), missing.getMessage());
        assertEquals(missing.getMessage(), blank.getMessage());
    }

    /** A name that is not a file is refused, with the place that was looked at. */
    @Test
    void aNameThatIsNotAFileIsRefusedWithThePlaceThatWasLookedAt(@TempDir Path folder) {
        final var absent = folder.resolve("absent").toString();
        final var flag = Optional.of(absent);
        final var environment = Map.<String, String>of();

        final var error = assertThrows(IllegalStateException.class, () -> HeroEncoder.locate(flag, environment));

        assertTrue(error.getMessage().contains("absent"), error.getMessage());
    }

    /** The first pass of the GIF reads the frames at the pace of the animation and works out the palette. */
    @Test
    void theFirstPassOfTheGifWorksOutThePaletteFromAllTheFrames() {
        final var command = joined(encoder.paletteCommand(FRAMES));

        assertTrue(command.contains("-framerate " + HeroSession.FRAMES_PER_SECOND), command);
        assertTrue(command.contains(FRAMES.resolve(HeroRecorder.FRAME_PATTERN).toString()), command);
        assertTrue(command.contains("palettegen"), command);
        assertTrue(command.endsWith(FRAMES.resolve(HeroEncoder.PALETTE_FILE).toString()), command);
    }

    /** The GIF is scaled by nearest neighbour, so the pixels of the art stay sharp. */
    @Test
    void theGifIsScaledByNearestNeighbour() {
        final var palette = joined(encoder.paletteCommand(FRAMES));
        final var gif = joined(encoder.gifCommand(FRAMES, Path.of("out.gif")));

        for (var command : new String[]{palette, gif}) {
            assertTrue(command.contains("scale=" + WIDTH + ":-1:flags=neighbor"), command);
            assertTrue(command.contains("fps=" + HeroEncoder.GIF_FRAMES_PER_SECOND), command);
        }
    }

    /** The second pass of the GIF draws with the palette of the first and loops for ever. */
    @Test
    void theSecondPassOfTheGifDrawsWithThePaletteAndLoopsForEver() {
        final var command = joined(encoder.gifCommand(FRAMES, Path.of("out.gif")));

        assertTrue(command.contains(FRAMES.resolve(HeroEncoder.PALETTE_FILE).toString()), command);
        assertTrue(command.contains("paletteuse"), command);
        assertTrue(command.contains("-loop 0"), command);
        assertTrue(command.contains("-f gif"), command);
        assertTrue(command.endsWith("out.gif"), command);
    }

    /** The MP4 is H.264 in yuv420p at the pace of the animation, which every player reads. */
    @Test
    void theMp4IsH264InYuv420pAtThePaceOfTheAnimation() {
        final var command = joined(encoder.mp4Command(FRAMES, Path.of("out.mp4")));

        assertTrue(command.contains("-c:v libx264"), command);
        assertTrue(command.contains("-pix_fmt yuv420p"), command);
        assertTrue(command.contains("-r " + HeroSession.FRAMES_PER_SECOND), command);
        assertTrue(command.contains("-f mp4"), command);
        assertTrue(command.endsWith("out.mp4"), command);
    }

    /** A program that cannot run is an I/O error. */
    @Test
    void aProgramThatCannotRunIsAnIoError(@TempDir Path folder) throws IOException {
        final var notAProgram = Files.writeString(folder.resolve("ffmpeg"), "not a program");
        final var broken = new HeroEncoder(notAProgram, WIDTH);
        final var gif = folder.resolve("out.gif");
        final var mp4 = folder.resolve("out.mp4");

        assertThrows(IOException.class, () -> broken.encode(folder, gif, mp4));
    }

    /** A program that fails is an I/O error that carries what it said. */
    @Test
    void aProgramThatFailsIsAnIoErrorThatCarriesWhatItSaid(@TempDir Path folder) {
        final var java = Path.of(ProcessHandle.current().info().command().orElseThrow());
        final var failing = new HeroEncoder(java, WIDTH);
        final var gif = folder.resolve("out.gif");
        final var mp4 = folder.resolve("out.mp4");

        final var error = assertThrows(IOException.class, () -> failing.encode(folder, gif, mp4));

        assertTrue(error.getMessage().startsWith("ffmpeg failed: "), error.getMessage());
    }
}
