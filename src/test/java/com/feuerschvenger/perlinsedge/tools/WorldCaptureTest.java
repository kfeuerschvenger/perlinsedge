package com.feuerschvenger.perlinsedge.tools;

import com.feuerschvenger.perlinsedge.config.AppConfig;
import com.feuerschvenger.perlinsedge.domain.world.model.MapType;
import com.feuerschvenger.perlinsedge.domain.world.model.SpawnPoint;
import com.feuerschvenger.perlinsedge.domain.world.model.TileMap;
import com.feuerschvenger.perlinsedge.domain.world.time.DayCycle;
import com.feuerschvenger.perlinsedge.ui.view.FxToolkitSupport;
import javafx.scene.canvas.Canvas;
import org.junit.jupiter.api.Test;

import java.awt.image.BufferedImage;
import java.util.HashSet;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class WorldCaptureTest {

    private static final int WIDTH = 160;
    private static final int HEIGHT = 96;
    private static final long SEED = 4;
    private static final double HOUR_TOLERANCE = 0.01;

    private static CaptureSpec small(MapType type) {
        return CaptureSpec.of(type, SEED).sized(WIDTH, HEIGHT, 1);
    }

    private static BufferedImage render(MapType type) {
        return FxToolkitSupport.onFx(() -> CaptureImages.toBuffered(new WorldCapture().render(small(type))));
    }

    @Test
    void theWorldHasThePlayerOnTheSpawnPointAndCreaturesAsANewGamePlacesThem() {
        final var state = new WorldCapture().buildWorld(small(MapType.DESERT));

        final var spawn = WorldCapture.spawnOf(state.getCurrentMap());
        assertEquals(spawn.x(), state.getPlayer().getCurrentTileX());
        assertEquals(spawn.y(), state.getPlayer().getCurrentTileY());
        assertEquals(SEED, state.getWorldSeed());
        assertFalse(state.getCreatures().isEmpty());
    }

    @Test
    void aMapWithNoSpawnPointIsCapturedFromItsMiddle() {
        final var spawn = WorldCapture.spawnOf(new TileMap(40, 20));

        assertEquals(new SpawnPoint(20, 10), spawn);
    }

    @Test
    void theCameraPutsTheSpawnTileInTheMiddleOfTheCanvas() {
        final var map = new TileMap(300, 300, new SpawnPoint(150, 150));
        final var graphics = AppConfig.getInstance().graphics();

        final var camera = FxToolkitSupport.onFx(
                () -> WorldCapture.cameraOnSpawn(map, new Canvas(WIDTH, HEIGHT), 1.0));

        // The tile (150, 150) is at x = 0 and at y = 300 half tile heights from the origin of the world
        assertEquals(WIDTH / 2.0, camera.getX(), graphics.getTileHalfWidth());
        assertEquals(HEIGHT / 2.0, camera.getY() + 2 * 150 * graphics.getTileHalfHeight(),
                graphics.getTileHalfHeight());
    }

    @Test
    void theRenderIsAsLargeAsAskedAndHoldsMoreThanOneColour() {
        final var image = render(MapType.DENSE_FOREST);

        assertEquals(WIDTH, image.getWidth());
        assertEquals(HEIGHT, image.getHeight());
        final var colours = new HashSet<Integer>();
        for (var y = 0; y < HEIGHT; y++) {
            for (var x = 0; x < WIDTH; x++) {
                colours.add(image.getRGB(x, y));
            }
        }
        assertTrue(colours.size() > 8, "a world is drawn, not a flat fill: " + colours.size());
    }

    @Test
    void theRenderLeavesTheConfiguredMapTypeAsItFoundIt() {
        final var world = AppConfig.getInstance().world();
        final var before = world.getCurrentMapType();
        final var other = before == MapType.TUNDRA ? MapType.DESERT : MapType.TUNDRA;

        render(other);

        assertEquals(before, world.getCurrentMapType());
    }

    @Test
    void theClockIsMovedToTheTimeOfDayAskedFor() {
        final var sky = new DayCycle(AppConfig.getInstance().dayCycle().settings());
        sky.reset();

        WorldCapture.advanceToClock(sky, 10.0);
        assertEquals(10.0, sky.clockHours(), HOUR_TOLERANCE);

        WorldCapture.advanceToClock(sky, 7.5);
        assertEquals(7.5, sky.clockHours(), HOUR_TOLERANCE, "an earlier time is reached on the next day");

        WorldCapture.advanceToClock(sky, 23.5);
        assertEquals(23.5, sky.clockHours(), HOUR_TOLERANCE);
    }

    @Test
    void theSameSpecGivesTheSameImage() {
        final var first = render(MapType.ISLANDS);
        final var second = render(MapType.ISLANDS);

        for (var y = 0; y < HEIGHT; y++) {
            for (var x = 0; x < WIDTH; x++) {
                assertEquals(first.getRGB(x, y), second.getRGB(x, y));
            }
        }
    }
}
