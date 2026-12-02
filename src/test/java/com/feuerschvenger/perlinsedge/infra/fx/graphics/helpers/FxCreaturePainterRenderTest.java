package com.feuerschvenger.perlinsedge.infra.fx.graphics.helpers;

import com.feuerschvenger.perlinsedge.domain.entities.creatures.Creature;
import com.feuerschvenger.perlinsedge.domain.entities.creatures.CreatureFactory;
import com.feuerschvenger.perlinsedge.domain.entities.creatures.Species;
import com.feuerschvenger.perlinsedge.infra.fx.graphics.ShadowList;
import com.feuerschvenger.perlinsedge.infra.fx.utils.CreatureSheet;
import com.feuerschvenger.perlinsedge.infra.fx.utils.FxColors;
import com.feuerschvenger.perlinsedge.ui.view.CanvasProbe;
import com.feuerschvenger.perlinsedge.ui.view.FxToolkitSupport;
import javafx.scene.image.Image;
import javafx.scene.paint.Color;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Renders every species through the painter into a small canvas. A sheet frame is told from the stand-in circle by
 * painting the same creature again with the frame withheld: the circle is filled with the colour of the creature, which
 * no sprite uses, and the frame paints its opaque pixels and nothing else. No translucent layer is involved, so there
 * is no lit baseline to compare against.
 */
class FxCreaturePainterRenderTest {

    private static final int SIZE = 160;
    private static final int ANCHOR_X = SIZE / 2;
    private static final int ANCHOR_Y = SIZE / 2;
    private static final double ZOOM = 1.0;
    private static final int ALPHA_SHIFT = 24;
    private static final int ART_SCALE = 2;
    private static final int HALF_TILE_HEIGHT = 16;
    /** Share of the expected pixel count a pipeline may be off by at the edges of a scaled image. */
    private static final double EDGE_TOLERANCE = 0.05;
    /** Colour tolerance when looking for the fill of the stand-in circle. */
    private static final int FILL_TOLERANCE = 8;
    /** Fewest pixels of its fill a stand-in circle shows. */
    private static final int MIN_FILL_PIXELS = 100;

    private static CanvasProbe draw(CreatureArt art, Creature creature, Image frame) {
        return CanvasProbe.render(SIZE, SIZE, gc -> {
            gc.setImageSmoothing(false);
            art.draw(gc, ANCHOR_X, ANCHOR_Y, ZOOM, creature, frame, 0.0);
        });
    }

    private static int opaquePixels(Image frame) {
        return FxToolkitSupport.onFx(() -> {
            final var reader = frame.getPixelReader();
            int count = 0;
            for (int y = 0; y < (int) frame.getHeight(); y++) {
                for (int x = 0; x < (int) frame.getWidth(); x++) {
                    if ((reader.getArgb(x, y) >>> ALPHA_SHIFT) != 0) {
                        count++;
                    }
                }
            }
            return count;
        });
    }

    @ParameterizedTest
    @EnumSource(value = Species.class, mode = EnumSource.Mode.EXCLUDE, names = "SLIME")
    void everySheetSpeciesDrawsItsSheetFrameAndNotTheStandInCircle(Species species) {
        final Creature creature = CreatureFactory.create(species, 5, 5);
        final CreatureArt art = FxCreaturePainter.artOf(species);

        final Image frame = art.frame(creature, false);
        final CanvasProbe sprite = draw(art, creature, frame);
        final CanvasProbe circle = draw(art, creature, null);

        assertNotNull(frame, species + " has no sheet frame");
        // Every opaque pixel of the frame lands as ART_SCALE squared screen pixels, and nothing else is painted
        final double expected = opaquePixels(frame) * ART_SCALE * ART_SCALE;
        assertEquals(expected, sprite.painted(), expected * EDGE_TOLERANCE, species + " is not its frame");
        // The circle is filled with the colour of its species, which no sprite uses
        final Color fill = FxColors.toFx(CreatureSheet.of(species).orElseThrow().fallbackColor());
        assertTrue(circle.near(fill, FILL_TOLERANCE) > MIN_FILL_PIXELS, species + " has no stand-in circle to tell");
        assertEquals(0, sprite.near(fill, FILL_TOLERANCE), species + " was drawn as the stand-in circle");
    }

    @ParameterizedTest
    @EnumSource(value = Species.class, mode = EnumSource.Mode.EXCLUDE, names = "SLIME")
    void theFrameStandsOnTheTileCentreWithItsFeetOnTheBottomRow(Species species) {
        final Creature creature = CreatureFactory.create(species, 5, 5);
        final CreatureArt art = FxCreaturePainter.artOf(species);

        final Image frame = art.frame(creature, false);
        final CanvasProbe sprite = draw(art, creature, frame);

        final int feetY = ANCHOR_Y + HALF_TILE_HEIGHT;
        assertTrue(sprite.painted(0, 0, SIZE, feetY) > 0, species + " paints above its feet");
        assertEquals(0, sprite.painted(0, feetY, SIZE, SIZE), species + " paints below the tile centre");
        final int halfWidth = (int) frame.getWidth() * ART_SCALE / 2;
        assertEquals(sprite.painted(), sprite.painted(ANCHOR_X - halfWidth, 0, ANCHOR_X + halfWidth, SIZE),
                species + " is not centred on its tile");
    }

    @Test
    void theSlimeKeepsItsStripAndIsDrawnWithoutAnotherFrame() {
        final Creature slime = CreatureFactory.create(Species.SLIME, 5, 5);
        final CreatureArt art = FxCreaturePainter.artOf(Species.SLIME);

        assertNull(art.frame(slime, false));
        assertTrue(draw(art, slime, null).painted() > 0);
    }

    @ParameterizedTest
    @EnumSource(Species.class)
    void everySpeciesHasAnArtThatCastsAShadow(Species species) {
        final Creature creature = CreatureFactory.create(species, 5, 5);
        final CreatureArt art = FxCreaturePainter.artOf(species);
        final ShadowList shadows = new ShadowList();

        art.addShadow(shadows, ANCHOR_X, ANCHOR_Y, ZOOM, creature, art.frame(creature, false), 0.0);

        assertEquals(1, shadows.size());
    }

    @ParameterizedTest
    @EnumSource(value = Species.class, mode = EnumSource.Mode.EXCLUDE, names = "SLIME")
    void theShadowIsCastFromTheFrameThatIsDrawnAndStandsOnItsFeet(Species species) {
        final Creature creature = CreatureFactory.create(species, 5, 5);
        final CreatureArt art = FxCreaturePainter.artOf(species);
        final Image frame = art.frame(creature, false);
        final ShadowList shadows = new ShadowList();

        art.addShadow(shadows, ANCHOR_X, ANCHOR_Y, ZOOM, creature, frame, 0.0);

        assertNotNull(shadows.silhouette(0));
        assertEquals((int) frame.getWidth(), shadows.silhouette(0).width());
        assertEquals(ANCHOR_Y + HALF_TILE_HEIGHT, shadows.centreY(0), 1e-9);
    }
}
