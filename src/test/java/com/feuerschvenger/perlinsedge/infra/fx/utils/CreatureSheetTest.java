package com.feuerschvenger.perlinsedge.infra.fx.utils;

import com.feuerschvenger.perlinsedge.domain.entities.Player;
import com.feuerschvenger.perlinsedge.domain.entities.creatures.Animal;
import com.feuerschvenger.perlinsedge.domain.entities.creatures.Creature;
import com.feuerschvenger.perlinsedge.domain.entities.creatures.CreatureAction;
import com.feuerschvenger.perlinsedge.domain.entities.creatures.CreatureContext;
import com.feuerschvenger.perlinsedge.domain.entities.creatures.Species;
import com.feuerschvenger.perlinsedge.domain.entities.creatures.TerrainGrid;
import com.feuerschvenger.perlinsedge.domain.pathfinding.CreatureOccupancy;
import com.feuerschvenger.perlinsedge.domain.strategies.CreatureMovementStrategy;
import com.feuerschvenger.perlinsedge.domain.world.model.TileType;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;

import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import java.io.IOException;
import java.io.InputStream;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** The sheet of each species: which species have one, which row shows each pose, and that the art fits the rows. */
class CreatureSheetTest {

    private static final double STEP = 1.0 / 60.0;
    private static final double TILE_FRACTION = 0.3;

    @Test
    void everySpeciesButTheSlimeHasASheetAndTheSlimeKeepsItsStrip() {
        for (Species species : Species.values()) {
            assertEquals(species != Species.SLIME, CreatureSheet.of(species).isPresent(), species.name());
        }
    }

    @Test
    void theSkeletonStandsWalksOnAlternatingLegsAndDrawsTheBowOnAStrike() {
        final var sheet = CreatureSheet.SKELETON;

        assertEquals(0, sheet.row(new CreaturePose(CreatureAction.IDLE, 0, false)));
        assertEquals(1, sheet.row(new CreaturePose(CreatureAction.MOVE, 0, false)));
        assertEquals(2, sheet.row(new CreaturePose(CreatureAction.MOVE, 1, false)));
        assertEquals(3, sheet.row(new CreaturePose(CreatureAction.STRIKE, 1, false)));
    }

    @Test
    void theBoarChargesWhenItRushesAndWhenItStrikesAndWalksOtherwise() {
        final var sheet = CreatureSheet.BOAR;

        assertEquals(3, sheet.row(new CreaturePose(CreatureAction.RUSH, 0, false)));
        assertEquals(3, sheet.row(new CreaturePose(CreatureAction.STRIKE, 0, false)));
        assertEquals(1, sheet.row(new CreaturePose(CreatureAction.MOVE, 0, false)));
        assertEquals(2, sheet.row(new CreaturePose(CreatureAction.MOVE, 1, false)));
    }

    @Test
    void theMimicHopsWhenItMovesAndBitesWhenItStrikes() {
        final var sheet = CreatureSheet.MIMIC;

        assertEquals(0, sheet.row(new CreaturePose(CreatureAction.IDLE, 0, false)));
        assertEquals(1, sheet.row(new CreaturePose(CreatureAction.MOVE, 1, false)));
        assertEquals(1, sheet.row(new CreaturePose(CreatureAction.RUSH, 0, false)));
        assertEquals(2, sheet.row(new CreaturePose(CreatureAction.STRIKE, 0, false)));
    }

    @Test
    void theRabbitHopsOnAlternatingFramesAndAFrogHopsOnOne() {
        assertEquals(1, CreatureSheet.RABBIT.row(new CreaturePose(CreatureAction.RUSH, 0, false)));
        assertEquals(2, CreatureSheet.RABBIT.row(new CreaturePose(CreatureAction.MOVE, 1, false)));
        assertEquals(0, CreatureSheet.RABBIT.row(new CreaturePose(CreatureAction.IDLE, 1, false)));
        assertEquals(1, CreatureSheet.FROG.row(new CreaturePose(CreatureAction.MOVE, 1, false)));
        assertEquals(0, CreatureSheet.FROG.row(new CreaturePose(CreatureAction.IDLE, 0, false)));
    }

    @Test
    void theDuckSwimsOnWaterStandsOnLandAndFlapsWhenItFlees() {
        final var sheet = CreatureSheet.DUCK;

        assertEquals(0, sheet.row(new CreaturePose(CreatureAction.MOVE, 0, false)));
        assertEquals(1, sheet.row(new CreaturePose(CreatureAction.IDLE, 0, true)));
        assertEquals(1, sheet.row(new CreaturePose(CreatureAction.MOVE, 1, true)));
        assertEquals(2, sheet.row(new CreaturePose(CreatureAction.RUSH, 0, true)));
        assertEquals(2, sheet.row(new CreaturePose(CreatureAction.RUSH, 0, false)));
    }

    @ParameterizedTest
    @EnumSource(CreatureSheet.class)
    void everyPoseOfEverySheetPicksARowThatExists(CreatureSheet sheet) {
        for (CreatureAction action : CreatureAction.values()) {
            for (int stride = 0; stride < 2; stride++) {
                final int afloat = sheet.row(new CreaturePose(action, stride, true));
                final int ashore = sheet.row(new CreaturePose(action, stride, false));
                assertTrue(afloat >= 0 && afloat < sheet.poses(), sheet + " picks row " + afloat);
                assertTrue(ashore >= 0 && ashore < sheet.poses(), sheet + " picks row " + ashore);
            }
        }
    }

    @ParameterizedTest
    @EnumSource(CreatureSheet.class)
    void theDrawnArtIsTwoColumnsWideAndHasOneRowForEachPose(CreatureSheet sheet) throws IOException {
        final String path = AssetPaths.entitySheet(sheet.file());
        try (InputStream in = CreatureSheetTest.class.getResourceAsStream(path)) {
            assertNotNull(in, path + " is missing");
            final BufferedImage image = ImageIO.read(in);

            assertEquals(0, image.getWidth() % CreatureSheet.COLUMNS, path + " is not two whole columns");
            assertEquals(0, image.getHeight() % sheet.poses(), path + " is not " + sheet.poses() + " whole rows");
        }
    }

    /** A rabbit that walks a fixed share of a tile in every update. */
    private static final class Walker extends Animal {
        private Walker() {
            super(5, 5, Species.RABBIT, new CreatureMovementStrategy() {
                @Override
                public void updateMovement(Creature self, double deltaTime, CreatureContext context) {
                    self.setPosX(self.getPosX() + TILE_FRACTION);
                }
            });
        }
    }

    @Test
    void theLegsAlternateWithTheDistanceWalkedAndNotWithTime() {
        final var animal = new Walker();
        final var context = new CreatureContext(TerrainGrid.filled(11, 11, TileType.GRASS), new Player(0, 0),
                new CreatureOccupancy());
        final int[] strides = new int[4];

        for (int i = 0; i < strides.length; i++) {
            animal.update(STEP, context);
            strides[i] = CreaturePose.of(animal, false).stride();
        }

        // 0.3, 0.6, 0.9 and 1.2 tiles walked, two strides to the tile
        assertEquals(0, strides[0]);
        assertEquals(1, strides[1]);
        assertEquals(1, strides[2]);
        assertEquals(0, strides[3]);
    }
}
