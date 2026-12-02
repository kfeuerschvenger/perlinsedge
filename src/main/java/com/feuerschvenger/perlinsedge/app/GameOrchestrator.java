package com.feuerschvenger.perlinsedge.app;

import com.feuerschvenger.perlinsedge.app.managers.BuildingManager;
import com.feuerschvenger.perlinsedge.app.managers.CombatManager;
import com.feuerschvenger.perlinsedge.app.managers.ContainerManager;
import com.feuerschvenger.perlinsedge.app.managers.FaunaDirector;
import com.feuerschvenger.perlinsedge.app.managers.GameStateManager;
import com.feuerschvenger.perlinsedge.app.managers.InteractionManager;
import com.feuerschvenger.perlinsedge.app.managers.InventoryManager;
import com.feuerschvenger.perlinsedge.app.managers.ItemDropManager;
import com.feuerschvenger.perlinsedge.app.managers.ItemHotbarManager;
import com.feuerschvenger.perlinsedge.app.managers.ItemUseManager;
import com.feuerschvenger.perlinsedge.app.managers.MapManager;
import com.feuerschvenger.perlinsedge.app.managers.PlayerManager;
import com.feuerschvenger.perlinsedge.app.managers.ProjectileManager;
import com.feuerschvenger.perlinsedge.app.managers.ResourceManager;
import com.feuerschvenger.perlinsedge.app.managers.StationManager;
import com.feuerschvenger.perlinsedge.config.AppConfig;
import com.feuerschvenger.perlinsedge.config.RecipeManager;
import com.feuerschvenger.perlinsedge.domain.entities.Player;
import com.feuerschvenger.perlinsedge.domain.entities.containers.Container;
import com.feuerschvenger.perlinsedge.domain.entities.items.Item;
import com.feuerschvenger.perlinsedge.domain.utils.GameMode;
import com.feuerschvenger.perlinsedge.domain.utils.Rgba;
import com.feuerschvenger.perlinsedge.domain.world.generation.MapRequest;
import com.feuerschvenger.perlinsedge.domain.world.model.MapType;
import com.feuerschvenger.perlinsedge.domain.world.model.TileMap;
import com.feuerschvenger.perlinsedge.infra.fx.graphics.FxCamera;
import com.feuerschvenger.perlinsedge.infra.fx.graphics.FxRenderer;
import com.feuerschvenger.perlinsedge.infra.fx.input.FxInputHandler;
import com.feuerschvenger.perlinsedge.ui.controller.KeyController;
import com.feuerschvenger.perlinsedge.ui.view.BuildingPalettePanel;
import com.feuerschvenger.perlinsedge.ui.view.DeathOverlay;
import com.feuerschvenger.perlinsedge.ui.view.FxMinimapDrawer;
import com.feuerschvenger.perlinsedge.ui.view.HealthBar;
import com.feuerschvenger.perlinsedge.ui.view.HintLabel;
import com.feuerschvenger.perlinsedge.ui.view.InventoryPanel;
import com.feuerschvenger.perlinsedge.ui.view.ItemHotbarPanel;
import com.feuerschvenger.perlinsedge.ui.view.PauseMenuPanel;
import javafx.application.Platform;
import javafx.scene.canvas.Canvas;
import lombok.extern.slf4j.Slf4j;

import java.util.Objects;
import java.util.Random;

/**
 * Thin coordinator of the game: builds the managers, starts new games and runs the per-frame
 * update and render. The loop, the input handlers and the mode transitions live in
 * {@link GameLoop}, {@link InputWiring} and {@link GameStateTransitions}.
 */
@Slf4j
public class GameOrchestrator {
    /** Frame rate the configured pan speed is tuned for. */
    private static final double PAN_REFERENCE_FRAME_RATE = 60;
    /** Positions of the screen edges in the edge-active flags of the input handler. */
    private static final int EDGE_UP = 0;
    private static final int EDGE_LEFT = 1;
    private static final int EDGE_DOWN = 2;
    private static final int EDGE_RIGHT = 3;

