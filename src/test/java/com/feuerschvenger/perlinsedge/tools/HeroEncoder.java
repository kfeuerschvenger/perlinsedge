package com.feuerschvenger.perlinsedge.tools;

import java.io.File;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.InvalidPathException;
import java.nio.file.Path;
import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.TimeUnit;

/**
 * Turns the numbered frames of the animated hero into a GIF and an MP4 with ffmpeg. The GIF is made in two passes, one
 * that works out the best palette of the whole animation and one that draws with it, and is scaled by nearest neighbour
 * so the pixels of the art stay sharp. The MP4 is H.264 in yuv420p, which every browser and player reads. The commands
 * are built apart from running them, so they can be checked without ffmpeg. Every run closes the input of ffmpeg, so it
 * never waits for a key, and is stopped when it takes longer than its timeout, so a hung ffmpeg cannot hold the tool.
 */
final class HeroEncoder {

    /** The name of the environment variable that says where ffmpeg is. */
    static final String ENVIRONMENT_VARIABLE = "FFMPEG";

    /** The name of the palette the first pass of the GIF writes, inside the folder of the frames. */
    static final String PALETTE_FILE = "palette.png";

    /** How many frames of the GIF make a second, which is 5 hundredths of a second for each, as a GIF counts time. */
    static final int GIF_FRAMES_PER_SECOND = 20;

    /** How long one run of ffmpeg may take before it is stopped, which is far more than any pass of the hero needs. */
    static final Duration RUN_TIMEOUT = Duration.ofMinutes(10);

    /** How long ffmpeg may take to say its version, which it does at once when it is a working ffmpeg. */
    static final Duration VERSION_TIMEOUT = Duration.ofSeconds(30);

    /** How many lines of the output of a failed run the error carries. */
    private static final int ERROR_LINES = 12;

    /** How many colours the palette of the GIF holds: few enough to keep the file light, and enough for the art. */
    private static final int GIF_COLOURS = 96;

    /** The constant rate factor of the MP4, where lower is better and 17 cannot be told from the source. */
    private static final String MP4_QUALITY = "17";

    /** How long a run that was stopped is waited for to end, and its output to be read, in milliseconds. */
    private static final long STOP_WAIT_MILLIS = 5_000;

    /** The extension of a program on Windows, which a bare name found on the PATH may lack. */
    private static final String WINDOWS_EXTENSION = ".exe";

    /** The name of the variable that holds the PATH, as most systems spell it. */
    private static final String PATH_VARIABLE = "PATH";

    /** The name of the variable that holds the PATH on Windows, where it is spelled as it is shown. */
    private static final String WINDOWS_PATH_VARIABLE = "Path";

    /** The ffmpeg program. */
    private final Path ffmpeg;

    /** How many pixels wide the GIF is. */
    private final int gifWidth;

    /** How long one run of ffmpeg may take. */
    private final Duration timeout;

    /**
     * Creates an encoder whose runs are stopped after {@link #RUN_TIMEOUT}.
     *
     * @param ffmpeg   the ffmpeg program
     * @param gifWidth how many pixels wide the GIF is, the frames are scaled to it by nearest neighbour
     */
    HeroEncoder(Path ffmpeg, int gifWidth) {
        this(ffmpeg, gifWidth, RUN_TIMEOUT);
    }

    /**
     * Creates an encoder.
     *
     * @param ffmpeg   the ffmpeg program
     * @param gifWidth how many pixels wide the GIF is, the frames are scaled to it by nearest neighbour
     * @param timeout  how long one run of ffmpeg may take before it is stopped
     */
    HeroEncoder(Path ffmpeg, int gifWidth, Duration timeout) {
        this.ffmpeg = ffmpeg;
        this.gifWidth = gifWidth;
        this.timeout = timeout;
    }

