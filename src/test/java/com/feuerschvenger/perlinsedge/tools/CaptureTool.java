package com.feuerschvenger.perlinsedge.tools;

import com.feuerschvenger.perlinsedge.domain.world.model.MapType;
import com.feuerschvenger.perlinsedge.ui.view.FxToolkitSupport;
import javafx.application.Platform;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.IOException;
import java.nio.file.Path;
import java.util.Arrays;
import java.util.List;
import java.util.Locale;
import java.util.Optional;

/**
 * Takes captures of the game as it looks in play: a world is built for a map type and a seed, the camera is placed on
 * the spawn and the real renderer draws it offscreen, with no interface over it. It is not a test and never runs in the
 * build. Run its {@code main} from the repository root, which is where the output folders are resolved, with
 * {@code ./mvnw -B -q test-compile org.codehaus.mojo:exec-maven-plugin:3.5.0:java
 * -Dexec.classpathScope=test -Dexec.mainClass=com.feuerschvenger.perlinsedge.tools.CaptureTool
 * -Dexec.args="--types=DESERT --seeds=7"}, or from the IDE.
 *
 * <p>With no arguments it writes the images of the menus, a thumbnail for each map type and the backgrounds of the main
 * menu, into {@code src/main/resources/assets/gui/captures} and a copy of each into
 * {@code docs/private/assets-raw/captures}. With {@code --types} or {@code --seeds} it writes one image for each
 * combination, named {@code <type>-<seed>.png}, into the folder of {@code --out}. Arguments, all optional:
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
        final var flags = new Flags(args);
        try {
            if (flags.value("types").isPresent() || flags.value("seeds").isPresent()) {
                final var folder = flags.value("out").map(Path::of).orElse(REVIEW);
                for (var type : flags.types()) {
                    for (var seed : flags.seeds()) {
                        final var spec = flags.spec(type, seed);
                        write(spec, folder.resolve(type.name().toLowerCase(Locale.ROOT) + "-" + seed + ".png"));
                    }
                }
            } else {
                for (var job : CaptureJob.menuSet()) {
                    write(job.spec(), RESOURCES.resolve(job.file()), REVIEW.resolve(job.file()));
                }
            }
        } finally {
            Platform.exit();
        }
    }

    /**
     * Renders a capture on the JavaFX thread and writes it as a PNG.
     *
     * @param spec what to capture
     * @param files where to write it, one copy for each
     * @throws IOException when the image cannot be written
     */
    static void write(CaptureSpec spec, Path... files) throws IOException {
        final var rendered = FxToolkitSupport.onFx(() -> CaptureImages.toBuffered(new WorldCapture().render(spec)));
        final var image = CaptureImages.downscale(rendered, spec.downscale());
        for (var file : files) {
            CaptureImages.write(image, file);
            LOG.info("{} {}x{} seed {} written to {}", spec.type(), spec.outputWidth(), spec.outputHeight(),
                    spec.seed(), file.toAbsolutePath());
        }
    }

    /**
     * The {@code --name=value} flags of a command line.
     *
     * @param args the arguments of the command line
     */
    private record Flags(String[] args) {

        /** Gives the value of a flag. */
        Optional<String> value(String name) {
            final var prefix = "--" + name + "=";
            return Arrays.stream(args).filter(arg -> arg.startsWith(prefix)).map(arg -> arg.substring(prefix.length()))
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