    private final GameStateManager gameState;
    private final BuildingManager buildingManager;
    private final ContainerManager containerManager;
    private final PlayerManager playerManager;
    private final InteractionManager interactionManager;
    private final CombatManager combatManager;
    /** Flies the shots of the world and settles where they end. */
    private final ProjectileManager projectileManager;
    private final InventoryManager inventoryManager;
    private final MapManager mapManager;
    /** Tops up the animals of the world as the player hunts them. */
    private final FaunaDirector faunaDirector;
    private final ItemDropManager itemDropManager;
    private final StationManager stationManager;
    private final ItemHotbarManager itemHotbarManager;
    private final ItemUseManager itemUseManager;
    private final ItemHotbarPanel itemHotbarPanel;
    private final BuildingPalettePanel buildingPalettePanel;
    private final DropKeyHandler dropKeys;
    /** Whether the debug keys F1 to F5 act, which only a launch with the debug flag allows. */
    private final boolean debugKeys;

    private final FxRenderer renderer;
    private final FxCamera camera;
    private final FxInputHandler inputHandler;
    private final FxMinimapDrawer minimapDrawer;
    private final Canvas mainCanvas;
    private final InventoryPanel inventoryPanel;
    private final DeathOverlay deathOverlay;

    /** Draws the seed of every new world. */
    private final Random seedSource = new Random();
    private final GameLoop gameLoop;
    private boolean gameActive;
    /** The map the minimap was last given, so the frame passes the map and its type only when the map is a new one. */
    private TileMap minimapMap;
    /** Interpolation factor of the last frame, reused to draw the paused frame. */
    private double lastAlpha = 1.0;
    private final InputWiring inputWiring;
    private final GameStateTransitions transitions;

    /**
     * Builds the orchestrator and every manager it coordinates.
     *
     * @param view          renderer, camera, input, minimap and main canvas
     * @param panels        the panels the orchestrator feeds and listens to
     * @param gameState     shared state, a new one is created when null
     * @param recipeManager recipes, a new one is created when null
     * @param options       the options of the launch, which decide whether the debug keys work
     */
    public GameOrchestrator(GameView view, GamePanels panels, GameStateManager gameState,
                            RecipeManager recipeManager, LaunchOptions options) {
        this.debugKeys = Objects.requireNonNull(options, "options").debugKeys();
        this.renderer = view.renderer();
        this.camera = view.camera();
        this.inputHandler = view.inputHandler();
        this.minimapDrawer = view.minimapDrawer();
        this.mainCanvas = view.mainCanvas();
        this.inventoryPanel = panels.inventoryPanel();
        this.deathOverlay = panels.deathOverlay();
        this.itemHotbarPanel = panels.itemHotbarPanel();
        this.buildingPalettePanel = panels.buildingPalettePanel();
        final var healthBar = panels.healthBar();
        final var hintLabel = panels.hintLabel();

        this.gameState = gameState != null ? gameState : new GameStateManager();
        RecipeManager recipes = recipeManager != null ? recipeManager : new RecipeManager();
        playerManager = new PlayerManager(this.gameState, healthBar, inventoryPanel);
        combatManager = new CombatManager(this.gameState);
        projectileManager = new ProjectileManager(this.gameState, combatManager);
        inventoryManager = new InventoryManager(this.gameState, inventoryPanel::updateInventoryDisplay, hintLabel::show);
        mapManager = new MapManager(this.gameState);
        faunaDirector = new FaunaDirector(this.gameState);
        var resourceManager = new ResourceManager(this.gameState, hintLabel::show);
        itemDropManager = new ItemDropManager(this.gameState, inventoryPanel::updateInventoryDisplay);
        stationManager = new StationManager(this.gameState, itemDropManager);
        dropKeys = new DropKeyHandler(this.gameState, inventoryPanel::getHoveredOrSelectedSlot,
                inventoryPanel::isStackInHand, itemDropManager);
        containerManager = new ContainerManager();
        buildingManager = new BuildingManager(this.gameState, recipes, containerManager, itemDropManager,
                inventoryPanel::updateInventoryDisplay);
        buildingPalettePanel.setOnBuildingSelected(buildingManager::setSelectedBuildingType);
        buildingManager.setHintSink(hintLabel::show);
        itemUseManager = new ItemUseManager(this.gameState, inventoryPanel::updateInventoryDisplay, hintLabel::show);
        itemHotbarManager = new ItemHotbarManager(this.gameState);

        gameLoop = new GameLoop(this::update, this::render);
        transitions = new GameStateTransitions(this.gameState, buildingManager, containerManager, buildingPalettePanel,
                inventoryPanel, recipes, gameLoop);
        interactionManager = new InteractionManager(this.gameState, buildingManager, resourceManager,
                combatManager, containerManager,
                new InteractionManager.OpenViews(transitions::showOpenContainer, transitions::showStation),
                hintLabel::show);
        transitions.setOnPaused(this::drawPausedFrame);
        inputWiring = new InputWiring(this.gameState, buildingManager, playerManager, interactionManager, view);
    }

