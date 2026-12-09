package com.feuerschvenger.perlinsedge.tools;

import com.feuerschvenger.perlinsedge.domain.world.model.MapType;
import com.feuerschvenger.perlinsedge.ui.view.FxToolkitSupport;
import javafx.application.Platform;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.awt.image.BufferedImage;
import java.io.IOException;
import java.nio.file.AtomicMoveNotSupportedException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Optional;
import java.util.Set;
import java.util.stream.Stream;

/**
 * Takes captures of the game as it looks in play: a world is built for a map type and a seed, the camera is placed on
 * the best-scoring centre {@link CameraFraming} finds and the real renderer draws it offscreen, with no interface over
 * it. It is not a test and never runs in the build. Run its {@code main} from the repository root, which is where the
 * output folders are resolved, with {@code ./mvnw -B -q test-compile org.codehaus.mojo:exec-maven-plugin:3.5.0:java
 * -Dexec.classpathScope=test -Dexec.mainClass=com.feuerschvenger.perlinsedge.tools.CaptureTool
 * -Dexec.args="--types=DESERT --seeds=7"}, or from the IDE.
 *
 * <p>With {@code --showcase} it plays the scripted scenes of {@link ShowcaseScenes}, each one a world set up in code
 * and drawn with the real renderer and the real panels of the game, and writes them into {@code docs/images/showcase}.
 * Every image of a set is rendered and written to temporary files before any target is replaced, so a render or write
 * failure leaves the old set intact; each replacement is then an atomic move of one file.
 * With {@code --menu} it writes the images of the menus, a thumbnail for each map type and the backgrounds of the
 * main menu, into {@code src/main/resources/assets/gui/captures} and a copy of each into
 * {@code docs/private/assets-raw/captures}. With {@code --types} or {@code --seeds} it writes one image for each
 * combination, named {@code <type>-<seed>.png}, into the folder of {@code --out}. With neither it prints the usage and
 * writes nothing, so the shipped images are only replaced on request. With {@code --hero} it plays the animated hero of
 * the showcase tick by tick, with the real game stepped by a fixed amount of time, and writes
 * {@code docs/images/showcase/hero.gif} and {@code hero.mp4} through ffmpeg, which is found at {@code --ffmpeg=<path>},
 * which may be a bare name found on the {@code PATH}, or the {@code FFMPEG} environment variable, and which is checked
 * before the first frame is drawn. An unknown or repeated flag, or {@code --menu}, {@code --showcase} or
 * {@code --hero} together with any flag it does not take, is an error. Arguments, all optional:
 * {@code --types=DESERT,ISLANDS} (default every type), {@code --seeds=1,2,3} (default 1),
 * {@code --width=1024}, {@code --height=768}, {@code --zoom=1.0}, {@code --hour=10.0} (the time of day on the 24 hour
 * clock), {@code --downscale=1} (how many rendered pixels make one written pixel) and
 * {@code --out=docs/private/assets-raw/captures} (the folder).
 */
public final class CaptureTool {

    /** The log the tool reports what it wrote to. */
    private static final Logger LOG = LoggerFactory.getLogger(CaptureTool.class);

    /** The folder the images of the menus are written to, where the game loads them from. */
    private static final Path RESOURCES = Path.of("src", "main", "resources", "assets", "gui", "captures");

    /** The folder the images of the showcase are written to, which the public documentation shows. */
    static final Path SHOWCASE = Path.of("docs", "images", "showcase");

    /** The folder every capture is copied to for review. */
    private static final Path REVIEW = Path.of("docs", "private", "assets-raw", "captures");

    /** The seed of a capture when none is asked for. */
    private static final long DEFAULT_SEED = 1;

    /** The separator of the values of a list flag. */
    private static final String SEPARATOR = ",";

    /** The prefix of the name of a flag. */
    private static final String DASHES = "--";

    /** The repository root the output folders are resolved against when the tool runs from it. */
    private static final Path ROOT = Path.of("");

    /** The prefix of the temporary files a set of images is written to before it is moved into place. */
    private static final String TEMPORARY_PREFIX = "capture-";

    /** The suffix of the temporary files a set of images is written to before it is moved into place. */
    private static final String TEMPORARY_SUFFIX = ".tmp";

    /** The flags that carry a value, written {@code --name=value}. */
    private static final Set<String> VALUE_FLAGS = Set.of("types", "seeds", "width", "height", "zoom", "hour",
            "downscale", "out", "ffmpeg");

    /** What the tool prints when it is asked for nothing. */
    private static final String USAGE = "Nothing to capture. Use --menu to regenerate the images of the menus, "
            + "--showcase to regenerate the images of the showcase, --hero to regenerate the animation of the "
            + "showcase (with --ffmpeg=<path> unless the FFMPEG environment variable names ffmpeg), or "
            + "--types=A,B and/or --seeds=1,2 for single captures. Optional: --width, --height, --zoom, --hour, "
            + "--downscale, --out.";

