package com.feuerschvenger.perlinsedge.tools;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.File;
import java.io.FileDescriptor;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Duration;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** The encoder of the animated hero: where it finds ffmpeg, and the commands it runs. */
class HeroEncoderTest {

    /** The width of the GIF in the tests. */
    private static final int WIDTH = 960;

    /** How long the runs of the tests that must end are given, far more than a JVM takes to start. */
    private static final Duration TIMEOUT = Duration.ofSeconds(60);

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

    /** A blank flag is not a name: the environment variable is used, and with none the program cannot be found. */
    @Test
    void aBlankFlagCountsAsNotGiven(@TempDir Path folder) throws IOException {
        final var program = Files.createFile(folder.resolve("program"));
        final var blank = Optional.of("  ");
        final var noEnvironment = Map.<String, String>of();

        final var found = HeroEncoder.locate(blank, Map.of(HeroEncoder.ENVIRONMENT_VARIABLE, program.toString()));
        final var error = assertThrows(IllegalStateException.class, () -> HeroEncoder.locate(blank, noEnvironment));

        assertEquals(program, found);
        assertTrue(error.getMessage().contains("--ffmpeg"), error.getMessage());
    }

    /** A bare name is looked for in the folders of the PATH, in order, skipping the folders that hold nothing. */
    @Test
    void aBareNameIsFoundOnThePath(@TempDir Path folder) throws IOException {
        final var fileName = HeroEncoder.fileNames("ffmpeg").getFirst();
        final var program = Files.createFile(folder.resolve(fileName));
        final var path = folder.resolve("absent") + File.pathSeparator + " " + File.pathSeparator + folder;

        final var found = HeroEncoder.locate(Optional.of("ffmpeg"), Map.of("PATH", path));

        assertEquals(program, found);
    }

    /** The name from the environment variable is looked for on the PATH as well. */
    @Test
    void aBareNameFromTheEnvironmentIsFoundOnThePath(@TempDir Path folder) throws IOException {
        final var program = Files.createFile(folder.resolve(HeroEncoder.fileNames("ffmpeg").getFirst()));

        final var found = HeroEncoder.locate(Optional.empty(),
                Map.of(HeroEncoder.ENVIRONMENT_VARIABLE, "ffmpeg", "PATH", folder.toString()));

        assertEquals(program, found);
    }

    /** A bare name that is on no folder of the PATH is refused, with the name that was looked for. */
    @Test
    void aBareNameThatIsNotOnThePathIsRefused(@TempDir Path folder) {
        final var flag = Optional.of("ffmpeg-that-does-not-exist");
        final var environment = Map.of("PATH", folder.toString());

        final var error = assertThrows(IllegalStateException.class, () -> HeroEncoder.locate(flag, environment));

        assertTrue(error.getMessage().contains("ffmpeg-that-does-not-exist"), error.getMessage());
        assertTrue(error.getMessage().contains("PATH"), error.getMessage());
    }

    /** A name with a folder in it is never looked for on the PATH. */
    @Test
    void aNameWithAFolderIsNotLookedForOnThePath(@TempDir Path folder) throws IOException {
        Files.createFile(folder.resolve(HeroEncoder.fileNames("tool").getFirst()));
        final var flag = Optional.of(Path.of("sub", "tool").toString());
        final var environment = Map.of("PATH", folder.toString());

        assertThrows(IllegalStateException.class, () -> HeroEncoder.locate(flag, environment));
    }

    /** On Windows the name of a program is tried with {@code .exe} first, and nowhere else with an extension. */
    @Test
    void theNamesTriedAreTheNameAndOnWindowsTheNameWithExe() {
        final var windows = File.separatorChar == '\\';

        assertEquals(windows ? List.of("ffmpeg.exe", "ffmpeg") : List.of("ffmpeg"), HeroEncoder.fileNames("ffmpeg"));
        assertEquals(List.of("ffmpeg.EXE"), HeroEncoder.fileNames("ffmpeg.EXE"));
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
        final var failing = new HeroEncoder(java(), WIDTH);
        final var gif = folder.resolve("out.gif");
        final var mp4 = folder.resolve("out.mp4");

        final var error = assertThrows(IOException.class, () -> failing.encode(folder, gif, mp4));

        assertTrue(error.getMessage().startsWith("ffmpeg failed: "), error.getMessage());
    }