    // ==================================================================
    //  Game lifecycle
    // ==================================================================

    /**
     * Starts a new game session with the specified map type.
     *
     * @param selectedMapType The map type to generate for the new game
     */
    public void startNewGame(MapType selectedMapType) {
        log.info("Starting new game with map type: {}", selectedMapType.name());
        leaveGame();

        gameState.resetGameState();
        faunaDirector.clear();
        projectileManager.clear();
        AppConfig.getInstance().world().setCurrentMapType(selectedMapType);

        var newSeed = seedSource.nextLong();
        mapManager.generateNewMap(mapManager.createMapRequest(selectedMapType, newSeed));

        playerManager.initializePlayer();
        mapManager.spawnCreatures();
        faunaDirector.reset();

        initializeGameComponents();
        showMapOnMinimap();
        centerOnPlayer();
        startGameLoop();

        log.info("New game started");
    }

    /**
     * Stops the loop and returns every panel and mode to the state of a fresh game.
     * Called before a new game and when the player goes back to the main menu.
     */
    public void leaveGame() {
        stopGameLoop();
        interactionManager.cancel();
        transitions.resetUi();
        deathOverlay.hide();
        renderer.clearBuildingPreview();
        renderer.invalidateWorldCaches();
    }

    /** Starts the main game loop. */
    public void startGameLoop() {
        gameLoop.start();
        gameActive = true;
    }

    /** Stops the main game loop. */
    public void stopGameLoop() {
        gameLoop.stop();
        gameActive = false;
    }

    /** Resumes the game from the paused state. */
    public void resumeGame() {
        transitions.resumeGame();
    }

    /** Centers the camera on the player position. */
    public void centerOnPlayer() {
        var player = gameState.getPlayer();
        if (player != null) {
            camera.centerOnTile(player.getCurrentTileX(), player.getCurrentTileY(), mainCanvas);
        }
    }

    /** Placeholder for the save feature. */
    public void saveGame() {
        log.info("Saving game is not implemented yet");
    }

    /** Placeholder for the load feature. */
    public void loadGame() {
        log.info("Loading game is not implemented yet");
    }

    /**
     * Links the pause menu so the transitions can show and hide it.
     *
     * @param pauseMenuPanel pause menu view
     */
    public void setPauseMenuPanel(PauseMenuPanel pauseMenuPanel) {
        transitions.setPauseMenuPanel(pauseMenuPanel);
        pauseMenuPanel.setOnResumeAction(this::resumeGame);
        pauseMenuPanel.setOnSaveAction(this::saveGame);
        pauseMenuPanel.setOnLoadAction(this::loadGame);
    }

    // ==================================================================
    //  Wiring
    // ==================================================================

