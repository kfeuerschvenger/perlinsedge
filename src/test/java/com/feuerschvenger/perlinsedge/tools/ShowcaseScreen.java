package com.feuerschvenger.perlinsedge.tools;

import com.feuerschvenger.perlinsedge.app.managers.PlayerManager;
import com.feuerschvenger.perlinsedge.config.AppConfig;
import com.feuerschvenger.perlinsedge.domain.crafting.CraftingStation;
import com.feuerschvenger.perlinsedge.domain.utils.GameMode;
import com.feuerschvenger.perlinsedge.infra.fx.graphics.FxCamera;
import com.feuerschvenger.perlinsedge.infra.fx.graphics.FxRenderer;
import com.feuerschvenger.perlinsedge.ui.view.BuildingCostPanel;
import com.feuerschvenger.perlinsedge.ui.view.BuildingPalettePanel;
import com.feuerschvenger.perlinsedge.ui.view.FxMinimapDrawer;
import com.feuerschvenger.perlinsedge.ui.view.HealthBar;
import com.feuerschvenger.perlinsedge.ui.view.InventoryPanel;
import com.feuerschvenger.perlinsedge.ui.view.ItemHotbarPanel;
import com.feuerschvenger.perlinsedge.ui.view.MinimapFrame;
import com.feuerschvenger.perlinsedge.ui.view.UiTheme;
import javafx.event.Event;
import javafx.scene.Scene;
import javafx.scene.SnapshotParameters;
import javafx.scene.canvas.Canvas;
import javafx.scene.image.WritableImage;
import javafx.scene.input.MouseButton;
import javafx.scene.input.MouseEvent;
import javafx.scene.layout.Pane;
import javafx.scene.layout.StackPane;
import javafx.scene.paint.Color;

/**
 * The screen of a running game, drawn offscreen: the canvas the world is drawn on with the minimap over it, and the
 * panels of the game above it, the hearts, the hotbar, the building palette and the inventory. They are the panels of
 * the game itself, laid out where the game lays them, and the world is drawn by the renderer of the game, so the image
 * is what a player sees. Every method must run on the JavaFX application thread.
 */
final class ShowcaseScreen {

    /** Margin between the interface and the edge of the window. */
    private static final double HUD_MARGIN = 12;

    /** Gap between the hearts and the hotbar below them. */
    private static final double HUD_GAP = 6;

    /** Divisor that turns a free span into the offset that centres a node. */
    private static final double CENTER_DIVISOR = 2;

    /** The seconds of one frame of a still, a frame of a game at 60 per second. */
    private static final double FRAME_SECONDS = 1.0 / 60.0;

    /** How far between two updates the frame is, 1 for the position of the last update. */
    private static final double FRAME_ALPHA = 1.0;

    /** The frames drawn before the snapshot, so the caches the renderer builds on its first frame are warm. */
    private static final int WARM_UP_FRAMES = 2;

    /** The scenes are lit on a black window, as the game is. */
    private static final Color BACKGROUND = Color.BLACK;

    /** The stage the screen shows. */
    private final ShowcaseStage stage;

    /** The root of the screen, which the image is taken from. */
    private final StackPane root = new StackPane();

    /** The canvas the world is drawn on. */
    private final Canvas canvas;

    /** The camera over the world. */
    private final FxCamera camera;

    /** Draws the world. */
    private final FxRenderer renderer;

    /** Draws the minimap. */
    private final FxMinimapDrawer minimap;

    /** The frame around the minimap. */
    private final MinimapFrame minimapFrame;

    /** The hearts of the player. */
    private final HealthBar healthBar = new HealthBar();

    /** The hotbar. */
    private final ItemHotbarPanel hotbar = new ItemHotbarPanel();

    /** The palette of the structures, shown while the hammer is in hand. */
    private final BuildingPalettePanel palette;

    /** What the selected structure costs. */
    private final BuildingCostPanel costPanel;

    /** The inventory and the crafting list. */
    private final InventoryPanel inventory;

    /** Whether a frame of a running game has been drawn, after which the caches of the renderer are warm. */
    private boolean drawn;

