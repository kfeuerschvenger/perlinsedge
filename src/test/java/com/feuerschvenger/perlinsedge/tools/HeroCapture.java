package com.feuerschvenger.perlinsedge.tools;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Comparator;
import java.util.Map;
import java.util.Optional;
import java.util.stream.Stream;

/**
 * Makes the animated hero of the documentation: the scene is played and its frames are written to a temporary folder,
 * ffmpeg encodes them into a GIF and an MP4, and only when both are done are they moved over the files of the
 * showcase, so a failure of any step leaves the old animation in place. The temporary folder of the frames is removed
 * whatever happens.
 */
final class HeroCapture {

    /** The log the tool reports what it wrote to. */
    private static final Logger LOG = LoggerFactory.getLogger(HeroCapture.class);

    /** The folder the frames are written to while the animation is made, which is not committed. */
    private static final Path WORK = Path.of("docs", "private", "assets-raw");

    /** The prefix of the folder of the frames. */
    private static final String FRAMES_PREFIX = "hero-frames-";

    /** The prefix of the temporary files the animation is encoded to before it is moved into place. */
    private static final String TEMPORARY_PREFIX = "hero-";

    /** The suffix of the temporary files the animation is encoded to before it is moved into place. */
    private static final String TEMPORARY_SUFFIX = ".tmp";

    /** Not instantiable: the class only holds the run. */
    private HeroCapture() {
    }

    /**
     * Makes the animation and writes {@code hero.gif} and {@code hero.mp4} into the folder of the showcase.
     *
     * @param root        the repository root, which must hold the {@code pom.xml}
     * @param ffmpegFlag  the value of {@code --ffmpeg}, when it was given
     * @param environment the environment variables, where {@code FFMPEG} is the fallback for the flag
     * @throws IOException           when a frame or a file cannot be written or ffmpeg fails
     * @throws IllegalStateException when the root holds no {@code pom.xml} or ffmpeg cannot be found
     */
    static void write(Path root, Optional<String> ffmpegFlag, Map<String, String> environment) throws IOException {
        write(root, new HeroScene(), ffmpegFlag, environment);
    }

    /**
     * Makes the animation of a story and writes {@code hero.gif} and {@code hero.mp4} into the folder of the showcase.
     *
     * @param root        the repository root, which must hold the {@code pom.xml}
     * @param story       the story to play
     * @param ffmpegFlag  the value of {@code --ffmpeg}, when it was given
     * @param environment the environment variables, where {@code FFMPEG} is the fallback for the flag
     * @throws IOException           when a frame or a file cannot be written or ffmpeg fails
     * @throws IllegalStateException when the root holds no {@code pom.xml} or ffmpeg cannot be found
     */
    static void write(Path root, HeroStory story, Optional<String> ffmpegFlag, Map<String, String> environment)
            throws IOException {
        CaptureTool.requireRepositoryRoot(root);
        final var encoder = new HeroEncoder(HeroEncoder.locate(ffmpegFlag, environment), HeroScene.GIF_WIDTH);
        final var folder = Files.createDirectories(root.resolve(CaptureTool.SHOWCASE));
        final var frames = Files.createTempDirectory(Files.createDirectories(root.resolve(WORK)), FRAMES_PREFIX);
        final var gif = Files.createTempFile(folder, TEMPORARY_PREFIX, TEMPORARY_SUFFIX);
        final var mp4 = Files.createTempFile(folder, TEMPORARY_PREFIX, TEMPORARY_SUFFIX);
        try {
            final var count = new HeroRecorder().record(story, frames);
            encoder.encode(frames, gif, mp4);
            final var gifTarget = folder.resolve(story.file() + ".gif");
            final var mp4Target = folder.resolve(story.file() + ".mp4");
            CaptureTool.move(gif, gifTarget);
            CaptureTool.move(mp4, mp4Target);
            LOG.info("{} frames written to {} ({} bytes) and {} ({} bytes)", count, gifTarget.toAbsolutePath(),
                    Files.size(gifTarget), mp4Target.toAbsolutePath(), Files.size(mp4Target));
        } finally {
            Files.deleteIfExists(gif);
            Files.deleteIfExists(mp4);
            deleteTree(frames);
        }
    }

    /** Removes a folder and everything in it. */
    private static void deleteTree(Path folder) throws IOException {
        try (Stream<Path> entries = Files.walk(folder)) {
            for (var entry : entries.sorted(Comparator.reverseOrder()).toList()) {
                Files.deleteIfExists(entry);
            }
        }
    }
}
