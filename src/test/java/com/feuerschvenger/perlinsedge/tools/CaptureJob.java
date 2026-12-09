package com.feuerschvenger.perlinsedge.tools;

import com.feuerschvenger.perlinsedge.domain.world.model.MapType;
import com.feuerschvenger.perlinsedge.infra.fx.utils.MenuCaptures;

import java.util.ArrayList;
import java.util.List;

/**
 * One image the tool writes: the capture to take and the name of the file it is written to.
 *
 * @param file the file name, without a folder
 * @param spec what the capture shows
 */
public record CaptureJob(String file, CaptureSpec spec) {

    /** The width in pixels the thumbnails are rendered at, before they are shrunk. */
    private static final int THUMBNAIL_RENDER_WIDTH = 1152;

    /** The height in pixels the thumbnails are rendered at, before they are shrunk. */
    private static final int THUMBNAIL_RENDER_HEIGHT = 720;

    /** How much the thumbnails are shrunk, which makes them 384 by 240 and shows more of the map in each. */
    private static final int THUMBNAIL_DOWNSCALE = 3;

    /** The map types of the backgrounds of the main menu, in the order they rotate. */
    private static final MapType[] BACKGROUND_TYPES = {MapType.DENSE_FOREST, MapType.DESERT, MapType.TUNDRA,
        MapType.MEDITERRANEAN, MapType.SWAMP, MapType.ISLANDS};

    /**
     * Lists the images the menus of the game show: a thumbnail for each map type and the backgrounds of the main menu.
     *
     * @return the jobs, named as {@link MenuCaptures} expects the files
     */
    public static List<CaptureJob> menuSet() {
        final var jobs = new ArrayList<CaptureJob>();
        final var types = MapType.values();
        for (var index = 0; index < types.length; index++) {
            final var spec = CaptureSpec.of(types[index], seedOf(types[index]))
                    .sized(THUMBNAIL_RENDER_WIDTH, THUMBNAIL_RENDER_HEIGHT, THUMBNAIL_DOWNSCALE);
            jobs.add(new CaptureJob(MenuCaptures.thumbnailFile(types[index]), spec));
        }
        for (var index = 0; index < BACKGROUND_TYPES.length; index++) {
            jobs.add(new CaptureJob(MenuCaptures.backgroundFile(index + 1),
                    CaptureSpec.of(BACKGROUND_TYPES[index], seedOf(BACKGROUND_TYPES[index]))));
        }
        return jobs;
    }

    /**
     * Gives the seed the menus show a map type with, chosen by eye among the seeds whose best framed view shows the
     * signature terrain of the type most clearly.
     *
     * @param type the map type
     * @return the seed
     */
    public static long seedOf(MapType type) {
        return switch (type) {
            case DENSE_FOREST -> 6;
            case SWAMP -> 5;
            case ISLANDS -> 8;
            case DESERT -> 4;
            case TUNDRA -> 2;
            case RIVERS -> 3;
            case MEDITERRANEAN -> 2;
            case MOUNTAINOUS -> 6;
        };
    }
}
