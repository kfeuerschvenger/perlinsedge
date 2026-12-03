package com.feuerschvenger.perlinsedge.tools;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

/** The command line of the capture tool, which must never overwrite the shipped images by accident. */
class CaptureToolTest {

    @Test
    void withNoFlagsItAsksForNothing() {
        assertEquals(CaptureTool.Selection.NONE, CaptureTool.select(new String[0]));
    }

    @Test
    void theMenuFlagAsksForTheImagesOfTheMenus() {
        assertEquals(CaptureTool.Selection.MENU, CaptureTool.select(new String[]{"--menu"}));
    }

    @Test
    void theShowcaseFlagAsksForTheImagesOfTheShowcase() {
        assertEquals(CaptureTool.Selection.SHOWCASE, CaptureTool.select(new String[]{"--showcase"}));
    }

    @Test
    void typesOrSeedsAskForSingleCaptures() {
        assertEquals(CaptureTool.Selection.CUSTOM, CaptureTool.select(new String[]{"--types=DESERT"}));
        assertEquals(CaptureTool.Selection.CUSTOM, CaptureTool.select(new String[]{"--seeds=3", "--zoom=2"}));
    }

    @Test
    void sizeFlagsAloneAskForNothing() {
        assertEquals(CaptureTool.Selection.NONE, CaptureTool.select(new String[]{"--width=512"}));
    }

    @Test
    void anUnknownFlagIsRejected() {
        assertThrows(IllegalArgumentException.class, () -> CaptureTool.select(new String[]{"--type=DESERT"}));
        assertThrows(IllegalArgumentException.class, () -> CaptureTool.select(new String[]{"--menu=true"}));
        assertThrows(IllegalArgumentException.class, () -> CaptureTool.select(new String[]{"menu"}));
    }

    @Test
    void theMenuFlagCannotBeMixedWithASelection() {
        assertThrows(IllegalArgumentException.class,
                () -> CaptureTool.select(new String[]{"--menu", "--types=DESERT"}));
    }

    @Test
    void theMenuFlagRefusesEveryOtherFlagInsteadOfIgnoringIt() {
        for (var other : new String[]{"--out=x", "--width=512", "--height=512", "--zoom=2", "--hour=9",
                "--downscale=2", "--types=DESERT", "--seeds=3"}) {
            assertThrows(IllegalArgumentException.class, () -> CaptureTool.select(new String[]{"--menu", other}),
                    other);
            assertThrows(IllegalArgumentException.class, () -> CaptureTool.select(new String[]{other, "--menu"}),
                    other);
        }
    }

    @Test
    void theShowcaseFlagRefusesEveryOtherFlagInsteadOfIgnoringIt() {
        for (var other : new String[]{"--menu", "--out=x", "--width=512", "--height=512", "--zoom=2", "--hour=9",
                "--downscale=2", "--types=DESERT", "--seeds=3"}) {
            assertThrows(IllegalArgumentException.class,
                    () -> CaptureTool.select(new String[]{"--showcase", other}), other);
            assertThrows(IllegalArgumentException.class,
                    () -> CaptureTool.select(new String[]{other, "--showcase"}), other);
        }
    }

    @Test
    void theShowcaseFlagTakesNoValueAndCannotBeRepeated() {
        assertThrows(IllegalArgumentException.class, () -> CaptureTool.select(new String[]{"--showcase=true"}));
        assertThrows(IllegalArgumentException.class, () -> CaptureTool.select(new String[]{"showcase"}));
        assertThrows(IllegalArgumentException.class,
                () -> CaptureTool.select(new String[]{"--showcase", "--showcase"}));
    }

    @Test
    void aRepeatedFlagIsRejected() {
        assertThrows(IllegalArgumentException.class,
                () -> CaptureTool.select(new String[]{"--menu", "--menu"}));
        assertThrows(IllegalArgumentException.class,
                () -> CaptureTool.select(new String[]{"--types=DESERT", "--types=SWAMP"}));
    }

    @Test
    void theMenuImagesAreOnlyWrittenFromTheRepositoryRoot(@TempDir Path folder) throws IOException {
        assertThrows(IllegalStateException.class, () -> CaptureTool.requireRepositoryRoot(folder));

        Files.createFile(folder.resolve("pom.xml"));

        assertDoesNotThrow(() -> CaptureTool.requireRepositoryRoot(folder));
    }
}
