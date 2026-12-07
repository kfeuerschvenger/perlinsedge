package com.feuerschvenger.perlinsedge.tools;

import com.feuerschvenger.perlinsedge.app.managers.GameStateManager;
import com.feuerschvenger.perlinsedge.app.managers.PlayerManager;
import com.feuerschvenger.perlinsedge.domain.entities.Player;
import com.feuerschvenger.perlinsedge.domain.world.model.SpawnPoint;
import com.feuerschvenger.perlinsedge.domain.world.model.TileType;
import com.feuerschvenger.perlinsedge.ui.view.FxToolkitSupport;
import com.feuerschvenger.perlinsedge.ui.view.HealthBar;
import com.feuerschvenger.perlinsedge.ui.view.InventoryPanel;

import java.util.function.Consumer;

/** Builds small games for the tests of the animated hero, on a flat map of grass, and plays scripts in them. */
final class HeroGames {

    /** The width and the height of the map of a test game, in tiles. */
    static final int MAP_SIZE = 40;

    /** The tile the stage of a test game is built around. */
    static final SpawnPoint ANCHOR = new SpawnPoint(20, 20);

    /** The most ticks a script is played for in a test, which is 30 seconds of game time. */
    private static final int MAX_TICKS = 30 * HeroSession.FRAMES_PER_SECOND * HeroSession.STEPS_PER_FRAME;

    /** Not instantiable: the class only holds helpers. */
    private HeroGames() {
    }

    /**
     * Starts a game on a flat map of grass with a player on the anchor and no creatures.
     *
     * @param setup sets the stage up before the game starts
     * @return the game
     */
    static HeroGame start(Consumer<ShowcaseStage> setup) {
        return FxToolkitSupport.onFx(() -> {
            final var state = new GameStateManager();
            state.setCurrentMap(Maps.filled(MAP_SIZE, MAP_SIZE, TileType.GRASS));
            state.setPlayer(new Player(ANCHOR.x(), ANCHOR.y()));
            final var stage = new ShowcaseStage(state, ANCHOR);
            setup.accept(stage);
            return new HeroGame(stage, new PlayerManager(state, new HealthBar(), new InventoryPanel(state)));
        });
    }

    /**
     * Plays a script in a game until it is over, with the same step the animation uses.
     *
     * @param game   the game
     * @param script the script
     * @return the seconds of game time the script took
     * @throws IllegalStateException when the script is not over after 30 seconds of game time
     */
    static double play(HeroGame game, HeroScript script) {
        return FxToolkitSupport.onFx(() -> {
            var ticks = 0;
            while (!script.isOver()) {
                if (ticks++ >= MAX_TICKS) {
                    throw new IllegalStateException("The script is not over after " + ticks + " ticks");
                }
                script.tick(game, HeroSession.STEP_SECONDS);
                game.tick(HeroSession.STEP_SECONDS);
            }
            return script.playedSeconds();
        });
    }

    /**
     * Steps a game for a number of ticks with no script.
     *
     * @param game  the game
     * @param ticks how many ticks
     */
    static void tick(HeroGame game, int ticks) {
        FxToolkitSupport.onFx(() -> {
            for (var tick = 0; tick < ticks; tick++) {
                game.tick(HeroSession.STEP_SECONDS);
            }
            return null;
        });
    }
}
