package com.feuerschvenger.perlinsedge.tools;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.stream.Stream;

/**
 * Makes the animated hero of the documentation: ffmpeg is checked, the scene is played and its frames are written to a
 * temporary folder, ffmpeg encodes them into a GIF and an MP4 in temporary files, and only then are the two moved over
 * the files of the showcase. A failure before that point leaves the old animation untouched. The move is guarded by
 * backups: when the second file cannot be put in place the first is put back, so the old pair stays together, unless
 * the files cannot be restored either, in which case the error says so. A crash of the machine between the two moves
 * can still leave a new GIF beside an old MP4, because no file system moves two files as one. The temporary files and
 * the folder of the frames are removed whatever happens, and a failure to remove them never hides the error that came
 * first.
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

    /** The prefix of the backups of the files a move replaces. */
    private static final String BACKUP_PREFIX = "hero-backup-";

    /**
     * A file ready to be moved over its target.
     *
     * @param from the finished file, which must be in the folder of the target for the move to be a rename
     * @param to   the file it replaces, which may not exist yet
     */
    record Move(Path from, Path to) {
    }

    /** Removes one path, which is what {@link #discard(List, Throwable, Remover)} does for each path it is given. */
    @FunctionalInterface
    interface Remover {

        /**
         * Removes a file or a folder with everything in it, when it exists.
         *
         * @param path what to remove
         * @throws IOException when it cannot be removed
         */
        void remove(Path path) throws IOException;
    }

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
     * @throws IOException           when ffmpeg does not run, a frame or a file cannot be written or ffmpeg fails
     * @throws IllegalStateException when the root holds no {@code pom.xml} or ffmpeg cannot be found
     */
    static void write(Path root, HeroStory story, Optional<String> ffmpegFlag, Map<String, String> environment)
            throws IOException {
        CaptureTool.requireRepositoryRoot(root);
        final var encoder = new HeroEncoder(HeroEncoder.locate(ffmpegFlag, environment), HeroScene.GIF_WIDTH);
        encoder.verify();
        final var leftovers = new ArrayList<Path>();
        try {
            final var folder = Files.createDirectories(root.resolve(CaptureTool.SHOWCASE));
            final var frames = Files.createTempDirectory(Files.createDirectories(root.resolve(WORK)), FRAMES_PREFIX);
            leftovers.add(frames);
            final var gif = Files.createTempFile(folder, TEMPORARY_PREFIX, TEMPORARY_SUFFIX);
            leftovers.add(gif);
            final var mp4 = Files.createTempFile(folder, TEMPORARY_PREFIX, TEMPORARY_SUFFIX);
            leftovers.add(mp4);
            final var count = new HeroRecorder().capture(story, frames);
            encoder.encode(frames, gif, mp4);
            final var gifTarget = folder.resolve(story.file() + ".gif");
            final var mp4Target = folder.resolve(story.file() + ".mp4");
            publish(List.of(new Move(gif, gifTarget), new Move(mp4, mp4Target)));
            LOG.info("{} frames written to {} ({} bytes) and {} ({} bytes)", count, gifTarget.toAbsolutePath(),
                    Files.size(gifTarget), mp4Target.toAbsolutePath(), Files.size(mp4Target));
        } catch (IOException | RuntimeException e) {
            discard(leftovers, e, HeroCapture::deleteTree);
            throw e;
        }
        discard(leftovers, null, HeroCapture::deleteTree);
    }

    /**
     * Moves finished files over their targets as a set: every target that exists is first copied to a backup beside
     * it, the files are moved in order, and when a move fails the targets already replaced are put back from their
     * backups, or removed when they did not exist before. Each move is a rename that replaces its target in one step
     * where the file system can. The backups are removed at the end, whatever happens.
     *
     * @param moves the files and the targets they go to, in the order they are moved
     * @throws IOException when a backup cannot be made or a file cannot be moved, with the failures of the restoring,
     *                     when there are any, added to it as suppressed errors
     */
    static void publish(List<Move> moves) throws IOException {
        final var backups = new ArrayList<Path>();
        try {
            for (var move : moves) {
                backups.add(backUp(move.to()));
            }
            var moved = 0;
            try {
                for (var move : moves) {
                    CaptureTool.move(move.from(), move.to());
                    moved++;
                }
            } catch (IOException | RuntimeException e) {
                restore(moves.subList(0, moved), backups, e);
                throw e;
            }
        } finally {
            discard(backups.stream().filter(Objects::nonNull).toList(), null, Files::deleteIfExists);
        }
    }

    /** Copies a target that exists to a backup beside it, and gives the backup, or null when there is no target. */
    private static Path backUp(Path target) throws IOException {
        if (!Files.isRegularFile(target)) {
            return null;
        }
        final var backup = Files.createTempFile(target.toAbsolutePath().getParent(), BACKUP_PREFIX, TEMPORARY_SUFFIX);
        Files.copy(target, backup, StandardCopyOption.REPLACE_EXISTING);
        return backup;
    }

    /**
     * Puts the targets that were replaced back as they were, each on its own, so one that cannot be restored does not
     * keep the others from it. A target that did not exist before is removed.
     */
    private static void restore(List<Move> replaced, List<Path> backups, Throwable failure) {
        for (var index = 0; index < replaced.size(); index++) {
            final var target = replaced.get(index).to();
            final var backup = backups.get(index);
            try {
                if (backup == null) {
                    Files.deleteIfExists(target);
                } else {
                    CaptureTool.move(backup, target);
                }
            } catch (IOException e) {
                failure.addSuppressed(new IOException("Could not restore " + target.toAbsolutePath(), e));
            }
        }
    }

    /**
     * Removes paths, each on its own, so one that cannot be removed does not keep the others from it. A failure to
     * remove is added to the error that is being thrown as a suppressed error, so it never replaces it, and is only
     * logged when the run went well and there is no error to add it to.
     *
     * @param paths   what to remove
     * @param failure the error that is being thrown, or null when the run succeeded
     * @param remover removes one path
     */
    static void discard(List<Path> paths, Throwable failure, Remover remover) {
        for (var path : paths) {
            try {
                remover.remove(path);
            } catch (IOException e) {
                if (failure == null) {
                    LOG.warn("Could not remove {}: {}", path.toAbsolutePath(), e.getMessage());
                } else {
                    failure.addSuppressed(e);
                }
            }
        }
    }

    /**
     * Removes a file, or a folder and everything in it. Every entry is tried even when one fails, and the first
     * failure is thrown with the others added to it.
     */
    private static void deleteTree(Path path) throws IOException {
        if (!Files.exists(path)) {
            return;
        }
        IOException failure = null;
        try (Stream<Path> entries = Files.walk(path)) {
            for (var entry : entries.sorted(Comparator.reverseOrder()).toList()) {
                try {
                    Files.deleteIfExists(entry);
                } catch (IOException e) {
                    if (failure == null) {
                        failure = e;
                    } else {
                        failure.addSuppressed(e);
                    }
                }
            }
        }
        if (failure != null) {
            throw failure;
        }
    }
}
