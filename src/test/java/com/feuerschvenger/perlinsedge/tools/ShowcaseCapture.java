package com.feuerschvenger.perlinsedge.tools;

import com.feuerschvenger.perlinsedge.config.AppConfig;
import com.feuerschvenger.perlinsedge.domain.world.model.MapType;
import javafx.scene.image.WritableImage;

import java.util.function.Supplier;

/**
 * Takes the image of a {@link ShowcaseScene}: the world of the scene is generated, a stage is set on the ground the
 * scene asked for, the scene is played out on the stage and the screen of the game is drawn offscreen over it. The map
 * type of the scene is the configured map type from the moment the stage is set until the image is drawn, as in a
 * running game, and the configured one is put back afterwards. Building the stage touches no JavaFX node, drawing the
 * screen must run on the JavaFX application thread.
 */
final class ShowcaseCapture {

    /**
     * Builds the world of a scene and stages the scene on it. The ground is the square of land nearest to the view the
     * camera frames best for the map type of the scene.
     *
     * @param scene the scene
     * @return the stage, holding the world with the scene played out on it
     */
    ShowcaseStage stage(ShowcaseScene scene) {
        return underMapType(scene.world().type(), () -> build(scene));
    }

    /**
     * Draws a scene as the game would show it.
     *
     * @param scene the scene
     * @return the image, as large as the world of the scene says and opaque
     */
    WritableImage render(ShowcaseScene scene) {
        final var spec = scene.world();
        return underMapType(spec.type(), () -> {
            final var screen = new ShowcaseScreen(build(scene), spec);
            scene.present(screen);
            return screen.render();
        });
    }

    /** Generates the world of a scene and plays the scene out on it. */
    private static ShowcaseStage build(ShowcaseScene scene) {
        final var spec = scene.world();
        final var state = new WorldCapture().buildWorld(spec);
        final var map = state.getCurrentMap();
        final var site = ShowcaseSite.find(map, WorldCapture.frameOf(map, spec), scene.siteRadius());
        final var stage = new ShowcaseStage(state, site);
        scene.stage(stage);
        return stage;
    }

    /**
     * Runs an action with a map type configured, as the renderer and the panels pick the biome art from it, and puts
     * the configured map type back afterwards, also when the action fails.
     */
    private static <T> T underMapType(MapType type, Supplier<T> action) {
        final var world = AppConfig.getInstance().world();
        final var previousType = world.getCurrentMapType();
        world.setCurrentMapType(type);
        try {
            return action.get();
        } finally {
            world.setCurrentMapType(previousType);
        }
    }
}