    /**
     * Builds the screen of a stage, laid out for the size of the capture.
     *
     * @param stage the world the screen shows
     * @param spec  the size of the screen and the zoom of its camera
     */
    ShowcaseScreen(ShowcaseStage stage, CaptureSpec spec) {
        this.stage = stage;
        final var state = stage.state();
        final var config = AppConfig.getInstance();
        canvas = new Canvas(spec.width(), spec.height());
        camera = new FxCamera(spec.width() / CENTER_DIVISOR, spec.height() / CENTER_DIVISOR, spec.zoom());
        renderer = new FxRenderer(canvas.getGraphicsContext2D(), camera, state);

        final var minimapCanvas = new Canvas(config.graphics().getMinimapWidth(), config.graphics().getMinimapHeight());
        minimapFrame = new MinimapFrame(minimapCanvas);
        minimapFrame.setTranslateX(spec.width() - MinimapFrame.outerWidth(minimapCanvas) - HUD_MARGIN);
        minimapFrame.setTranslateY(spec.height() - MinimapFrame.outerHeight(minimapCanvas) - HUD_MARGIN);
        minimap = new FxMinimapDrawer(minimapCanvas, camera, canvas);

        palette = new BuildingPalettePanel(stage.recipes());
        costPanel = new BuildingCostPanel(stage.recipes());
        palette.setCostPanel(costPanel);
        inventory = new InventoryPanel(state);
        inventory.attachHotbar(hotbar);
        inventory.setVisible(false);
        inventory.setManaged(false);

        final var gameLayer = new Pane(canvas, minimapFrame);
        final var uiLayer = new Pane(healthBar, hotbar, palette, costPanel, inventory);
        uiLayer.setPickOnBounds(false);
        bindLayout();
        root.setPrefSize(spec.width(), spec.height());
        root.getChildren().addAll(gameLayer, uiLayer);
        UiTheme.install(new Scene(root, spec.width(), spec.height()));
    }

    /** Lays the panels out where the game lays them, from the bottom of the window up. */
    private void bindLayout() {
        hotbar.layoutXProperty().bind(root.widthProperty().subtract(hotbar.widthProperty()).divide(CENTER_DIVISOR));
        hotbar.layoutYProperty().bind(root.heightProperty().subtract(hotbar.heightProperty()).subtract(HUD_MARGIN));
        healthBar.layoutXProperty().bind(hotbar.layoutXProperty());
        healthBar.layoutYProperty().bind(hotbar.layoutYProperty().subtract(healthBar.heightProperty())
                .subtract(HUD_GAP));
        palette.layoutXProperty().bind(root.widthProperty().subtract(palette.widthProperty()).divide(CENTER_DIVISOR));
        palette.layoutYProperty().bind(healthBar.layoutYProperty().subtract(palette.heightProperty())
                .subtract(HUD_GAP));
        costPanel.setLayoutX(HUD_MARGIN);
        costPanel.layoutYProperty().bind(root.heightProperty().subtract(costPanel.heightProperty())
                .subtract(HUD_MARGIN));
        inventory.layoutXProperty().bind(root.widthProperty().subtract(inventory.widthProperty())
                .divide(CENTER_DIVISOR));
        inventory.layoutYProperty().bind(root.heightProperty().subtract(inventory.heightProperty())
                .divide(CENTER_DIVISOR));
    }

    /**
     * Opens the inventory as the crafting view of a station, the way a click on the station does: the list holds the
     * recipes of that station and the inventory beside it shows what the player carries.
     *
     * @param station the station
     */
    void openCrafting(CraftingStation station) {
        final var state = stage.state();
        state.setCraftingStation(station);
        inventory.setCraftingRecipes(stage.recipes().getItemRecipesFor(station));
        inventory.openStation(station);
        state.setInventoryOpen(true);
        state.setCurrentGameMode(GameMode.INVENTORY_OPEN);
    }

