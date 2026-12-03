package com.feuerschvenger.perlinsedge.tools;

/**
 * One image of the showcase: the world it is set in, how the camera sees it and what happens in it. A scene is a
 * script. It names its world, asks for the ground it needs and then sets the player, the creatures, the structures and
 * the panels on the stage it is given, so the image is the same every time the scene is staged.
 */
interface ShowcaseScene {

    /** @return the name of the file the image is written to, without a folder */
    String file();

    /** @return the world the scene is set in, the size of the image, the zoom of the camera and the time of day */
    CaptureSpec world();

    /** @return how many tiles the ground the scene needs reaches from its anchor in each direction */
    int siteRadius();

    /**
     * Sets the scene on the stage: the stage is on a world with no creatures and the player on the anchor.
     *
     * @param stage the hands that place things on the world
     */
    void stage(ShowcaseStage stage);

    /**
     * Opens the panels the scene shows over the world, once the screen of the game has been laid out. Most scenes
     * show only what is always on the screen, so nothing is opened by default.
     *
     * @param screen the screen of the game
     */
    default void present(ShowcaseScreen screen) {
    }
}
