package com.feuerschvenger.perlinsedge.tools;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;

/** The making of the animated hero: it runs from the repository root only, and a failure leaves the old files alone. */
class HeroCaptureTest {

    /** The bytes the files of the showcase hold before a run that fails. */
    private static final byte[] OLD = {1, 2, 3};

    /** The bytes of the files a run would publish. */
    private static final byte[] NEW = {9, 9};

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

    /** A program that cannot even say its version is refused before a frame is drawn or a folder is made. */
    @Test
    void aProgramThatIsNotFfmpegFailsBeforeAnythingIsMade(@TempDir Path root) throws IOException {
        Files.createFile(root.resolve("pom.xml"));
        final var notAProgram = Files.writeString(root.resolve("ffmpeg"), "not a program");
        final var flag = Optional.of(notAProgram.toString());
        final var environment = Map.<String, String>of();

        assertThrows(IOException.class, () -> HeroCapture.write(root, flag, environment));

        assertEquals(List.of("ffmpeg", "pom.xml"), names(root));
    }

    /** A pair that is published replaces both targets, and leaves neither a backup nor a staged file behind. */
    @Test
    void aPairThatIsPublishedReplacesBothTargets(@TempDir Path folder) throws IOException {
        Files.write(folder.resolve("hero.gif"), OLD);
        final var gif = Files.write(folder.resolve("new-gif"), NEW);
        final var mp4 = Files.write(folder.resolve("new-mp4"), NEW);

        HeroCapture.publish(List.of(new HeroCapture.Move(gif, folder.resolve("hero.gif")),
                new HeroCapture.Move(mp4, folder.resolve("hero.mp4"))));

        assertArrayEquals(NEW, Files.readAllBytes(folder.resolve("hero.gif")));
        assertArrayEquals(NEW, Files.readAllBytes(folder.resolve("hero.mp4")));
        assertEquals(List.of("hero.gif", "hero.mp4"), names(folder));
    }

    /** When the second move fails the first target is put back, so the old pair stays together. */
    @Test
    void whenTheSecondMoveFailsTheOldPairStaysIntact(@TempDir Path folder) throws IOException {
        Files.write(folder.resolve("hero.gif"), OLD);
        Files.write(folder.resolve("hero.mp4"), OLD);
        final var gif = Files.write(folder.resolve("new-gif"), NEW);
        final var moves = List.of(new HeroCapture.Move(gif, folder.resolve("hero.gif")),
                new HeroCapture.Move(folder.resolve("never-written"), folder.resolve("hero.mp4")));

        assertThrows(IOException.class, () -> HeroCapture.publish(moves));

        assertArrayEquals(OLD, Files.readAllBytes(folder.resolve("hero.gif")));
        assertArrayEquals(OLD, Files.readAllBytes(folder.resolve("hero.mp4")));
        assertEquals(List.of("hero.gif", "hero.mp4"), names(folder));
    }

    /** When the second move fails and the first target did not exist, the first target is removed again. */
    @Test
    void whenTheSecondMoveFailsAFirstTargetThatWasNewIsRemoved(@TempDir Path folder) throws IOException {
        final var gif = Files.write(folder.resolve("new-gif"), NEW);
        final var moves = List.of(new HeroCapture.Move(gif, folder.resolve("hero.gif")),
                new HeroCapture.Move(folder.resolve("never-written"), folder.resolve("hero.mp4")));

        assertThrows(IOException.class, () -> HeroCapture.publish(moves));

        assertEquals(List.of(), names(folder));
    }

    /** When the first move fails nothing was replaced, so nothing is restored and the old files stay. */
    @Test
    void whenTheFirstMoveFailsTheOldFilesStay(@TempDir Path folder) throws IOException {
        Files.write(folder.resolve("hero.gif"), OLD);
        Files.write(folder.resolve("hero.mp4"), OLD);
        final var mp4 = Files.write(folder.resolve("new-mp4"), NEW);
        final var moves = List.of(new HeroCapture.Move(folder.resolve("never-written"), folder.resolve("hero.gif")),
                new HeroCapture.Move(mp4, folder.resolve("hero.mp4")));

        assertThrows(IOException.class, () -> HeroCapture.publish(moves));

        assertArrayEquals(OLD, Files.readAllBytes(folder.resolve("hero.gif")));
        assertArrayEquals(OLD, Files.readAllBytes(folder.resolve("hero.mp4")));
        assertEquals(List.of("hero.gif", "hero.mp4", "new-mp4"), names(folder));
    }

    /** Every path is removed on its own: a failure on one is added to the error in flight and the rest still go. */
    @Test
    void everyPathIsRemovedOnItsOwnAndFailuresAreAddedToTheError() {
        final var removed = new ArrayList<Path>();
        final var broken = Path.of("broken");
        final HeroCapture.Remover remover = path -> {
            if (path.equals(broken)) {
                throw new IOException("cannot remove " + path);
            }
            removed.add(path);
        };
        final var original = new IOException("the original");

        HeroCapture.discard(List.of(broken, Path.of("after")), original, remover);

        assertEquals(List.of(Path.of("after")), removed);
        assertEquals(1, original.getSuppressed().length);
        assertEquals("cannot remove broken", original.getSuppressed()[0].getMessage());
        assertEquals("the original", original.getMessage());
    }

    /** When the run went well a failure to remove is only logged: nothing is thrown and the rest still go. */
    @Test
    void aFailureToRemoveAfterASuccessfulRunOnlyLogs() {
        final var removed = new ArrayList<Path>();
        final HeroCapture.Remover remover = path -> {
            removed.add(path);
            throw new IOException("cannot remove " + path);
        };

        assertDoesNotThrow(() -> HeroCapture.discard(List.of(Path.of("one"), Path.of("two")), null, remover));

        assertEquals(List.of(Path.of("one"), Path.of("two")), removed);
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
