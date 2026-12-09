package com.feuerschvenger.perlinsedge.tools;

import java.awt.image.BufferedImage;

/**
 * A run of the animated hero: the game is stepped by a fixed amount of time, the script and the camera move with it,
 * and every frame is the screen of the game drawn offscreen. Nothing in the run reads the clock of the machine, the
 * drops of the resources and the shifts of the damage numbers come from seeded sources, and the effects of the screen
 * move with the game clock, which the steps advance, so the same scene gives the same frames in every run. The
 * renderer is told each frame lasted {@value #FRAME_SECONDS} seconds, the real time between two frames of the
 * animation. Every method must run on the JavaFX application thread, with the map type of the scene configured.
 */
final class HeroSession {

    /** How many frames of the animation make a second. */
    static final int FRAMES_PER_SECOND = 25;

    /**
     * How many steps of the game are taken for each frame, so the game runs at a small fixed step.
     */
    static final int STEPS_PER_FRAME = 2;

    /** The seconds of game time of one step, the same for every step. */
    static final double STEP_SECONDS = 1.0 / (FRAMES_PER_SECOND * STEPS_PER_FRAME);

    /** The seconds one frame of the animation lasts, which is what the renderer is told passed between two frames. */
    static final double FRAME_SECONDS = 1.0 / FRAMES_PER_SECOND;

    /** The scene that is played. */
    private final HeroStory scene;

    /** The screen the frames are drawn on. */
    private final ShowcaseScreen screen;

    /** The game that is stepped. */
    private final HeroGame game;

    /** What happens in the game. */
    private final HeroScript script;

    /** Where the screen looks. */
    private final HeroCamera camera;

    /**
     * Starts a run of a scene.
     *
     * @param scene the scene, which says what happens
     * @param stage the stage the scene was set on
     */
    HeroSession(HeroStory scene, ShowcaseStage stage) {
        this.scene = scene;
        this.screen = new ShowcaseScreen(stage, scene.world());
        this.game = new HeroGame(stage, screen.playerManager());
        this.script = scene.script();
        this.camera = new HeroCamera(stage.focus().x(), stage.focus().y());
    }

    /** @return the game that is stepped */
    HeroGame game() {
        return game;
    }

    /** @return the script that plays in the game */
    HeroScript script() {
        return script;
    }

    /** @return true once the script is over, which is when no more frames are wanted */
    boolean isOver() {
        return script.isOver();
    }

    /**
     * Steps the game for one frame and draws it.
     *
     * @return the image of the frame, as large as the view of the scene
     * @throws IllegalStateException when the frame is not the size of the view, which happens when a panel is wider
     *                               than the view and stretches the screen, and would make a frame that does not fit
     *                               the ones before it
     */
    BufferedImage nextFrame() {
        for (var step = 0; step < STEPS_PER_FRAME; step++) {
            script.tick(game, STEP_SECONDS);
            game.tick(STEP_SECONDS);
            camera.follow(game, STEP_SECONDS);
        }
        screen.syncBuildingPalette();
        final var frame = CaptureImages.toBuffered(screen.nextFrame(camera.x(), camera.y(), FRAME_SECONDS));
        final var view = scene.world();
        if (frame.getWidth() != view.width() || frame.getHeight() != view.height()) {
            throw new IllegalStateException("The frame is " + frame.getWidth() + "x" + frame.getHeight()
                    + " and the view " + view.width() + "x" + view.height());
        }
        return frame;
    }
}
