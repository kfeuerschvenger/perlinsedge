package com.feuerschvenger.perlinsedge.tools;

import com.feuerschvenger.perlinsedge.config.AppConfig;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import javax.imageio.ImageIO;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

/** The frames of the animated hero: numbered, the size of the view, and the same every time. */
class HeroRecorderTest {

    /** How many frames the brief story makes: the pause ends on the tick that sees its time has passed. */
    private static final int BRIEF_FRAMES = 6;

    /** Lists the names of the files of a folder, sorted. */
    private static List<String> names(Path folder) throws IOException {
        try (Stream<Path> entries = Files.list(folder)) {
            return entries.map(entry -> entry.getFileName().toString()).sorted().toList();
        }
    }

    /** A story writes one numbered frame for each frame of the animation it lasts, as large as the view. */
    @Test
    void aStoryWritesOneNumberedFrameForEachFrameItLasts(@TempDir Path folder) throws IOException {
        final var count = new HeroRecorder().capture(HeroStories.brief(), folder);

        assertEquals(BRIEF_FRAMES, count);
        assertEquals(List.of("frame-0001.png", "frame-0002.png", "frame-0003.png", "frame-0004.png",
                "frame-0005.png", "frame-0006.png"), names(folder));
        final var frame = ImageIO.read(folder.resolve("frame-0003.png").toFile());
        assertEquals(HeroScene.WIDTH, frame.getWidth());
        assertEquals(HeroScene.HEIGHT, frame.getHeight());
    }

    /** The same story gives the same frames, byte for byte. */
    @Test
    void theSameStoryGivesTheSameFramesByteForByte(@TempDir Path first, @TempDir Path second) throws IOException {
        new HeroRecorder().capture(HeroStories.brief(), first);
        new HeroRecorder().capture(HeroStories.brief(), second);

        for (var name : names(first)) {
            assertArrayEquals(Files.readAllBytes(first.resolve(name)), Files.readAllBytes(second.resolve(name)),
                    name);
        }
    }

    /** A story that never ends is stopped at the most frames the recorder allows. */
    @Test
    void aStoryThatNeverEndsIsStoppedAtTheMostFramesAllowed(@TempDir Path folder) throws IOException {
        final var recorder = new HeroRecorder(2);
        final var story = HeroStories.endless();

        assertThrows(IllegalStateException.class, () -> recorder.capture(story, folder));
        assertEquals(List.of("frame-0001.png", "frame-0002.png"), names(folder));
    }

    /** A frame that cannot be written is the error of the recording, as it is. */
    @Test
    void aFrameThatCannotBeWrittenIsAnIoError(@TempDir Path folder) throws IOException {
        final var blocker = Files.createFile(folder.resolve("blocker"));
        final var recorder = new HeroRecorder();
        final var story = HeroStories.brief();
        final var frames = blocker.resolve("frames");

        assertThrows(IOException.class, () -> recorder.capture(story, frames));
    }

    /** The map type of the configuration is the one it was before the recording. */
    @Test
    void recordingLeavesTheConfiguredMapTypeAsItWas(@TempDir Path folder) throws IOException {
        final var before = AppConfig.getInstance().world().getCurrentMapType();

        new HeroRecorder().capture(HeroStories.brief(), folder);

        assertEquals(before, AppConfig.getInstance().world().getCurrentMapType());
    }
}