    /**
     * Clicks the recipe at a position of the open crafting list, as a player would, so the information panel shows it.
     * The list is in the order the player sees it, the recipes that can be crafted first.
     *
     * @param index the position in the list, from 0
     * @throws IllegalStateException when no crafting list is open or it has no recipe at that position
     */
    void clickRecipe(int index) {
        root.applyCss();
        root.layout();
        final var list = root.lookup("." + UiTheme.LIST);
        if (list == null) {
            throw new IllegalStateException("No crafting list is open");
        }
        final var cells = list.lookupAll("." + UiTheme.CELL).stream().toList();
        if (index < 0 || index >= cells.size()) {
            throw new IllegalStateException("The crafting list has " + cells.size() + " recipes, not " + (index + 1));
        }
        Event.fireEvent(cells.get(index), new MouseEvent(MouseEvent.MOUSE_CLICKED, 0, 0, 0, 0, MouseButton.PRIMARY,
                1, false, false, false, false, true, false, false, true, false, false, null));
    }

    /**
     * Takes the minimap off the screen, for a scene whose panels would otherwise lie over it at the size of the image.
     */
    void hideMinimap() {
        minimapFrame.setVisible(false);
    }

    /**
     * Shows the palette of the structures over the hotbar, the way the game does while the hammer is in hand. The
     * structure it marks as chosen is the one the stage holds.
     */
    void showBuildingPalette() {
        stage.state().setCurrentGameMode(GameMode.BUILDING_MODE);
        palette.showPalette();
    }

    /** Shows the palette of the structures while the game is in building mode, and hides it otherwise. */
    void syncBuildingPalette() {
        if (stage.state().getCurrentGameMode() == GameMode.BUILDING_MODE) {
            palette.showPalette();
        } else {
            palette.hidePalette();
        }
    }

    /**
     * Builds the manager of the player on the panels of this screen, which it keeps up to date as the game does.
     *
     * @return the manager
     */
    PlayerManager playerManager() {
        return new PlayerManager(stage.state(), healthBar, inventory);
    }

    /**
     * Draws a frame of the screen and takes the image of it, with the camera on the tile of the stage.
     *
     * @return the image of the screen, as large as the capture and opaque
     */
    WritableImage render() {
        return draw(stage.focus().x(), stage.focus().y(), WARM_UP_FRAMES, FRAME_SECONDS);
    }

    /**
     * Draws the next frame of a running game and takes the image of it. The first frame is drawn the way
     * {@link #render()} draws one, so the caches of the renderer are warm, and every later one is drawn once.
     *
     * @param focusX       the column the camera is centred on, which may lie between two tiles
     * @param focusY       the row the camera is centred on, which may lie between two tiles
     * @param frameSeconds the real seconds the frame lasts in the animation, which is what the renderer is told passed
     *                     since the last frame
     * @return the image of the screen, as large as the capture and opaque
     */
    WritableImage nextFrame(double focusX, double focusY, double frameSeconds) {
        final var passes = drawn ? 1 : WARM_UP_FRAMES;
        drawn = true;
        return draw(focusX, focusY, passes, frameSeconds);
    }

    /** Draws the screen with the camera on a point of the map, as many times as asked, and takes its image. */
    private WritableImage draw(double focusX, double focusY, int passes, double frameSeconds) {
        final var state = stage.state();
        final var player = state.getPlayer();
        camera.centerOnTile(focusX, focusY, canvas);
        stage.ghost().ifPresentOrElse(ghost -> renderer.setBuildingPreview(ghost.tileX(), ghost.tileY(),
                ghost.type(), ghost.rotation(), ghost.colour()), renderer::clearBuildingPreview);
        for (var frame = 0; frame < passes; frame++) {
            renderer.render(FRAME_ALPHA, frameSeconds);
        }
        healthBar.updateHealth(player.getHealth(), player.getMaxHealth());
        hotbar.update(player);
        palette.update(player, stage.selectedBuilding(), stage::rotationOf);
        costPanel.update(player, stage.selectedBuilding());
        minimap.updateMap(state.getCurrentMap(), AppConfig.getInstance().world().getCurrentMapType());
        minimap.setPlayerTile(player.getCurrentTileX(), player.getCurrentTileY());
        minimap.draw();
        root.applyCss();
        root.layout();
        final var parameters = new SnapshotParameters();
        parameters.setFill(BACKGROUND);
        return root.snapshot(parameters, null);
    }
}
