package com.feuerschvenger.perlinsedge.tools;

import com.feuerschvenger.perlinsedge.domain.world.model.MapType;
import com.feuerschvenger.perlinsedge.infra.fx.utils.MenuCaptures;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;

import java.util.HashSet;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class CaptureJobTest {

    private static List<CaptureJob> backgrounds() {
        return CaptureJob.menuSet().stream().filter(job -> job.file().startsWith("menu-")).toList();
    }

    @ParameterizedTest
    @EnumSource(MapType.class)
    void everyMapTypeHasAThumbnailJobWithItsSeed(MapType type) {
        final var job = CaptureJob.menuSet().stream()
                .filter(candidate -> candidate.file().equals(MenuCaptures.thumbnailFile(type))).findFirst()
                .orElseThrow();

        assertEquals(type, job.spec().type());
        assertEquals(CaptureJob.seedOf(type), job.spec().seed());
        assertEquals(384, job.spec().outputWidth());
        assertEquals(240, job.spec().outputHeight());
    }

    @Test
    void theBackgroundsAreNumberedFromOneWithNoGapAndFillTheDefaultWindow() {
        final var backgrounds = backgrounds();

        assertTrue(backgrounds.size() >= 2, "the main menu needs at least two views to rotate");
        for (var index = 0; index < backgrounds.size(); index++) {
            assertEquals(MenuCaptures.backgroundFile(index + 1), backgrounds.get(index).file());
            assertEquals(CaptureSpec.DEFAULT_WIDTH, backgrounds.get(index).spec().outputWidth());
            assertEquals(CaptureSpec.DEFAULT_HEIGHT, backgrounds.get(index).spec().outputHeight());
        }
    }

    @Test
    void theBackgroundsShowDifferentMapTypes() {
        final var types = new HashSet<MapType>();
        backgrounds().forEach(job -> types.add(job.spec().type()));

        assertEquals(backgrounds().size(), types.size());
    }
}