    /** The selections that are asked for by a flag of their own, which takes no other flag. */
    private static final List<Selection> EXCLUSIVE = Stream.of(Selection.values())
            .filter(selection -> selection.flag != null).toList();

    /** What a command line asks the tool to write, and how it writes it. */
    enum Selection {
        /** Nothing: the tool prints the usage. */
        NONE(null) {
            /** Prints the usage and leaves the JavaFX toolkit alone, since nothing was drawn. */
            @Override
            void run(String[] args) {
                write(args);
            }

            /** {@inheritDoc} */
            @Override
            void write(String[] args) {
                LOG.info(USAGE);
            }
        },
        /** The images of the menus. */
        MENU("menu") {
            /** {@inheritDoc} */
            @Override
            void write(String[] args) throws IOException {
                writeMenuSet(ROOT);
            }
        },
        /** The images of the showcase. */
        SHOWCASE("showcase") {
            /** {@inheritDoc} */
            @Override
            void write(String[] args) throws IOException {
                writeShowcase(ROOT);
            }
        },
        /** The animation of the showcase, which ffmpeg encodes. */
        HERO("hero", "ffmpeg") {
            /** {@inheritDoc} */
            @Override
            void write(String[] args) throws IOException {
                HeroCapture.write(ROOT, new Flags(args).value("ffmpeg"), System.getenv());
            }
        },
        /** One image for each type and seed. */
        CUSTOM(null) {
            /** {@inheritDoc} */
            @Override
            void write(String[] args) throws IOException {
                writeCustom(new Flags(args));
            }
        };

        /** The name of the flag that asks for this selection, or null when no flag of its own does. */
        private final String flag;

        /** The names of the flags that may come with the flag of the selection and no others. */
        private final Set<String> companions;

        /** Creates a selection that asks for nothing of its own and takes no companion flag. */
        Selection(String flag) {
            this(flag, new String[0]);
        }

        /** Creates a selection that takes the companion flags it names, and no others. */
        Selection(String flag, String... companions) {
            this.flag = flag;
            this.companions = Set.of(companions);
        }

        /**
         * Writes what the selection stands for and closes the JavaFX toolkit the images were drawn with.
         *
         * @param args the flags of the command line
         * @throws IOException when an image cannot be written
         */
        void run(String[] args) throws IOException {
            try {
                write(args);
            } finally {
                Platform.exit();
            }
        }

        /**
         * Writes the images the selection stands for.
         *
         * @param args the flags of the command line
         * @throws IOException when an image cannot be written
         */
        abstract void write(String[] args) throws IOException;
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
        select(args).run(args);
    }

    /**
     * Writes one image for each type and seed of the flags, each into the folder of {@code --out}.
     *
     * @throws IOException when an image cannot be written
     */
    private static void writeCustom(Flags flags) throws IOException {
        final var folder = flags.value("out").map(Path::of).orElse(REVIEW);
        for (var type : flags.types()) {
            for (var seed : flags.seeds()) {
                final var spec = flags.spec(type, seed);
                publish(List.of(new Output(spec, render(spec),
                        folder.resolve(type.name().toLowerCase(Locale.ROOT) + "-" + seed + ".png"))));
            }
        }
    }

    /**
     * Writes the images of the menus: every one is rendered before the first is written, and the set is published
     * through {@link #publish(List)}, so a render or write failure leaves the old images in place.
     *
     * @param root the repository root, which must hold the {@code pom.xml}
     * @throws IOException when an image cannot be written
     * @throws IllegalStateException when the root holds no {@code pom.xml}
     */
    private static void writeMenuSet(Path root) throws IOException {
        requireRepositoryRoot(root);
        final var jobs = CaptureJob.menuSet();
        final var outputs = new ArrayList<Output>();
        for (var job : jobs) {
            final var image = render(job.spec());
            outputs.add(new Output(job.spec(), image, root.resolve(RESOURCES).resolve(job.file())));
            outputs.add(new Output(job.spec(), image, root.resolve(REVIEW).resolve(job.file())));
        }
        publish(outputs);
    }