    /** Wires the views, the managers and the callbacks to the game that was just created. */
    private void initializeGameComponents() {
        log.debug("Initializing game components");
        setupInventoryCallbacks();
        inputWiring.registerKeyboard(createKeyController());
        // Ctrl with the wheel zooms in every mode, the plain wheel moves along the item hotbar
        inputWiring.registerWheelInterceptor((deltaY, ctrlDown) -> !gameState.isGameplayInputBlocked()
                && itemHotbarManager.handleWheel(deltaY, ctrlDown));
        inputWiring.registerMouseHandlers();
    }

    /** Connects the item moves of the inventory panel to the game state. */
    private void setupInventoryCallbacks() {
        inventoryPanel.setOnItemDroppedInside((int srcSlot, Container srcContainer, int tgtSlot, Container tgtContainer, Item item) -> {
            containerManager.transferBetweenSlots(srcContainer, srcSlot, tgtContainer, tgtSlot, item);
            Platform.runLater(inventoryPanel::updateInventoryDisplay);
        });

        // The stack leaves the slot it was dragged from and is thrown in front of the player in one step, so a
        // second event for the same stack finds the slot empty and cannot duplicate it
        inventoryPanel.setOnItemDropped((slot, wholeStack) ->
                itemDropManager.dropFromSlot(slot.container(), slot.slot(), wholeStack));

        inventoryPanel.setOnCraftRecipe(inventoryManager::handleCraftRecipe);
    }

    /** Builds the controller that turns key presses into game actions. */
    private KeyController createKeyController() {
        var controller = new KeyController(
                this::handleEscape,
                this::centerOnPlayer,
                this::regenerateMap,
                transitions::toggleInventory,
                itemHotbarManager::handleNumberKey,
                debugKeys
        );
        controller.setDropActions(dropKeys::dropOne, dropKeys::dropStack);
        controller.setUseAction(itemUseManager::useActiveItem);
        controller.setRotateAction(buildingManager::rotateSelected);
        controller.setInputBlocked(gameState::isGameplayInputBlocked);
        return controller;
    }

    /** @return the building manager, for the tests that read the selected piece */
    BuildingManager buildingManager() {
        return buildingManager;
    }

    /**
     * Escape drops the selected building piece while the hammer is in hand, so the next click in the world places
     * nothing and the hammer stays in hand. With no piece selected, and in every other mode, it toggles the pause menu.
     */
    void handleEscape() {
        if (gameState.getCurrentGameMode() == GameMode.BUILDING_MODE
                && buildingManager.getSelectedBuildingType() != null) {
            buildingManager.setSelectedBuildingType(null);
            return;
        }
        transitions.togglePauseMenu();
    }

    /**
     * Tells whether the map key can act now, which is only while a game is running.
     * Every action that changes or shows the world checks this before it touches anything, so on the main menu none of
     * them leaves a trace.
     */
    private boolean isGameRunning(String action) {
        if (!gameActive) {
            log.debug("Ignoring {}: no game is running", action);
        }
        return gameActive;
    }

    /**
     * Replaces the world with a new one of the same type and a new seed, while a game is running. This is what the F4
     * key does. It is the same session, so the time of day, the day number and the fast time carry over to the new
     * map, and only a new game starts a new day. The lights of the old map are gone, and the torch in the player's
     * hand lights the new map as soon as the next frame.
     */
    void regenerateMap() {
        if (!isGameRunning("a map regeneration")) {
            return;
        }
        log.debug("Regenerating current map");
        final MapRequest currentRequest = mapManager.getCurrentRequest();
        rebuildWorld(mapManager.createMapRequest(currentRequest.type(), seedSource.nextLong()));
    }

