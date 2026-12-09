<picture>
  <source media="(prefers-color-scheme: dark)" srcset="assets/brand/header-strip-dark.svg">
  <img src="assets/brand/header-strip-light.svg" alt="Perlin's Edge" width="100%">
</picture>

# Environment

What you need to build, run and capture Perlin's Edge on your own machine: a JDK, the Maven wrapper that ships with the repository, and nothing else for the game itself.

This page covers the toolchain, building per operating system, running from the command line and from an IDE, the `--debug` launch argument, regenerating the captures and the usual troubles. How the code is laid out is in [ARCHITECTURE.md](ARCHITECTURE.md), the tests are in [TESTING.md](TESTING.md).

## Quick start

```bash
./mvnw -B verify
java -jar target/perlins-edge-1.0-SNAPSHOT-<platform>.jar
```

`<platform>` is `win`, `linux`, `linux-aarch64`, `mac` or `mac-aarch64`, the classifier Maven picked for your machine. On Windows use `mvnw.cmd` in place of `./mvnw`.

## Toolchain

| Tool | Version | Note |
|---|---|---|
| JDK | 25 | The compiler is set to `release` 25, so an older JDK cannot build it. CI uses Temurin 25 |
| Maven | 3.10.2 through the wrapper | `mvnw` and `mvnw.cmd` download it on first use, no system Maven needed |
| JavaFX | 27.0.1 | Pulled from Maven Central as platform jars, no JavaFX SDK to install |
| Lombok | 1.18.48 | An annotation processor, `provided` scope. Your IDE needs the Lombok plugin or its annotation processing switched on |
| Logging | SLF4J 2.0.20 with Logback 1.6.8 | Console only, at INFO, configured in `src/main/resources/logback.xml` |
| Tests | JUnit 6.1.3 | See [TESTING.md](TESTING.md) |

The game needs a display. `GameApplication` reads the screen size through `java.awt`, so a headless JVM cannot start it, and the game opens full screen.

## Building

The JavaFX jars carry native code, so each one has a platform classifier. The `pom.xml` picks it from the operating system with profiles and the `maven-enforcer-plugin` fails the build at `validate` when the value is not one it knows, instead of resolving the wrong natives.

| Machine | Profile | `javafx.platform` |
|---|---|---|
| Windows | `javafx-windows` | `win` |
| Linux x64 | `javafx-linux` | `linux` |
| Linux ARM64 | `javafx-linux-aarch64` | `linux-aarch64` |
| macOS Intel | `javafx-mac` | `mac` |
| macOS Apple silicon | `javafx-mac-aarch64` | `mac-aarch64` |

To build for another platform than the machine you are on, or to build where the detection does not match, pass the classifier by hand with `-Djavafx.platform=linux`. The jar you get only runs where its natives fit.

| Goal | Command |
|---|---|
| Compile, test and build the jar | `./mvnw -B verify` |
| Build the jar without the tests | `./mvnw -B package -DskipTests` |
| Run the tests only | `./mvnw -B test` |
| Clean | `./mvnw clean` |

`package` writes a runnable fat jar to `target/perlins-edge-<version>-<platform>.jar`, with every dependency shaded in. The manifest points at `Launcher`, a plain class that only calls `Application.launch`. The shaded jar puts JavaFX on the classpath, and the JVM launcher refuses a main class that extends `Application` unless `javafx.graphics` is a boot module, which is why the jar does not start `GameApplication` directly. The manifest also carries `Enable-Native-Access`, so no JVM flag is needed.

On Linux the tests open JavaFX windows, so they need a display. On a desktop that is the one you have; on a server wrap the command in a virtual one: `xvfb-run -a ./mvnw -B verify`.

## Running

### The jar

```bash
java -jar target/perlins-edge-1.0-SNAPSHOT-win.jar
```

The version in the name is whatever the `pom.xml` says, and a release build sets it from the tag.

### From an IDE

Open the folder as a Maven project, let the IDE import it and run `com.feuerschvenger.perlinsedge.app.Launcher`. No jar is needed. Two things to check on the first run:

- The project JDK is 25.
- Annotation processing is on, so Lombok generates its code.

In IntelliJ, program arguments go in **Run | Edit Configurations**, in the **Program arguments** field of the run configuration.

There is no JavaFX Maven plugin in the `pom.xml`, so `mvn javafx:run` does not exist.

### The `--debug` argument

The debug keys do nothing in a normal game. They work only when the program argument is exactly `--debug`; `--DEBUG`, `--debug=true` and `-debug` are ignored.

```bash
java -jar target/perlins-edge-1.0-SNAPSHOT-win.jar --debug
```