    /**
     * Finds ffmpeg: the flag wins, and the environment variable is the fallback. A blank flag or variable counts as
     * not given. A name with no folder in it that is not a file of the current folder is looked for on the PATH of the
     * environment, with {@code .exe} added on Windows.
     *
     * @param flag        the value of {@code --ffmpeg}, when it was given
     * @param environment the environment variables
     * @return the program
     * @throws IllegalStateException when neither names a program that can be found
     */
    static Path locate(Optional<String> flag, Map<String, String> environment) {
        final var named = flag.filter(value -> !value.isBlank())
                .or(() -> Optional.ofNullable(environment.get(ENVIRONMENT_VARIABLE))
                        .filter(value -> !value.isBlank()));
        final var path = Path.of(named.orElseThrow(() -> new IllegalStateException(
                "ffmpeg is needed to encode the animation: pass --ffmpeg=<path to ffmpeg> or set the "
                        + ENVIRONMENT_VARIABLE + " environment variable")).strip());
        if (Files.isRegularFile(path)) {
            return path;
        }
        if (path.getParent() == null && !path.isAbsolute()) {
            return onPath(path.toString(), environment).orElseThrow(() -> new IllegalStateException(
                    "ffmpeg is neither at " + path.toAbsolutePath() + " nor on the PATH as " + path));
        }
        throw new IllegalStateException("ffmpeg is not at " + path.toAbsolutePath());
    }

    /**
     * Gives the file names a program may have: its name, and on Windows the name with {@code .exe}, which comes first
     * because a file with no extension cannot be run there.
     *
     * @param name the bare name of the program
     * @return the names to look for, in the order to look
     */
    static List<String> fileNames(String name) {
        final var windows = File.separatorChar == '\\';
        if (windows && !name.toLowerCase(Locale.ROOT).endsWith(WINDOWS_EXTENSION)) {
            return List.of(name + WINDOWS_EXTENSION, name);
        }
        return List.of(name);
    }

    /** Looks for a program in the folders of the PATH of the environment, in order. */
    private static Optional<Path> onPath(String name, Map<String, String> environment) {
        final var path = Optional.ofNullable(environment.get(PATH_VARIABLE))
                .or(() -> Optional.ofNullable(environment.get(WINDOWS_PATH_VARIABLE))).orElse("");
        for (var entry : path.split(File.pathSeparator)) {
            if (entry.isBlank()) {
                continue;
            }
            for (var fileName : fileNames(name)) {
                final var found = resolve(entry.strip(), fileName);
                if (found.isPresent()) {
                    return found;
                }
            }
        }
        return Optional.empty();
    }

    /** Gives the file a name has in a folder of the PATH when it is a file, and nothing for an entry that is no path. */
    private static Optional<Path> resolve(String folder, String fileName) {
        try {
            return Optional.of(Path.of(folder).resolve(fileName)).filter(Files::isRegularFile);
        } catch (InvalidPathException _) {
            return Optional.empty();
        }
    }

    /**
     * Gives the command of the first pass of the GIF, which works out the palette of all the frames.
     *
     * @param frames the folder of the frames
     * @return the command
     */
    List<String> paletteCommand(Path frames) {
        final var command = base(frames);
        command.addAll(List.of("-vf", scale() + ",palettegen=max_colors=" + GIF_COLOURS + ":stats_mode=diff",
                "-update", "1", "-f", "image2",
                frames.resolve(PALETTE_FILE).toString()));
        return command;
    }

    /**
     * Gives the command of the second pass of the GIF, which draws the frames with the palette.
     *
     * @param frames the folder of the frames
     * @param gif    the file to write
     * @return the command
     */
    List<String> gifCommand(Path frames, Path gif) {
        final var command = base(frames);
        command.addAll(List.of("-i", frames.resolve(PALETTE_FILE).toString(), "-lavfi",
                scale() + "[scaled];[scaled][1:v]paletteuse=dither=none:diff_mode=rectangle",
                "-loop", "0", "-f", "gif", gif.toString()));
        return command;
    }