    /**
     * Replaces the current map while the game keeps running.
     * The sky is not part of the map: the clock of the day and the fast time are kept, and the lights are cleared
     * because they belong to the map that is replaced.
     * The panels, the open container and the modes go back to the fresh-game state, the player is placed on the
     * new map, and only then are the enemies spawned, so they keep their distance from the player's new position.
     * Leaving the game stops the loop and clears the running flag, so the loop is started again whatever happens and
     * the map keys can try again. When the generation throws, the previous world, map type and request are all still
     * in place. When a later step throws, the new map is in place without a player to live on it: the map type is
     * set to match it, the player is removed first, the minimap is shown the new map, and the update and render steps
     * skip a frame that has no map or no player. The mode switches are ignored while there is no player. None of
     * the steps throws a checked exception, so catching the runtime exceptions covers every failure the game can
     * carry on after. An error is not caught, and the loop is still restarted by the finally block.
     * A player who died before a failed rebuild stays dead on the old map with its respawn timer running: the render
     * step draws the death overlay again from the player and the timer on every frame, so the overlay that
     * {@link #leaveGame()} hid comes back with the next frame.
     * This method is package-private as a seam for tests, and it does not check that a game is running: a caller
     * outside the tests must check that first.
     */
    void rebuildWorld(MapRequest request) {
        var rebuilt = false;
        final TileMap previousMap = gameState.getCurrentMap();
        try {
            leaveGame();
            gameState.getClickFeedback().clear();
            // The lights belong to the map that is being replaced
            gameState.getLights().clear();
            // So do the shots in flight over it
            projectileManager.clear();
            // So do the stations, which stand on that map
            gameState.getStations().clear();
            // And the spawn point, which is a bag lying on it
            gameState.setSpawnBag(null);
            mapManager.generateNewMap(request);
            AppConfig.getInstance().world().setCurrentMapType(request.type());
            playerManager.initializePlayer();
            mapManager.spawnCreatures();
            faunaDirector.reset();
            showMapOnMinimap();
            centerOnPlayer();
            rebuilt = true;
        } catch (RuntimeException e) {
            log.error("The map rebuild failed, the game continues so the map keys can try again", e);
            // The map may have been replaced before the step that failed, whichever step it was
            if (gameState.getCurrentMap() != previousMap) {
                // The player goes first: whatever is left to repair may throw, and a player on a map it does not
                // belong to must not survive that
                gameState.setPlayer(null);
                // The animals counted for the old world must not be topped up on the new map
                faunaDirector.clear();
                projectileManager.clear();
                repairAfterReplacedMap(request, e);
            }
            throw e;
        } finally {
            restartLoopAfterRebuild(rebuilt);
        }
    }

    /**
     * Brings the map type and the minimap in step with a map that replaced the old one before the rebuild failed. A
     * failure here is recorded on the failure of the rebuild instead of hiding it.
     */
    private void repairAfterReplacedMap(MapRequest request, Throwable rebuildFailure) {
        try {
            AppConfig.getInstance().world().setCurrentMapType(request.type());
            showMapOnMinimap();
        } catch (RuntimeException e) {
            log.error("The map type and the minimap could not be brought in step with the new map", e);
            rebuildFailure.addSuppressed(e);
        }
    }

    /** Gives the minimap the current map and the map type that picks its colours. */
    private void showMapOnMinimap() {
        final var map = gameState.getCurrentMap();
        minimapMap = map;
        minimapDrawer.updateMap(map, AppConfig.getInstance().world().getCurrentMapType());
    }

    /** Starts the loop again without letting a failure to start it hide the failure of the rebuild. */
    private void restartLoopAfterRebuild(boolean rebuilt) {
        try {
            startGameLoop();
        } catch (RuntimeException e) {
            if (rebuilt) {
                throw e;
            }
            log.error("The game loop could not be restarted after the failed rebuild", e);
        }
    }

    // ==================================================================
    //  Per-frame work
    // ==================================================================

