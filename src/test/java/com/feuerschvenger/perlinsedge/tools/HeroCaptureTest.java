package com.feuerschvenger.perlinsedge.tools;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;

/** The making of the animated hero: it runs from the repository root only, and a failure leaves the old files alone. */
class HeroCaptureTest {

    /** The bytes the files of the showcase hold before a run that fails. */
    private static final byte[] OLD = {1, 2, 3};

    /** Lists the names of the entries of a folder, sorted. */
    private static List<String> names(Path folder) throws IOException {
        try (Stream<Path> entries = Files.list(folder)) {
            return entries.map(entry -> entry.getFileName().toString()).sorted().toList();
        }
    }

    /** Gives the program of the running JVM, which stands in for an ffmpeg that fails. */
    private static String failingProgram() {
        return ProcessHandle.current().info().command().orElseThrow();
    }

    /** A folder that holds no pom.xml is refused before anything is made. */
    @Test
    void aFolderThatIsNotTheRepositoryRootIsRefusedBeforeAnythingIsMade(@TempDir Path folder) throws IOException {
        final var flag = Optional.of(failingProgram());
        final var environment = Map.<String, String>of();

        assertThrows(IllegalStateException.class, () -> HeroCapture.write(folder, flag, environment));

        assertEquals(List.of(), names(folder));
    }

    /** Without ffmpeg the run stops before it plays a frame, and makes no folder. */
    @Test
    void withoutFfmpegTheRunStopsBeforeItMakesAnyFolder(@TempDir Path root) throws IOException {
        Files.createFile(root.resolve("pom.xml"));
        final var none = Optional.<String>empty();
        final var environment = Map.<String, String>of();

        assertThrows(IllegalStateException.class, () -> HeroCapture.write(root, none, environment));

        assertEquals(List.of("pom.xml"), names(root));
    }

    /** When ffmpeg fails the files of the showcase are as they were, and no temporary file or folder is left. */
    @Test
    void whenFfmpegFailsTheOldFilesAreLeftAloneAndNothingIsLeftBehind(@TempDir Path root) throws IOException {
        Files.createFile(root.resolve("pom.xml"));
        final var showcase = Files.createDirectories(root.resolve(CaptureTool.SHOWCASE));
        Files.write(showcase.resolve("brief.gif"), OLD);
        Files.write(showcase.resolve("brief.mp4"), OLD);
        final var flag = Optional.of(failingProgram());
        final var environment = Map.<String, String>of();
        final var story = HeroStories.brief();

        assertThrows(IOException.class, () -> HeroCapture.write(root, story, flag, environment));

        assertArrayEquals(OLD, Files.readAllBytes(showcase.resolve("brief.gif")));
        assertArrayEquals(OLD, Files.readAllBytes(showcase.resolve("brief.mp4")));
        assertEquals(List.of("brief.gif", "brief.mp4"), names(showcase));
        try (Stream<Path> work = Files.list(root.resolve("docs").resolve("private").resolve("assets-raw"))) {
            assertFalse(work.findAny().isPresent(), "the frames are removed");
        }
    }
}
