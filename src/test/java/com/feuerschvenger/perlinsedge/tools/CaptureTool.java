package com.feuerschvenger.perlinsedge.tools;

import com.feuerschvenger.perlinsedge.domain.world.model.MapType;
import com.feuerschvenger.perlinsedge.ui.view.FxToolkitSupport;
import javafx.application.Platform;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.awt.image.BufferedImage;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Optional;
import java.util.Set;

/**
 * Takes captures of the game as it looks in play: a world is built for a map type and a seed, the camera is placed on
 * the best-scoring centre {@link CameraFraming} finds and the real renderer draws it offscreen, with no interface over
 * it. It is not a test and never runs in the build. Run its {@code main} from the repository root, which is where the
 * output folders are resolved, with {@code ./mvnw -B -q test-compile org.codehaus.mojo:exec-maven-plugin:3.5.0:java
 * -Dexec.classpathScope=test -Dexec.mainClass=com.feuerschvenger.perlinsedge.tools.CaptureTool
 * -Dexec.args="--types=DESERT --seeds=7"}, or from the IDE.
 *
 * <p>With {@code --menu} it writes the images of the menus, a thumbnail for each map type and the backgrounds of the
 * main menu, into {@code src/main/resources/assets/gui/captures} and a copy of each into
 * {@code docs/private/assets-raw/captures}. With {@code --types} or {@code --seeds} it writes one image for each
 * combination, named {@code <type>-<seed>.png}, into the folder of {@code --out}. With neither it prints the usage and
 * writes nothing, so the shipped images are only replaced on request. An unknown or repeated flag, or {@code --menu}
 * together with any other flag, is an error. Arguments, all optional:
 * {@code --types=DESERT,ISLANDS} (default every type), {@code --seeds=1,2,3} (default 1),
 * {@code --width=1024}, {@code --height=768}, {@code --zoom=1.0}, {@code --hour=10.0} (the time of day on the 24 hour
 * clock), {@code --downscale=1} (how many rendered pixels make one written pixel) and
 * {@code --out=docs/private/assets-raw/captures} (the folder).
 */
public final class CaptureTool {

    private static final Logger LOG = LoggerFactory.getLogger(CaptureTool.class);

    /** The folder the images of the menus are written to, where the game loads them from. */
    private static final Path RESOURCES = Path.of("src", "main", "resources", "assets", "gui", "captures");

    /** The folder every capture is copied to for review. */
    private static final Path REVIEW = Path.of("docs", "private", "assets-raw", "captures");

    /** The seed of a capture when none is asked for. */
    private static final long DEFAULT_SEED = 1;

    /** The separator of the values of a list flag. */
    private static final String SEPARATOR = ",";

    /** The flag that asks for the images of the menus. */
    private static final String MENU_FLAG = "--menu";

    /** The name of the flag that asks for the images of the menus. */
    private static final String MENU_NAME = "menu";

    /** The flags that carry a value, written {@code --name=value}. */
    private static final Set<String> VALUE_FLAGS = Set.of("types", "seeds", "width", "height", "zoom", "hour",
            "downscale", "out");

    /** What the tool prints when it is asked for nothing. */
    private static final String USAGE = "Nothing to capture. Use --menu to regenerate the images of the menus, or "
            + "--types=A,B and/or --seeds=1,2 for single captures. Optional: --width, --height, --zoom, --hour, "
            + "--downscale, --out.";

    /** What a command line asks the tool to write. */
    enum Selection {
        /** Nothing: the tool prints the usage. */
        NONE,
        /** The images of the menus. */
        MENU,
        /** One image for each type and seed. */
        CUSTOM
    }

    /** Not instantiable: the class only holds {@code main}. */
    private CaptureTool() {
    }

    /**
     * Runs the tool.
     *
     * @param args the optional flags described on the class
     * @throws IOException when an image cannot be written
     */
    public static void main(String[] args) throws IOException {
        final var selection = select(args);
        if (selection == Selection.NONE) {
            LOG.info(USAGE);
            return;
        }
        final var flags = new Flags(args);
        try {
            if (selection == Selection.CUSTOM) {
                final var folder = flags.value("out").map(Path::of).orElse(REVIEW);
                for (var type : flags.types()) {
                    for (var seed : flags.seeds()) {
                        final var spec = flags.spec(type, seed);
                        store(spec, render(spec), folder.resolve(type.name().toLowerCase(Locale.ROOT) + "-" + seed
                                + ".png"));
                    }
                }
            } else {
                writeMenuSet(Path.of(""));
            }
        } finally {
            Platform.exit();
        }
    }