    /**
     * Updates game state with the fixed timestep.
     *
     * @param deltaTime Fixed timestep value (1/60 second)
     */
    void update(double deltaTime) {
        if (gameState.isGamePaused()) {
            return;
        }
        // A rebuild that failed halfway leaves no player or no map, and there is nothing to advance until the next one
        if (gameState.getCurrentMap() == null || gameState.getPlayer() == null) {
            return;
        }

        if (playerManager.handleRespawn(deltaTime)) {
            centerOnPlayer();
        }

        gameState.incrementGameTime(deltaTime);
        // The debug fast time scales only the sky, so cooldowns and animations keep their real pace
        gameState.getDayCycle().advance(deltaTime * AppConfig.getInstance().dayCycle().timeScale());
        handleEdgePanning(deltaTime);
        playerManager.updatePlayer(deltaTime);
        // The hammer in hand is what puts the game in build mode, so any way of changing the slot is covered here
        transitions.syncBuildModeWithHand();
        // The light of the held torch follows the player and the selected item, after the player has moved
        gameState.syncLights(1.0);
        interactionManager.update();
        if (gameState.isPlayerDead()) {
            // Building mode and the inventory cannot stay open under the death screen
            transitions.setGameMode(GameMode.EXPLORATION);
        }
        itemDropManager.update();
        stationManager.update(deltaTime);
        combatManager.updateCreatures(deltaTime);
        // The shots fly after the creatures have moved, so they meet the creatures where they now are
        projectileManager.update(deltaTime);
        faunaDirector.update(deltaTime);

        if (gameState.shouldCenterCamera()) {
            centerOnPlayer();
            gameState.setShouldCenterCamera(false);
        }
    }

    /** Moves the camera while the mouse rests at an edge of the window. */
    private void handleEdgePanning(double deltaTime) {
        boolean[] edgeActive = inputHandler.getEdgeActive();
        double panSpeed = AppConfig.getInstance().core().getPanSpeed() * deltaTime * PAN_REFERENCE_FRAME_RATE;

        if (edgeActive[EDGE_UP]) {  // Up
            camera.pan(0, panSpeed, mainCanvas);
        }
        if (edgeActive[EDGE_LEFT]) {  // Left
            camera.pan(-panSpeed, 0, mainCanvas);
        }
        if (edgeActive[EDGE_DOWN]) {  // Down
            camera.pan(0, -panSpeed, mainCanvas);
        }
        if (edgeActive[EDGE_RIGHT]) {  // Right
            camera.pan(panSpeed, 0, mainCanvas);
        }
    }

    /** Cancels the pending interaction and draws the paused frame with the interpolation of the last frame. */
    private void drawPausedFrame() {
        interactionManager.cancel();
        render(lastAlpha, 0);
    }

    /**
     * Renders the game state.
     *
     * @param alpha Interpolation factor for smooth rendering
     * @param deltaTime Time since last render (seconds)
     */
    void render(double alpha, double deltaTime) {
        if (gameState.getCurrentMap() == null || gameState.getPlayer() == null) {
            return;
        }
        lastAlpha = alpha;
        inputWiring.refreshHover();

        if (gameState.getCurrentGameMode() == GameMode.BUILDING_MODE) {
            int[] mouseTile = gameState.getMouseOverTile();
            Rgba previewColor = buildingManager.getPlacementPreviewColor(mouseTile[0], mouseTile[1]);
            renderer.setBuildingPreview(
                    mouseTile[0],
                    mouseTile[1],
                    buildingManager.getSelectedBuildingType(),
                    buildingManager.getRotation(buildingManager.getSelectedBuildingType()),
                    previewColor
            );
        } else {
            renderer.clearBuildingPreview();
        }

        renderer.render(alpha, deltaTime);
        itemHotbarPanel.update(gameState.getPlayer());
        buildingPalettePanel.update(gameState.getPlayer(), buildingManager.getSelectedBuildingType(),
                buildingManager::getRotation);
        deathOverlay.update(gameState.isPlayerDead(), gameState.getPlayerRespawnTimer());
        // The tile layer is cached inside the drawer, only the player marker and the camera view move per frame, so
        // the map and its type are passed only when the map is a new one
        if (gameState.getCurrentMap() != minimapMap) {
            showMapOnMinimap();
        }
        minimapDrawer.setPlayerTile(gameState.getPlayer().getCurrentTileX(), gameState.getPlayer().getCurrentTileY());
        minimapDrawer.draw();
    }
}
