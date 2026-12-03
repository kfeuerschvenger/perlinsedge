package com.feuerschvenger.perlinsedge.tools;

import com.feuerschvenger.perlinsedge.app.managers.GameStateManager;
import com.feuerschvenger.perlinsedge.app.managers.MapManager;
import com.feuerschvenger.perlinsedge.config.AppConfig;
import com.feuerschvenger.perlinsedge.domain.entities.Player;
import com.feuerschvenger.perlinsedge.domain.utils.DamageNumbers;
import com.feuerschvenger.perlinsedge.domain.world.model.SpawnPoint;
import com.feuerschvenger.perlinsedge.domain.world.model.TileMap;
import com.feuerschvenger.perlinsedge.domain.world.time.DayCycle;
import com.feuerschvenger.perlinsedge.domain.world.time.DayCycleSettings;
import com.feuerschvenger.perlinsedge.infra.fx.graphics.FxCamera;
import com.feuerschvenger.perlinsedge.infra.fx.graphics.FxRenderer;
import javafx.scene.SnapshotParameters;
import javafx.scene.canvas.Canvas;
import javafx.scene.image.WritableImage;
import javafx.scene.paint.Color;

import java.util.Random;

/**
 * Renders the world of a {@link CaptureSpec} offscreen with the renderer of the game, so a capture holds exactly what
 * a player sees: the tiles, the water, the resources, the decals, the creatures, the shadows and the lights of the sky
 * at the chosen time of day. Nothing of the interface is drawn, because only the renderer and a canvas take part. Every
 * method that touches JavaFX nodes must run on the JavaFX application thread.
 */
public final class WorldCapture {

    /** The seconds of game time between two frames of the render, which is one frame of a game at 60 per second. */
    private static final double FRAME_SECONDS = 1.0 / 60.0;

    /** How far between two updates the render is, 1 for the position of the last update. */
    private static final double FRAME_ALPHA = 1.0;

    /** The frames drawn before the snapshot, so the caches the renderer builds on the first frame are warm. */
    private static final int WARM_UP_FRAMES = 2;

    /** The colour behind the world, which is the black of the window of the game. */
    private static final Color BACKGROUND = Color.BLACK;

    /**
     * Builds the world of a spec: the map generated for its seed, the player on the spawn point, the creatures of the
     * map type placed as a new game places them, and the sky at the time of day. The shifts of the damage numbers are
     * drawn from a source seeded with the seed of the spec, so the same spec always gives the same world.
     *
     * @param spec what to build
     * @return the state of the world, holding the map, the player and the creatures
     */
    public GameStateManager buildWorld(CaptureSpec spec) {
        final var world = AppConfig.getInstance().world();
        final var previousType = world.getCurrentMapType();
        world.setCurrentMapType(spec.type());
        try {
            final var state = new GameStateManager(new DamageNumbers(new Random(spec.seed())));
            final var maps = new MapManager(state);
            maps.generateNewMap(maps.createMapRequest(spec.type(), spec.seed()));
            final var spawn = spawnOf(state.getCurrentMap());
            state.setPlayer(new Player(spawn.x(), spawn.y()));
            maps.spawnCreatures();
            advanceToClock(state.getDayCycle(), spec.clockHours());
            return state;
        } finally {
            world.setCurrentMapType(previousType);
        }
    }

    /**
     * Gives the tile the camera of a capture is placed on: the spawn point the generator chose, or the middle of the
     * map when it has none.
     *
     * @param map the map
     * @return the tile of the spawn
     */
    public static SpawnPoint spawnOf(TileMap map) {
        return map.getSpawn().orElseGet(() -> new SpawnPoint(map.getWidth() / 2, map.getHeight() / 2));
    }

    /**
     * Renders the world of a spec with the camera centred on the tile {@link #frameOf} chooses.
     *
     * @param spec what to render
     * @return the rendered view, as large as the spec asks and opaque
     */
    public WritableImage render(CaptureSpec spec) {
        final var state = buildWorld(spec);
        final var world = AppConfig.getInstance().world();
        final var previousType = world.getCurrentMapType();
        // The renderer picks the biome art from the configured map type, as it does in a running game
        world.setCurrentMapType(spec.type());
        try {
            return draw(spec, state);
        } finally {
            world.setCurrentMapType(previousType);
        }
    }

    /** Draws the frames of a world on a canvas and takes the snapshot. */
    private static WritableImage draw(CaptureSpec spec, GameStateManager state) {
        final var canvas = new Canvas(spec.width(), spec.height());
        final var center = frameOf(state.getCurrentMap(), spec);
        final var camera = cameraOnTile(center, canvas, spec.zoom());
        final var renderer = new FxRenderer(canvas.getGraphicsContext2D(), camera, state);
        for (var frame = 0; frame < WARM_UP_FRAMES; frame++) {
            renderer.render(FRAME_ALPHA, FRAME_SECONDS);
        }
        final var parameters = new SnapshotParameters();
        parameters.setFill(BACKGROUND);
        return canvas.snapshot(parameters, null);
    }

    /**
     * Chooses the tile a capture is centred on: the tile whose view shows the map type of the spec at its most
     * recognisable, found by scoring the views of a grid of tiles against the profile of the type. The same map and
     * spec always give the same tile.
     *
     * @param map  the map of the world
     * @param spec what the capture shows
     * @return the tile to put in the middle of the view
     */
    static SpawnPoint frameOf(TileMap map, CaptureSpec spec) {
        return new CameraFraming(BiomeProfiles.of(spec.type()), ViewWindow.of(spec)).bestCenter(map);
    }

    /**
     * Places a camera so a tile is in the middle of a canvas.
     *
     * @param center the tile
     * @param canvas the canvas the world is drawn on
     * @param zoom   the camera zoom
     * @return the camera
     */
    static FxCamera cameraOnTile(SpawnPoint center, Canvas canvas, double zoom) {
        final var camera = new FxCamera(0, 0, zoom);
        camera.centerOnTile(center.x(), center.y(), canvas);
        return camera;
    }

    /**
     * Moves the clock of the sky forward to a time of day, wrapping into the next day when the time has passed.
     *
     * @param sky        the clock
     * @param clockHours the time of day on the 24 hour clock
     */
    static void advanceToClock(DayCycle sky, double clockHours) {
        final var settings = sky.settings();
        final var cycle = settings.cycleSeconds();
        final var targetInCycle = settings.dawnSeconds()
                + (clockHours - DayCycleSettings.DAY_START_CLOCK_HOURS) * cycle / DayCycleSettings.HOURS_PER_DAY;
        final var wrapped = targetInCycle - Math.floor(targetInCycle / cycle) * cycle;
        final var ahead = wrapped - sky.secondsIntoCycle();
        sky.advance(ahead >= 0 ? ahead : ahead + cycle);
    }
}