    /** Every command tells ffmpeg not to read the keyboard. */
    @Test
    void everyCommandTellsFfmpegNotToReadTheKeyboard() {
        assertTrue(joined(encoder.paletteCommand(FRAMES)).contains(" -nostdin "));
        assertTrue(joined(encoder.gifCommand(FRAMES, Path.of("out.gif"))).contains(" -nostdin "));
        assertTrue(joined(encoder.mp4Command(FRAMES, Path.of("out.mp4"))).contains(" -nostdin "));
    }

    /** A program that says its version and exits well passes the check. */
    @Test
    void aProgramThatSaysItsVersionPassesTheCheck() {
        final var working = new HeroEncoder(java(), WIDTH);

        assertDoesNotThrow(working::verify);
    }

    /** A program that cannot run fails the check with an I/O error. */
    @Test
    void aProgramThatCannotRunFailsTheCheck(@TempDir Path folder) throws IOException {
        final var notAProgram = Files.writeString(folder.resolve("ffmpeg"), "not a program");
        final var broken = new HeroEncoder(notAProgram, WIDTH);

        assertThrows(IOException.class, broken::verify);
    }

    /** A command whose input is not closed would wait for it for ever: here it ends, because the input is closed. */
    @Test
    void theInputOfTheCommandIsClosed() {
        final var command = child(Child.READ_INPUT);

        assertDoesNotThrow(() -> HeroEncoder.run(command, TIMEOUT));
    }

    /** A command that does not end is stopped after the timeout, and the error says so. */
    @Test
    void aCommandThatDoesNotEndIsStoppedAfterTheTimeout() {
        final var command = child(Child.HANG);

        final var error = assertThrows(IOException.class, () -> HeroEncoder.run(command, Duration.ofSeconds(1)));

        assertTrue(error.getMessage().startsWith("ffmpeg was stopped after 1 seconds"), error.getMessage());
    }

    /** The timeout of the encoder stops a run of one of its passes. */
    @Test
    void theTimeoutOfTheEncoderStopsItsRuns(@TempDir Path folder) {
        final var slow = new HeroEncoder(java(), WIDTH, Duration.ofMillis(1));
        final var gif = folder.resolve("out.gif");
        final var mp4 = folder.resolve("out.mp4");

        assertThrows(IOException.class, () -> slow.encode(folder, gif, mp4));
    }

    /** The output of a command is read while it runs, so a command that says more than a pipe holds still ends. */
    @Test
    void aCommandThatSaysALotStillEnds() {
        final var command = child(Child.SHOUT);

        assertDoesNotThrow(() -> HeroEncoder.run(command, TIMEOUT));
    }

    /** Gives the program of the running JVM, which stands in for an ffmpeg. */
    private static Path java() {
        return Path.of(ProcessHandle.current().info().command().orElseThrow());
    }

    /** Gives the command that runs a mode of {@link Child} in a JVM of its own. */
    private static List<String> child(String mode) {
        return List.of(java().toString(), "-cp", System.getProperty("java.class.path"), Child.class.getName(), mode);
    }

    /** A program for the tests of the runs: what it does is chosen by its first argument. */
    public static final class Child {

        /** The mode that reads its input to the end and exits. */
        static final String READ_INPUT = "input";

        /** The mode that never ends. */
        static final String HANG = "hang";

        /** The mode that writes far more than a pipe holds and exits. */
        static final String SHOUT = "shout";

        /** How many bytes the shouting mode writes, far more than the pipe of a process holds. */
        private static final int SHOUTED_BYTES = 4 * 1024 * 1024;

        /** Not instantiable: the class only holds {@code main}. */
        private Child() {
        }

        /**
         * Does what the mode says.
         *
         * @param args the mode, which is the only argument
         * @throws IOException          when the input cannot be read
         * @throws InterruptedException when the program that never ends is interrupted
         */
        public static void main(String[] args) throws IOException, InterruptedException {
            switch (args[0]) {
                case READ_INPUT -> {
                    try (var in = new FileInputStream(FileDescriptor.in)) {
                        in.readAllBytes();
                    }
                }
                case HANG -> Thread.currentThread().join();
                default -> {
                    try (var out = new FileOutputStream(FileDescriptor.out)) {
                        out.write(new byte[SHOUTED_BYTES]);
                    }
                }
            }
        }
    }
}
