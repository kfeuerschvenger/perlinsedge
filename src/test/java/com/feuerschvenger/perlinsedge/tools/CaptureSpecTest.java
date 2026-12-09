package com.feuerschvenger.perlinsedge.tools;

import com.feuerschvenger.perlinsedge.domain.world.model.MapType;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class CaptureSpecTest {

    @Test
    void theDefaultsAreTheDefaultWindowAtTheBaseZoomInTheMorning() {
        final var spec = CaptureSpec.of(MapType.DESERT, 7);

        assertEquals(MapType.DESERT, spec.type());
        assertEquals(7, spec.seed());
        assertEquals(CaptureSpec.DEFAULT_WIDTH, spec.width());
        assertEquals(CaptureSpec.DEFAULT_HEIGHT, spec.height());
        assertEquals(CaptureSpec.DEFAULT_ZOOM, spec.zoom());
        assertEquals(CaptureSpec.DEFAULT_CLOCK_HOURS, spec.clockHours());
        assertEquals(CaptureSpec.DEFAULT_WIDTH, spec.outputWidth());
    }

    @Test
    void theOutputIsTheViewDividedByTheDownscale() {
        final var spec = CaptureSpec.of(MapType.TUNDRA, 1).sized(768, 480, 2);

        assertEquals(384, spec.outputWidth());
        assertEquals(240, spec.outputHeight());
        assertEquals(MapType.TUNDRA, spec.type());
    }

    @Test
    void aDownscaleThatDoesNotDivideTheViewIsRefused() {
        final var spec = CaptureSpec.of(MapType.SWAMP, 1);

        assertThrows(IllegalArgumentException.class, () -> spec.sized(100, 60, 3));
    }

    @Test
    void aViewWithNoAreaIsRefused() {
        final var spec = CaptureSpec.of(MapType.SWAMP, 1);

        assertThrows(IllegalArgumentException.class, () -> spec.sized(0, 60, 1));
    }

    @Test
    void aTimeOutsideTheDayIsRefused() {
        assertThrows(IllegalArgumentException.class,
                () -> new CaptureSpec(MapType.SWAMP, 1, 10, 10, 1.0, 24.0, 1));
        assertThrows(IllegalArgumentException.class,
                () -> new CaptureSpec(MapType.SWAMP, 1, 10, 10, 1.0, Double.NaN, 1));
    }

    @Test
    void aZoomThatIsNotFiniteAndPositiveIsRefused() {
        for (var zoom : new double[]{0.0, -1.0, Double.NaN, Double.POSITIVE_INFINITY, CaptureSpec.MAX_ZOOM + 1}) {
            assertThrows(IllegalArgumentException.class,
                    () -> new CaptureSpec(MapType.SWAMP, 1, 10, 10, zoom, 10.0, 1));
        }
    }

    @Test
    void aMissingTypeIsRefused() {
        assertThrows(NullPointerException.class, () -> CaptureSpec.of(null, 1));
    }
}