    /**
     * Writes the images of the showcase: every scene is drawn before the first image is written, and the set is
     * published through {@link #publish(List)}, so a render or write failure leaves the old images in place.
     *
     * @param root the repository root, which must hold the {@code pom.xml}
     * @throws IOException when an image cannot be written
     * @throws IllegalStateException when the root holds no {@code pom.xml}
     */
    private static void writeShowcase(Path root) throws IOException {
        requireRepositoryRoot(root);
        final var scenes = ShowcaseScenes.all();
        final var outputs = new ArrayList<Output>();
        for (var scene : scenes) {
            final var image = CaptureImages.toBuffered(
                    FxToolkitSupport.onFx(() -> new ShowcaseCapture().render(scene)));
            outputs.add(new Output(scene.world(), image, root.resolve(SHOWCASE).resolve(scene.file())));
        }
        publish(outputs);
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
     * @throws IllegalArgumentException when a flag is unknown or repeated, {@code --menu}, {@code --showcase} or
     *                                  {@code --hero} comes with any flag it does not take, or {@code --ffmpeg} comes
     *                                  without {@code --hero}
     */
    static Selection select(String[] args) {
        final var seen = new HashSet<String>();
        for (var arg : args) {
            final var name = nameOf(arg).orElseThrow(
                    () -> new IllegalArgumentException("Unknown flag: " + arg + ". " + USAGE));
            if (!seen.add(name)) {
                throw new IllegalArgumentException("Repeated flag: " + DASHES + name);
            }
        }
        for (var selection : EXCLUSIVE) {
            if (seen.contains(selection.flag)) {
                final var others = new HashSet<>(seen);
                others.remove(selection.flag);
                if (!selection.companions.containsAll(others)) {
                    throw new IllegalArgumentException(DASHES + selection.flag
                            + " cannot be combined with any other flag" + takenBy(selection));
                }
                return selection;
            }
        }
        if (seen.contains("ffmpeg")) {
            throw new IllegalArgumentException(DASHES + "ffmpeg only goes with " + DASHES + "hero");
        }
        return seen.contains("types") || seen.contains("seeds") ? Selection.CUSTOM : Selection.NONE;
    }

    /** Names the flags a selection takes along with its own, for the message of a refusal. */
    private static String takenBy(Selection selection) {
        return selection.companions.isEmpty() ? "" : " but " + String.join(", ", selection.companions.stream()
                .map(name -> DASHES + name).sorted().toList());
    }

    /** Gives the name of a flag without its dashes, or nothing when the argument is not a known flag. */
    private static Optional<String> nameOf(String arg) {
        return Stream.concat(EXCLUSIVE.stream().filter(selection -> (DASHES + selection.flag).equals(arg))
                        .map(selection -> selection.flag),
                VALUE_FLAGS.stream().filter(name -> arg.startsWith(DASHES + name + "="))).findFirst();
    }

    /** Renders a capture on the JavaFX thread and brings it to the size that is written. */
    private static BufferedImage render(CaptureSpec spec) {
        final var rendered = FxToolkitSupport.onFx(() -> CaptureImages.toBuffered(new WorldCapture().render(spec)));
        return CaptureImages.downscale(rendered, spec.downscale());
    }

    /**
     * A rendered image and the file it is written to.
     *
     * @param spec  the capture the image shows, which the log line describes
     * @param image the image
     * @param file  the file the image is written to
     */
    record Output(CaptureSpec spec, BufferedImage image, Path file) {
    }

    /**
     * Writes every image as a PNG: all of them go to temporary files in the folders they are bound for first, and only
     * when every one is written are they moved into place, so a failure while writing leaves every existing image
     * intact. Each replacement is an atomic move of one file where the file system allows it.
     *
     * @param outputs the images and their files
     * @throws IOException when an image cannot be written or moved
     */
    static void publish(List<Output> outputs) throws IOException {
        final var staged = new ArrayList<Path>();
        try {
            for (var output : outputs) {
                final var folder = output.file().toAbsolutePath().getParent();
                Files.createDirectories(folder);
                final var temporary = Files.createTempFile(folder, TEMPORARY_PREFIX, TEMPORARY_SUFFIX);
                staged.add(temporary);
                CaptureImages.write(output.image(), temporary);
            }
            for (var index = 0; index < outputs.size(); index++) {
                final var output = outputs.get(index);
                move(staged.get(index), output.file());
                final var spec = output.spec();
                LOG.info("{} {}x{} seed {} written to {}", spec.type(), spec.outputWidth(), spec.outputHeight(),
                        spec.seed(), output.file().toAbsolutePath());
            }
        } finally {
            for (var temporary : staged) {
                Files.deleteIfExists(temporary);
            }
        }
    }

    /** Moves a written file over its target in one step when the file system can, and by replacing it otherwise. */
    static void move(Path from, Path to) throws IOException {
        try {
            Files.move(from, to, StandardCopyOption.ATOMIC_MOVE, StandardCopyOption.REPLACE_EXISTING);
        } catch (AtomicMoveNotSupportedException _) {
            Files.move(from, to, StandardCopyOption.REPLACE_EXISTING);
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
            final var prefix = DASHES + name + "=";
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
