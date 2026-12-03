package com.feuerschvenger.perlinsedge.tools;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/**
 * Turns the numbered frames of the animated hero into a GIF and an MP4 with ffmpeg. The GIF is made in two passes, one
 * that works out the best palette of the whole animation and one that draws with it, and is scaled by nearest neighbour
 * so the pixels of the art stay sharp. The MP4 is H.264 in yuv420p, which every browser and player reads. The commands
 * are built apart from running them, so they can be checked without ffmpeg.
 */
final class HeroEncoder {

    /** The name of the environment variable that says where ffmpeg is. */
    static final String ENVIRONMENT_VARIABLE = "FFMPEG";

    /** The name of the palette the first pass of the GIF writes, inside the folder of the frames. */
    static final String PALETTE_FILE = "palette.png";

    /** How many lines of the output of a failed run the error carries. */
    private static final int ERROR_LINES = 12;

    /** How many frames of the GIF make a second, which is 5 hundredths of a second for each, as a GIF counts time. */
    static final int GIF_FRAMES_PER_SECOND = 20;

    /** How many colours the palette of the GIF holds: few enough to keep the file light, and enough for the art. */
    private static final int GIF_COLOURS = 96;

    /** The constant rate factor of the MP4, where lower is better and 17 cannot be told from the source. */
    private static final String MP4_QUALITY = "17";

    /** The ffmpeg program. */
    private final Path ffmpeg;

    /** How many pixels wide the GIF is. */
    private final int gifWidth;

    /**
     * Creates an encoder.
     *
     * @param ffmpeg   the ffmpeg program
     * @param gifWidth how many pixels wide the GIF is, the frames are scaled to it by nearest neighbour
     */
    HeroEncoder(Path ffmpeg, int gifWidth) {
        this.ffmpeg = ffmpeg;
        this.gifWidth = gifWidth;
    }

    /**
     * Finds ffmpeg: the flag wins, and the environment variable is the fallback.
     *
     * @param flag        the value of {@code --ffmpeg}, when it was given
     * @param environment the environment variables
     * @return the program
     * @throws IllegalStateException when neither names a file
     */
    static Path locate(Optional<String> flag, Map<String, String> environment) {
        final var named = flag.or(() -> Optional.ofNullable(environment.get(ENVIRONMENT_VARIABLE))
                .filter(value -> !value.isBlank()));
        final var path = Path.of(named.orElseThrow(() -> new IllegalStateException(
                "ffmpeg is needed to encode the animation: pass --ffmpeg=<path to ffmpeg> or set the "
                        + ENVIRONMENT_VARIABLE + " environment variable")));
        if (!Files.isRegularFile(path)) {
            throw new IllegalStateException("ffmpeg is not at " + path.toAbsolutePath());
        }
        return path;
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

    /** Starts a command that reads the frames at the frame rate of the animation. */
    private List<String> base(Path frames) {
        final var command = new ArrayList<String>();
        command.addAll(List.of(ffmpeg.toString(), "-y", "-v", "error", "-framerate",
                String.valueOf(HeroSession.FRAMES_PER_SECOND), "-i",
                frames.resolve(HeroRecorder.FRAME_PATTERN).toString()));
        return command;
    }

    /** The filters that bring the frames to the pace and the width of the GIF, scaling by nearest neighbour. */
    private String scale() {
        return "fps=" + GIF_FRAMES_PER_SECOND + ",scale=" + gifWidth + ":-1:flags=neighbor";
    }

    /**
     * Encodes the frames of a folder.
     *
     * @param frames the folder of the frames, as {@link HeroRecorder} writes it
     * @param gif    the file the GIF is written to
     * @param mp4    the file the MP4 is written to
     * @throws IOException when ffmpeg cannot run or fails
     */
    void encode(Path frames, Path gif, Path mp4) throws IOException {
        run(paletteCommand(frames));
        run(gifCommand(frames, gif));
        run(mp4Command(frames, mp4));
    }

    /** Runs a command and fails with the end of its output when it does not succeed. */
    private static void run(List<String> command) throws IOException {
        final var process = new ProcessBuilder(command).redirectErrorStream(true).start();
        final var output = new String(process.getInputStream().readAllBytes(), StandardCharsets.UTF_8);
        try {
            if (process.waitFor() != 0) {
                throw new IOException("ffmpeg failed: " + tail(output));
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