| Key | What it does |
|---|---|
| F1 | Debug overlay: frame rate, coordinates and the sky line with the day number, phase and clock |
| F2 | Grayscale view of the tile values |
| F3 | Raw tile values over each tile, in the grayscale view |
| F4 | A new world of the same type with a new random seed, in the same session |
| F5 | Fast time: the sky moves faster while cooldowns and animations keep their pace |

`--debug` is unrelated to the system property `-Dperlinsedge.debug=true`, which only switches on the verbose JavaFX and Prism logging and never enables a key. Put the property before `-jar`.

## Regenerating the captures

The images in `docs/images/showcase`, the thumbnails and backgrounds of the menus and the animated hero are drawn by the real game through `CaptureTool`, a class under `src/test` that is not a test and never runs in the build. Three rules apply to every mode:

- Run it from the repository root, because the output folders are resolved from there.
- It needs a display, like the game.
- A mode refuses any flag it does not take, and an unknown or repeated flag is an error. With no mode and no `--types` or `--seeds` it prints the usage and writes nothing, so the shipped images are replaced only on request.

The command, with the mode in the arguments:

```bash
./mvnw -B -q test-compile org.codehaus.mojo:exec-maven-plugin:3.5.0:java -Dexec.classpathScope=test -Dexec.mainClass=com.feuerschvenger.perlinsedge.tools.CaptureTool -Dexec.args="--showcase"
```

Or run its `main` from the IDE with the repository root as the working directory.

| Mode | Writes | Needs |
|---|---|---|
| `--menu` | A thumbnail per map type and the menu backgrounds, into `src/main/resources/assets/gui/captures` | Nothing more |
| `--showcase` | The six scenes into `docs/images/showcase` | Nothing more |
| `--hero` | `hero.gif` and `hero.mp4` into `docs/images/showcase` | ffmpeg |
| `--types=DESERT,ISLANDS --seeds=1,2` | One `<type>-<seed>.png` per combination into the folder of `--out` | Nothing more |

The free-form mode also takes `--width`, `--height`, `--zoom`, `--hour` (the time of day on a 24 hour clock), `--downscale` and `--out`.

### ffmpeg for the hero

The hero is encoded with ffmpeg, which is looked up in this order: the `--ffmpeg=<path>` argument, which may be a bare name found on the `PATH`, then the `FFMPEG` environment variable. It is checked before the first frame is drawn, so a missing ffmpeg fails at once.

```bash
FFMPEG=/path/to/ffmpeg ./mvnw -B -q test-compile org.codehaus.mojo:exec-maven-plugin:3.5.0:java -Dexec.classpathScope=test -Dexec.mainClass=com.feuerschvenger.perlinsedge.tools.CaptureTool -Dexec.args="--hero"
```

The GIF and the MP4 are encoded into temporary files and moved over the old pair only when both are ready, so a failed run leaves the old animation in place.

The map preview tool, `MapPreviewTool`, is run the same way from the IDE and writes into `docs/private/map-previews`, a folder that is ignored by git. Its arguments are `--types`, `--seeds` and `--size`.

## Troubleshooting

<details>
<summary>The list of the usual troubles</summary>

| Symptom | Cause and fix |
|---|---|
| `Unsupported JavaFX platform 'unset'` at `validate` | The OS profile did not match the machine. Pass `-Djavafx.platform=<value>` with one of the five values above |
| `Error: JavaFX runtime components are missing` | The jar was not started through its manifest main class. Use `java -jar`, or run `Launcher` rather than `GameApplication` |
| `UnsupportedClassVersionError` or `release version 25 not supported` | The JDK is older than 25. Check `java -version` and `JAVA_HOME` |
| The jar fails to load a native library on another machine | A fat jar carries the natives of the platform it was built for. Build on, or for, the target platform |
| The window does not open on Linux over SSH or in a container | There is no display. Use a desktop session, or `xvfb-run -a` for tests |
| Tests fail with a message about the JavaFX toolkit when the `CI` variable is set | The toolkit cannot start, so the tests refuse to skip. Provide a display, or unset `CI` locally to have them skipped |
| Lombok methods are reported as missing in the IDE | Install the Lombok plugin and turn annotation processing on |
| The game opens full screen and covers the IDE | Full screen is the default. Esc opens the pause menu, which can exit to the desktop |
| `--hero` fails before drawing | ffmpeg was not found. Pass `--ffmpeg=<path>` or set `FFMPEG` |
| A capture writes to the wrong folder | The tool was not started from the repository root |

</details>

---

[Back to the README](../README.md) · Previous: [Architecture](ARCHITECTURE.md) · Next: [Testing](TESTING.md)