    /**
     * Writes the images of the menus: every one is rendered before the first is written, so a failure while
     * rendering never leaves a mix of old and new images.
     *
     * @param root the repository root, which must hold the {@code pom.xml}
     * @throws IOException when an image cannot be written
     * @throws IllegalStateException when the root holds no {@code pom.xml}
     */
    private static void writeMenuSet(Path root) throws IOException {
        requireRepositoryRoot(root);
        final var jobs = CaptureJob.menuSet();
        final var images = new ArrayList<BufferedImage>();
        for (var job : jobs) {
            images.add(render(job.spec()));
        }
        for (var index = 0; index < jobs.size(); index++) {
            final var job = jobs.get(index);
            store(job.spec(), images.get(index), root.resolve(RESOURCES).resolve(job.file()),
                    root.resolve(REVIEW).resolve(job.file()));
        }
    }

    /**
     * Checks that a folder is the repository root, so the relative output folders do not land somewhere else.
     *
     * @param root the folder to check
     * @throws IllegalStateException when the folder holds no {@code pom.xml}
     */
    static void requireRepositoryRoot(Path root) {
        if (!Files.isRegularFile(root.resolve("pom.xml"))) {
            throw new IllegalStateException("No pom.xml in " + root.toAbsolutePath()
                    + ": run the tool from the repository root");
        }
    }

    /**
     * Checks a command line and tells what it asks for.
     *
     * @param args the flags of the command line
     * @return what the command line asks the tool to write
     * @throws IllegalArgumentException when a flag is unknown or repeated, or {@code --menu} comes with any other flag
     */
    static Selection select(String[] args) {
        final var seen = new HashSet<String>();
        for (var arg : args) {
            final var name = nameOf(arg).orElseThrow(
                    () -> new IllegalArgumentException("Unknown flag: " + arg + ". " + USAGE));
            if (!seen.add(name)) {
                throw new IllegalArgumentException("Repeated flag: --" + name);
            }
        }
        final var menu = seen.contains(MENU_NAME);
        if (menu && seen.size() > 1) {
            throw new IllegalArgumentException("--menu cannot be combined with any other flag");
        }
        if (menu) {
            return Selection.MENU;
        }
        return seen.contains("types") || seen.contains("seeds") ? Selection.CUSTOM : Selection.NONE;
    }

    /** Gives the name of a flag without its dashes, or nothing when the argument is not a known flag. */
    private static Optional<String> nameOf(String arg) {
        if (MENU_FLAG.equals(arg)) {
            return Optional.of(MENU_NAME);
        }
        return VALUE_FLAGS.stream().filter(name -> arg.startsWith("--" + name + "=")).findFirst();
    }

    /** Renders a capture on the JavaFX thread and brings it to the size that is written. */
    private static BufferedImage render(CaptureSpec spec) {
        final var rendered = FxToolkitSupport.onFx(() -> CaptureImages.toBuffered(new WorldCapture().render(spec)));
        return CaptureImages.downscale(rendered, spec.downscale());
    }

    /** Writes a rendered capture as a PNG, one copy for each file. */
    private static void store(CaptureSpec spec, BufferedImage image, Path... files) throws IOException {
        for (var file : files) {
            CaptureImages.write(image, file);
            LOG.info("{} {}x{} seed {} written to {}", spec.type(), spec.outputWidth(), spec.outputHeight(),
                    spec.seed(), file.toAbsolutePath());
        }
    }

    /** The {@code --name=value} flags of a command line. */
    private static final class Flags {

        /** The arguments of the command line. */
        private final List<String> args;

        /** Keeps the arguments of the command line. */
        Flags(String[] args) {
            this.args = List.of(args);
        }

        /** Gives the value of a flag. */
        Optional<String> value(String name) {
            final var prefix = "--" + name + "=";
            return args.stream().filter(arg -> arg.startsWith(prefix)).map(arg -> arg.substring(prefix.length()))
                    .findFirst();
        }

        /** Gives the map types of the flags, every type when there are none. */
        List<MapType> types() {
            return value("types").map(text -> Arrays.stream(text.split(SEPARATOR))
                            .map(name -> MapType.valueOf(name.toUpperCase(Locale.ROOT))).toList())
                    .orElseGet(() -> List.of(MapType.values()));
        }

        /** Gives the seeds of the flags, the default seed when there are none. */
        List<Long> seeds() {
            return value("seeds").map(text -> Arrays.stream(text.split(SEPARATOR)).map(Long::valueOf).toList())
                    .orElse(List.of(DEFAULT_SEED));
        }

        /** Builds the capture of a type and a seed, with the defaults of {@link CaptureSpec} for the other flags. */
        CaptureSpec spec(MapType type, long seed) {
            return new CaptureSpec(type, seed,
                    value("width").map(Integer::valueOf).orElse(CaptureSpec.DEFAULT_WIDTH),
                    value("height").map(Integer::valueOf).orElse(CaptureSpec.DEFAULT_HEIGHT),
                    value("zoom").map(Double::valueOf).orElse(CaptureSpec.DEFAULT_ZOOM),
                    value("hour").map(Double::valueOf).orElse(CaptureSpec.DEFAULT_CLOCK_HOURS),
                    value("downscale").map(Integer::valueOf).orElse(CaptureSpec.DEFAULT_DOWNSCALE));
        }
    }
}
