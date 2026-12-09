package com.feuerschvenger.perlinsedge.ui.view;

import com.feuerschvenger.perlinsedge.domain.world.model.MapType;
import com.feuerschvenger.perlinsedge.infra.fx.utils.MenuCaptures;
import javafx.event.ActionEvent;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.control.Button;
import javafx.scene.control.ContentDisplay;
import javafx.scene.control.Label;
import javafx.scene.image.Image;
import javafx.scene.layout.ColumnConstraints;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.Priority;
import javafx.scene.layout.RowConstraints;
import javafx.scene.layout.VBox;

import java.util.function.Consumer;

/**
 * Panel for selecting a map type before starting a new game.
 * Displays a grid of map options as styled buttons.
 */
public final class MapSelectionPanel extends VBox {
    private static final double PANEL_SPACING = 20;
    private static final double GRID_GAP = 20;
    private static final double GRID_PADDING = 20;
    /** Columns of the map grid: the eight map types fill two rows. */
    private static final int GRID_COLUMNS = 4;
    /** The whole of a grid, as the percentage its columns or rows share. */
    private static final double FULL_PERCENT = 100.0;
    private static final double BUTTON_WIDTH = 160;
    private static final double BUTTON_HEIGHT = 36;
    /** The gap between the thumbnail of a card and its name. */
    private static final double CARD_GRAPHIC_GAP = 6;

    private Consumer<MapType> onMapSelected;
    private Runnable onBackAction;

    /** Creates the panel with the captures the game ships, which the cards show above their names. */
    public MapSelectionPanel() {
        this(new MenuCaptures());
    }

    /**
     * Creates the panel with the thumbnails of the given captures. A map type with no thumbnail gets a card with its
     * name only.
     *
     * @param captures the captures the cards show
     */
    public MapSelectionPanel(MenuCaptures captures) {
        setSpacing(PANEL_SPACING); // Spacing between elements in the VBox
        setAlignment(Pos.CENTER); // Center elements horizontally and vertically

        minWidthProperty().bind(prefWidthProperty());
        minHeightProperty().bind(prefHeightProperty());

        getStyleClass().add(UiTheme.PANEL);

        // Title text
        var title = new Label(UiTheme.caps("Select a Map"));
        title.getStyleClass().add(UiTheme.TITLE);

        // Map grid container
        var mapGrid = new GridPane();
        mapGrid.setHgap(GRID_GAP); // Horizontal gap between cells
        mapGrid.setVgap(GRID_GAP); // Vertical gap between cells
        mapGrid.setPadding(new Insets(GRID_PADDING)); // Padding around the grid
        mapGrid.setAlignment(Pos.CENTER); // Center the grid within its allocated space

        // Define responsive column constraints (each column takes an equal share of the width)
        for (var i = 0; i < GRID_COLUMNS; i++) {
            var cc = new ColumnConstraints();
            cc.setHgrow(Priority.ALWAYS); // Allow columns to grow horizontally
            cc.setPercentWidth(FULL_PERCENT / GRID_COLUMNS);
            mapGrid.getColumnConstraints().add(cc);
        }

        // Every map type can be chosen, so a new type shows up here without touching the panel
        final var selectableMaps = MapType.values();

        // Define responsive row constraints (based on number of rows needed)
        var numRows = Math.ceilDiv(selectableMaps.length, GRID_COLUMNS);
        for (var i = 0; i < numRows; i++) {
            var rc = new RowConstraints();
            rc.setVgrow(Priority.ALWAYS); // Allow rows to grow vertically
            rc.setPercentHeight(FULL_PERCENT / numRows);
            mapGrid.getRowConstraints().add(rc);
        }


        var col = 0;
        var row = 0;
        for (MapType mapType : selectableMaps) {
            var mapButton = createMapButton(mapType, captures);
            mapGrid.add(mapButton, col, row);

            mapButton.setOnAction((ActionEvent e) -> {
                if (onMapSelected != null) {
                    onMapSelected.accept(mapType);
                }
            });

            col++;
            if (col >= GRID_COLUMNS) {
                col = 0;
                row++;
            }
        }

        // "Back" button
        var backButton = createMenuButton("Back");
        backButton.setOnAction((ActionEvent e) -> {
            if (onBackAction != null) {
                onBackAction.run();
            }
        });

        getChildren().addAll(title, mapGrid, backButton);

        // Crucial: Allow the GridPane to grow and take all available vertical space in the VBox
        VBox.setVgrow(mapGrid, Priority.ALWAYS);
    }

    /**
     * Creates a styled button for map selection.
     *
     * @param mapType The MapType associated with this button.
     * @param captures The captures, whose thumbnail of the map type is shown above its name when there is one.
     * @return The configured Button.
     */
    private static Button createMapButton(MapType mapType, MenuCaptures captures) {
        var button = new Button(UiTheme.caps(mapType.getDisplayName()));
        button.getStyleClass().add(UiTheme.CARD);
        captures.thumbnail(mapType).ifPresent((Image image) -> {
            button.setGraphic(new CaptureThumbnail(image, button));
            button.setContentDisplay(ContentDisplay.TOP);
            button.setGraphicTextGap(CARD_GRAPHIC_GAP);
            // The card takes the size of its grid cell, not the size of the thumbnail inside it
            button.setMinSize(0, 0);
        });
        // Set maximum width/height so button fills its grid cell
        button.setMaxWidth(Double.MAX_VALUE);
        button.setMaxHeight(Double.MAX_VALUE);
        return button;
    }

    /**
     * Creates a standard menu button.
     * @param text The text for the button.
     * @return The configured Button.
     */
    private static Button createMenuButton(String text) {
        var button = new Button(UiTheme.caps(text));
        button.setPrefWidth(BUTTON_WIDTH);
        button.setPrefHeight(BUTTON_HEIGHT);
        return button;
    }

    public void setOnMapSelected(Consumer<MapType> onMapSelected) {
        this.onMapSelected = onMapSelected;
    }

    public void setOnBackAction(Runnable onBackAction) {
        this.onBackAction = onBackAction;
    }
}
