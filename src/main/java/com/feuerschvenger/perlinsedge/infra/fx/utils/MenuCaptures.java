package com.feuerschvenger.perlinsedge.infra.fx.utils;

import com.feuerschvenger.perlinsedge.domain.world.model.MapType;
import javafx.scene.image.Image;
import lombok.extern.slf4j.Slf4j;

import java.io.IOException;
import java.io.InputStream;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.function.Function;

/**
 * The in-game captures the menus show: one thumbnail for each map type and a numbered series of backgrounds for the
 * main menu. Everything is loaded once at construction. A capture that is missing or unreadable is logged as a warning
 * and left out, so a menu built from this class falls back to its plain look instead of failing.
 */
@Slf4j
public final class MenuCaptures {

    /** The most backgrounds that are looked for, numbered from 1. */
    public static final int MAX_BACKGROUNDS = 8;

    /** The extension of every capture file. */
    private static final String EXTENSION = ".png";

    /** The thumbnail of each map type that has one. */
    private final Map<MapType, Image> thumbnails = new EnumMap<>(MapType.class);

    /** The backgrounds in order, which ends at the first number with no file. */
    private final List<Image> backgrounds = new ArrayList<>();

    /** Loads the captures from the classpath. */
    public MenuCaptures() {
        this(MenuCaptures::openOnClasspath);
    }

    /**
     * Loads the captures through an opener, so a test can supply any set of files.
     *
     * @param opener opens a classpath resource by its absolute path, and answers null when there is none
     */
    public MenuCaptures(Function<String, InputStream> opener) {
        for (var type : MapType.values()) {
            load(opener, thumbnailFile(type)).ifPresentOrElse(image -> thumbnails.put(type, image),
                    () -> log.warn("No thumbnail capture for {}, its card shows the name only", type));
        }
        for (var index = 1; index <= MAX_BACKGROUNDS; index++) {
            final var image = load(opener, backgroundFile(index));
            if (image.isEmpty()) {
                break;
            }
            backgrounds.add(image.get());
        }
        if (backgrounds.isEmpty()) {
            log.warn("No background captures, the main menu keeps its plain background");
        }
    }

    /**
     * Gives a set with no captures at all, which is what the menus fall back to.
     *
     * @return captures that answer no thumbnail and no background
     */
    public static MenuCaptures none() {
        return new MenuCaptures(_ -> null);
    }

    /**
     * Names the file of the thumbnail of a map type.
     *
     * @param type the map type
     * @return the file name, for example {@code thumb-dense_forest.png}
     */
    public static String thumbnailFile(MapType type) {
        return "thumb-" + type.name().toLowerCase(Locale.ROOT) + EXTENSION;
    }

    /**
     * Names the file of a main menu background.
     *
     * @param index the position in the series, from 1
     * @return the file name, for example {@code menu-1.png}
     */
    public static String backgroundFile(int index) {
        return "menu-" + index + EXTENSION;
    }

    /**
     * Gives the thumbnail of a map type.
     *
     * @param type the map type
     * @return the thumbnail, or empty when there is none
     */
    public Optional<Image> thumbnail(MapType type) {
        return Optional.ofNullable(thumbnails.get(type));
    }

    /**
     * Gives the backgrounds of the main menu.
     *
     * @return the backgrounds in order, empty when there are none
     */
    public List<Image> backgrounds() {
        return List.copyOf(backgrounds);
    }

    /** Opens a resource on the classpath of this class. */
    private static InputStream openOnClasspath(String path) {
        return MenuCaptures.class.getResourceAsStream(path);
    }

    /** Reads one capture, or answers empty when the file is missing or is not an image. */
    private static Optional<Image> load(Function<String, InputStream> opener, String file) {
        try (var stream = opener.apply(AssetPaths.CAPTURES + file)) {
            if (stream == null) {
                return Optional.empty();
            }
            final var image = new Image(stream);
            return image.isError() ? Optional.empty() : Optional.of(image);
        } catch (IOException e) {
            log.warn("Cannot read the capture {}", file, e);
            return Optional.empty();
        }
    }
}