    /**
     * Gives the command of the MP4.
     *
     * @param frames the folder of the frames
     * @param mp4    the file to write
     * @return the command
     */
    List<String> mp4Command(Path frames, Path mp4) {
        final var command = base(frames);
        command.addAll(List.of("-c:v", "libx264", "-preset", "slow", "-crf", MP4_QUALITY, "-pix_fmt", "yuv420p",
                "-r", String.valueOf(HeroSession.FRAMES_PER_SECOND), "-movflags", "+faststart", "-f", "mp4",
                mp4.toString()));
        return command;
    }

    /** Starts a command that reads the frames at the frame rate of the animation and never reads the keyboard. */
    private List<String> base(Path frames) {
        final var command = new ArrayList<String>();
        command.addAll(List.of(ffmpeg.toString(), "-nostdin", "-y", "-v", "error", "-framerate",
                String.valueOf(HeroSession.FRAMES_PER_SECOND), "-i",
                frames.resolve(HeroRecorder.FRAME_PATTERN).toString()));
        return command;
    }

    /** The filters that bring the frames to the pace and the width of the GIF, scaling by nearest neighbour. */
    private String scale() {
        return "fps=" + GIF_FRAMES_PER_SECOND + ",scale=" + gifWidth + ":-1:flags=neighbor";
    }

    /**
     * Checks that the program is an ffmpeg that runs, by asking it for its version, so a program that is not ffmpeg
     * fails before any frame is drawn.
     *
     * @throws IOException when the program cannot run, does not say its version in time or exits with an error
     */
    void verify() throws IOException {
        run(List.of(ffmpeg.toString(), "-version"), VERSION_TIMEOUT);
    }

    /**
     * Encodes the frames of a folder.
     *
     * @param frames the folder of the frames, as {@link HeroRecorder} writes it
     * @param gif    the file the GIF is written to
     * @param mp4    the file the MP4 is written to
     * @throws IOException when ffmpeg cannot run, fails or takes longer than the timeout
     */
    void encode(Path frames, Path gif, Path mp4) throws IOException {
        run(paletteCommand(frames), timeout);
        run(gifCommand(frames, gif), timeout);
        run(mp4Command(frames, mp4), timeout);
    }

    /**
     * Runs a command to its end and fails with the end of its output when it does not succeed. The input of the
     * command is closed at once, its output is read while it runs so it never blocks on a full pipe, and it is
     * destroyed when it is not over after the timeout.
     *
     * @param command the program and its arguments
     * @param timeout how long the command may run
     * @throws IOException when the command cannot start, exits with an error, or is not over after the timeout
     */
    static void run(List<String> command, Duration timeout) throws IOException {
        final var process = new ProcessBuilder(command).redirectErrorStream(true).start();
        process.getOutputStream().close();
        final var output = new CompletableFuture<String>();
        final var drain = Thread.ofPlatform().daemon().start(() -> {
            try {
                output.complete(new String(process.getInputStream().readAllBytes(), StandardCharsets.UTF_8));
            } catch (IOException e) {
                output.complete("(the output could not be read: " + e.getMessage() + ")");
            }
        });
        try {
            final var finished = process.waitFor(timeout.toMillis(), TimeUnit.MILLISECONDS);
            if (!finished) {
                process.destroyForcibly();
                process.waitFor(STOP_WAIT_MILLIS, TimeUnit.MILLISECONDS);
            }
            drain.join(STOP_WAIT_MILLIS);
            if (!finished) {
                throw new IOException("ffmpeg was stopped after " + timeout.toSeconds() + " seconds: "
                        + tail(output.getNow("")));
            }
            if (process.exitValue() != 0) {
                throw new IOException("ffmpeg failed: " + tail(output.getNow("")));
            }
        } catch (InterruptedException e) {
            process.destroyForcibly();
            Thread.currentThread().interrupt();
            throw new IOException("Interrupted while ffmpeg was running", e);
        }
    }

    /** Keeps the last lines of an output. */
    private static String tail(String output) {
        final var lines = output.strip().lines().toList();
        return String.join(System.lineSeparator(), lines.subList(Math.max(0, lines.size() - ERROR_LINES),
                lines.size()));
    }
}
