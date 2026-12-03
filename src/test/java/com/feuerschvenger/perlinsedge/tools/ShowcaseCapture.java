package com.feuerschvenger.perlinsedge.tools;

import com.feuerschvenger.perlinsedge.config.AppConfig;
import javafx.scene.image.WritableImage;

/**
 * Takes the image of a {@link ShowcaseScene}: the world of the scene is generated, a stage is set on the ground the
 * scene asked for, the scene is played out on the stage and the screen of the game is drawn offscreen over it.
 * Building the stage touches no JavaFX node, drawing the screen must run on the JavaFX application thread.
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
        final var spec = scene.world();
        final var state = new WorldCapture().buildWorld(spec);
        final var map = state.getCurrentMap();
        final var site = ShowcaseSite.find(map, WorldCapture.frameOf(map, spec), scene.siteRadius());
        final var stage = new ShowcaseStage(state, site);
        scene.stage(stage);
        return stage;
    }

    /**
     * Draws a scene as the game would show it.
     *
     * @param scene the scene
     * @return the image, as large as the world of the scene says and opaque
     */
    WritableImage render(ShowcaseScene scene) {
        final var spec = scene.world();
        final var stage = stage(scene);
        final var world = AppConfig.getInstance().world();
        final var previousType = world.getCurrentMapType();
        // The renderer and the panels pick the biome art from the configured map type, as they do in a running game
        world.setCurrentMapType(spec.type());
        try {
            final var screen = new ShowcaseScreen(stage, spec);
            scene.present(screen);
            return screen.render();
        } finally {
            world.setCurrentMapType(previousType);
        }
    }
}
