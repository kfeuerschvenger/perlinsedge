package com.feuerschvenger.perlinsedge.tools;

import com.feuerschvenger.perlinsedge.ui.view.FxToolkitSupport;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.Path;
import java.util.Locale;

/**
 * Plays the animated hero and writes every frame of it as a numbered PNG into a folder, which is what the
 * encoder reads.
 * The game is built once and every frame is drawn on the JavaFX thread by a task of its own, so a long run never
 * holds the thread for longer than the toolkit allows a task to.
 */
final class HeroRecorder {

    /** The most frames a run may write by default before it is taken for a story that never ends, 40 seconds. */
    static final int DEFAULT_MAX_FRAMES = 40 * HeroSession.FRAMES_PER_SECOND;

    /** The pattern of the names of the frames, which the encoder reads back by the same pattern. */
    static final String FRAME_PATTERN = "frame-%04d.png";

    /** The most frames a run may write before it is taken for a story that never ends. */
    private final int maxFrames;

    /** Creates a recorder that gives a story {@value #DEFAULT_MAX_FRAMES} frames at most. */
    HeroRecorder() {
        this(DEFAULT_MAX_FRAMES);
    }

    /**
     * Creates a recorder.
     *
     * @param maxFrames the most frames a run may write before it is taken for a story that never ends
     */
    HeroRecorder(int maxFrames) {
        this.maxFrames = maxFrames;
    }

    /**
     * Plays a scene and writes its frames.
     *
     * @param scene  the scene
     * @param folder the folder the frames are written to, which must exist
     * @return how many frames were written
     * @throws IOException           when a frame cannot be written
     * @throws IllegalStateException when the script is not over after the most frames the recorder allows
     */
    int capture(HeroStory scene, Path folder) throws IOException {
        try {
            return ShowcaseCapture.underMapType(scene.world().type(), () -> play(scene, folder));
        } catch (UncheckedIOException e) {
            throw e.getCause();
        }
    }

    /** Builds the game of a scene and writes the frames of it, one task of the JavaFX thread for each. */
    private int play(HeroStory scene, Path folder) {
        final var session = FxToolkitSupport.onFx(() -> new HeroSession(scene,
                new ShowcaseCapture().stage(scene)));
        var frames = 0;
        while (!session.isOver()) {
            if (frames >= maxFrames) {
                throw new IllegalStateException("The story is not over after " + frames + " frames");
            }
            final var image = FxToolkitSupport.onFx(session::nextFrame);
            try {
                CaptureImages.write(image, folder.resolve(String.format(Locale.ROOT, FRAME_PATTERN, frames + 1)));
            } catch (IOException e) {
                throw new UncheckedIOException(e);
            }
            frames++;
        }
        return frames;
    }
}
