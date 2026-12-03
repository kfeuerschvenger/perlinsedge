package com.feuerschvenger.perlinsedge.infra.fx.graphics;

import com.feuerschvenger.perlinsedge.app.managers.GameStateManager;
import com.feuerschvenger.perlinsedge.config.AppConfig;
import com.feuerschvenger.perlinsedge.domain.combat.Projectile;
import com.feuerschvenger.perlinsedge.domain.combat.ProjectileProfile;
import com.feuerschvenger.perlinsedge.domain.entities.Player;
import com.feuerschvenger.perlinsedge.domain.entities.creatures.CreatureContext;
import com.feuerschvenger.perlinsedge.domain.pathfinding.CreatureOccupancy;
import com.feuerschvenger.perlinsedge.domain.world.model.Tile;
import com.feuerschvenger.perlinsedge.domain.world.model.TileMap;
import com.feuerschvenger.perlinsedge.domain.world.model.TileType;
import com.feuerschvenger.perlinsedge.ui.view.FxToolkitSupport;
import javafx.scene.canvas.Canvas;
import javafx.scene.image.PixelReader;
import javafx.scene.image.WritableImage;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * What the renderer draws for the shots in flight. Every check compares a frame with a baseline frame of the same
 * renderer, never with a fixed colour, so the result does not depend on how the platform shades the canvas.
 */
class FxRendererProjectileTest {

    private static final int SIDE = 30;
    private static final int MIDDLE = SIDE / 2;
    private static final int WIDTH = 800;
    private static final int HEIGHT = 600;
    /** The fixed step of the game, in seconds. */
    private static final double TICK = 1.0 / 60.0;
    /** The fewest pixels an arrow changes in a frame. */
    private static final int MIN_CHANGED_PIXELS = 30;

    private GameStateManager state;
    private Canvas canvas;
    private FxRenderer renderer;

    @BeforeEach
    void setUp() {
        state = new GameStateManager();
        final TileMap map = new TileMap(SIDE, SIDE);
        for (var x = 0; x < SIDE; x++) {
            for (var y = 0; y < SIDE; y++) {
                map.setTile(x, y, new Tile(x, y, TileType.GRASS));
            }
        }
        state.setCurrentMap(map);
        state.setPlayer(new Player(1, 1));
        final double zoom = AppConfig.getInstance().core().getInitialZoom();
        final FxRenderer[] built = new FxRenderer[1];
        FxToolkitSupport.onFx(() -> {
            canvas = new Canvas(WIDTH, HEIGHT);
            final FxCamera camera = new FxCamera(0, 0, zoom);
            camera.centerOnTile(MIDDLE, MIDDLE, canvas);
            built[0] = new FxRenderer(canvas.getGraphicsContext2D(), camera, state);
            return null;
        });
        renderer = built[0];
    }

    /** Renders a frame at an interpolation factor and returns every pixel of the canvas. */
    private int[] frame(double alpha) {
        return FxToolkitSupport.onFx(() -> {
            renderer.render(alpha, TICK);
            final WritableImage image = canvas.snapshot(null, null);
            final PixelReader reader = image.getPixelReader();
            final int[] pixels = new int[WIDTH * HEIGHT];
            for (var y = 0; y < HEIGHT; y++) {
                for (var x = 0; x < WIDTH; x++) {
                    pixels[y * WIDTH + x] = reader.getArgb(x, y);
                }
            }
            return pixels;
        });
    }

    private static int differing(int[] a, int[] b) {
        var count = 0;
        for (var i = 0; i < a.length; i++) {
            if (a[i] != b[i]) {
                count++;
            }
        }
        return count;
    }

    private Projectile shotFrom(double x, double y, double directionX, double directionY) {
        return new Projectile(state.getPlayer(), x, y, directionX, directionY,
                ProjectileProfile.monsterArrow(1.0, 20.0));
    }

    @Test
    void anArrowInViewIsDrawnAndGoneOnceItEnds() {
        final int[] plain = frame(1.0);

        state.getProjectiles().add(shotFrom(MIDDLE, MIDDLE, 1.0, 0.0));
        final int[] withArrow = frame(1.0);
        state.getProjectiles().clear();
        final int[] after = frame(1.0);

        assertTrue(differing(plain, withArrow) > MIN_CHANGED_PIXELS, "the arrow is drawn");
        assertArrayEquals(plain, after, "nothing of the arrow is left once it is gone");
    }

    @Test
    void anArrowFarOutsideTheViewDrawsNothing() {
        final int[] plain = frame(1.0);

        state.getProjectiles().add(shotFrom(0, SIDE - 1, 1.0, 0.0));

        assertArrayEquals(plain, frame(1.0));
    }

    @Test
    void theArrowIsDrawnBetweenItsLastTwoPositions() {
        final Projectile shot = shotFrom(MIDDLE, MIDDLE, 1.0, 0.0);
        state.getProjectiles().add(shot);
        final var world = new CreatureContext(state.getCurrentMap(), state.getPlayer(), new CreatureOccupancy());
        shot.fly(TICK * 6, world);

        final int[] atStart = frame(0.0);
        final int[] atEnd = frame(1.0);

        assertTrue(differing(atStart, atEnd) > MIN_CHANGED_PIXELS, "the arrow moved between the two frames");
    }

    @Test
    void theArrowPointsTheWayItFlies() {
        state.getProjectiles().add(shotFrom(MIDDLE, MIDDLE, 1.0, 0.0));
        final int[] pointingDownRight = frame(1.0);
        state.getProjectiles().clear();
        state.getProjectiles().add(shotFrom(MIDDLE, MIDDLE, -1.0, 0.0));
        final int[] pointingUpLeft = frame(1.0);

        assertTrue(differing(pointingDownRight, pointingUpLeft) > MIN_CHANGED_PIXELS);
    }
}
