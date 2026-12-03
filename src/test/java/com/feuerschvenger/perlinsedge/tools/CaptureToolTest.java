package com.feuerschvenger.perlinsedge.tools;

import org.junit.jupiter.api.Test;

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
}
