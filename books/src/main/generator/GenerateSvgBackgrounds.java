// =============================================================================
// Generates the abstract SVG backgrounds shared by the books.
//
// The visual language is inspired by https://bgjar.com/, a free background
// generator for the web: gradient meshes, hexagon grids, sine waves and slanted
// bands. Every picture is drawn here from config/themes.yaml; nothing is
// downloaded and no asset from bgjar.com is reused.
//
// Launched by books/pom.xml (exec-maven-plugin, initialize phase) in source-file
// mode (`java -cp <tool-libs> GenerateSvgBackgrounds.java`), with:
//
// This is the JDK 11+ single-file source-code launcher, JEP 330 ("Launch
// Single-File Source-Code Programs"): the JDK compiles this file in memory and
// runs it, with no build step and no installed class. A marvel of the JDK.
//
//   -Dsvg.config=<file>   theme configuration (default: config/themes.yaml)
//   -Dsvg.debug=true      debug rendering (black background, red and blue meshes)
//   -Dsvg.force=true      rewrite everything even when nothing changed
//
// The configuration owns the seed, the colours and the output directory. One
// block per theme under `themes`, the file is shared by every book (see
// config/themes.yaml). Every path in it is relative to the books module.
//
// The stamp: generated/.stamp holds the SHA-256 of the configuration, of the
// debug switch and of this file. When it matches and the 5 pictures of every
// theme exist, nothing is written and the run costs a JVM startup only.
// `mvn clean` keeps the folder (see books/pom.xml), so a clean build reuses
// the pictures.
//
// Every file has its own Random seeded from the common seed plus the theme
// offset, so the same seeds always give the same bytes.
//
// Output, per theme, in <output>/<theme>/:
//   cover.svg           A4 page (210 x 297 mm), cover of the book: gradient + mesh
//   part.svg            A4 page, same gradient and glow as the cover but without the mesh
//   banner-hexagon.svg  21 x 9.4 cm, hexagon pattern (chapter banner)
//   banner-wave.svg     21 x 9.4 cm, sine waves and one Gaussian bump (outline banner)
//   banner-bands.svg    21 x 9.4 cm, slanted bands with progressive transparency
// =============================================================================
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.security.MessageDigest;
import java.util.ArrayList;
import java.util.HexFormat;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Random;

import org.yaml.snakeyaml.LoaderOptions;
import org.yaml.snakeyaml.Yaml;

public class GenerateSvgBackgrounds {

    static final List<String> ROLES = List.of("base", "deep", "line", "accent", "spark");
    static final String[] SVG_FILES =
        {"cover.svg", "part.svg", "banner-hexagon.svg", "banner-wave.svg", "banner-bands.svg"};

    record Theme(String id, String name, long seed, Map<String, String> colors) {}

    static Path svgOut;
    static boolean svgDebug;

    static String svgColor(Theme theme, String role) {
        return theme.colors().get(role);
    }

    static long svgThemeSeed(Theme theme) {
        return theme.seed();
    }

    static String svgNum(double v) {
        return String.format(Locale.ROOT, "%.2f", v);
    }

    // Blends a "#rrggbb" colour towards white (t = 0 keeps it, t = 1 gives white).
    static String svgLighten(String hex, double t) {
        int r = Integer.parseInt(hex.substring(1, 3), 16);
        int g = Integer.parseInt(hex.substring(3, 5), 16);
        int b = Integer.parseInt(hex.substring(5, 7), 16);
        r = (int) Math.round(r + (255 - r) * t);
        g = (int) Math.round(g + (255 - g) * t);
        b = (int) Math.round(b + (255 - b) * t);
        return String.format(Locale.ROOT, "#%02x%02x%02x", r, g, b);
    }

    static String svgHex(double cx, double cy, double r, double angleOffset) {
        var sb = new StringBuilder();
        for (int i = 0; i < 6; i++) {
            double a = StrictMath.toRadians(60 * i + angleOffset);
            sb.append(i == 0 ? "M" : "L")
              .append(svgNum(cx + r * StrictMath.cos(a))).append(' ')
              .append(svgNum(cy + r * StrictMath.sin(a)));
        }
        return sb.append("Z").toString();
    }

    static String svgSmoothPath(double[] xs, double[] ys) {
        var sb = new StringBuilder();
        sb.append("M").append(svgNum(xs[0])).append(' ').append(svgNum(ys[0]));
        for (int i = 0; i < xs.length - 1; i++) {
            int p0 = Math.max(i - 1, 0);
            int p3 = Math.min(i + 2, xs.length - 1);
            sb.append(" C")
              .append(svgNum(xs[i] + (xs[i + 1] - xs[p0]) / 6)).append(' ')
              .append(svgNum(ys[i] + (ys[i + 1] - ys[p0]) / 6)).append(' ')
              .append(svgNum(xs[i + 1] - (xs[p3] - xs[i]) / 6)).append(' ')
              .append(svgNum(ys[i + 1] - (ys[p3] - ys[i]) / 6)).append(' ')
              .append(svgNum(xs[i + 1])).append(' ').append(svgNum(ys[i + 1]));
        }
        return sb.toString();
    }

    static void svgPeaks(StringBuilder sb, Random rnd, double w, double h, String accent) {
        int count = 8;
        double rise = 92;
        double step = (w + rise) / count;
        for (int i = 0; i < count; i++) {
            boolean leansRight = (i % 2) == 0;
            double x = -rise + step * (i + 0.3 * rnd.nextDouble());
            double thick = 16 + 60 * rnd.nextDouble();
            double base = h + 4 * rnd.nextDouble();
            String d;
            if (leansRight) {
                d = "M" + svgNum(x) + " " + svgNum(base)
                  + " L" + svgNum(x + rise) + " " + svgNum(base - rise)
                  + " L" + svgNum(x + rise + thick) + " " + svgNum(base - rise)
                  + " L" + svgNum(x + thick) + " " + svgNum(base) + "Z";
            } else {
                d = "M" + svgNum(x) + " " + svgNum(base)
                  + " L" + svgNum(x + thick) + " " + svgNum(base)
                  + " L" + svgNum(x + thick - rise) + " " + svgNum(base - rise)
                  + " L" + svgNum(x - rise) + " " + svgNum(base - rise) + "Z";
            }
            sb.append("<path d=\"").append(d).append("\" fill=\"url(#").append(leansRight ? "tri" : "tri2").append(")\"/>\n");
        }
    }

    static void svgWaves(StringBuilder sb, Random rnd, double w, double h, String accent) {
        int n = 120;
        double start = -10;
        double end = w + 10;
        // Six curves: four sine waves, then two Gaussian bumps. The sines stay low and
        // interleave; the Gaussians rise smoothly into the upper part of the banner and
        // come back down without any cut, unlike a window function.
        double[] wavelengths = {80, 110, 170, 240};
        double[] crests = {0.12, 0.38, 0.62, 0.88};
        for (int i = 0; i < wavelengths.length; i++) {
            double amp = h * (0.20 + 0.10 * rnd.nextDouble());
            double freq = 2 * StrictMath.PI / (wavelengths[i] * (0.92 + 0.16 * rnd.nextDouble()));
            double crestX = w * crests[i] + (rnd.nextDouble() - 0.5) * w * 0.10;
            double phase = StrictMath.PI / 2 - freq * crestX;
            double cy = h * (0.66 + 0.08 * rnd.nextDouble());
            double[] xs = new double[n];
            double[] ys = new double[n];
            for (int j = 0; j < n; j++) {
                xs[j] = start + (end - start) * j / (n - 1);
                ys[j] = cy + amp * StrictMath.sin(freq * xs[j] + phase);
            }
            sb.append("<path d=\"").append(svgSmoothPath(xs, ys)).append("\" fill=\"none\" stroke=\"").append(accent)
              .append("\" stroke-opacity=\"0.6\" stroke-width=\"0.35\"/>\n");
        }

        // One Gaussian bump, wide and tall: it rises above the visible top of the banner
        // (the image is shifted up by 3 cm in the book) and comes down smoothly on both
        // sides, which fills the upper area without any cut.
        double center = w * (0.75 + 0.06 * (rnd.nextDouble() - 0.5));
        double sigma = w * 0.13 * (0.9 + 0.2 * rnd.nextDouble());
        double base = h * (0.94 + 0.03 * rnd.nextDouble());
        double amp = h * (0.76 + 0.08 * rnd.nextDouble());
        double[] xs = new double[n];
        double[] ys = new double[n];
        for (int j = 0; j < n; j++) {
            double x = start + (end - start) * j / (n - 1);
            double dx = x - center;
            xs[j] = x;
            ys[j] = base - amp * StrictMath.exp(-(dx * dx) / (2 * sigma * sigma));
        }
        sb.append("<path d=\"").append(svgSmoothPath(xs, ys)).append("\" fill=\"none\" stroke=\"").append(accent)
          .append("\" stroke-opacity=\"0.6\" stroke-width=\"0.35\"/>\n");
    }

    static double svgEdge(double t, double w, double shift) {
        double u = 1 - t;
        return w * (0.05 + 0.80 * u + 0.18 * StrictMath.sin(StrictMath.PI * u)) + shift * w;
    }

    static boolean svgInMesh(double x, double y, double w, double h, double shift) {
        return x > svgEdge(y / h, w, shift);
    }

    static void svgBoundary(StringBuilder sb, double w, double h, double shift, String color) {
        var d = new StringBuilder();
        for (int i = 0; i <= 80; i++) {
            double t = i / 80.0;
            d.append(i == 0 ? "M" : "L").append(svgNum(svgEdge(t, w, shift))).append(' ').append(svgNum(t * h));
        }
        sb.append("<path d=\"").append(d).append("\" fill=\"none\" stroke=\"").append(color)
          .append("\" stroke-width=\"0.8\" stroke-dasharray=\"2 1\"/>\n");
    }

    static void svgMesh(StringBuilder sb, Random rnd, double w, double h, String accent, String spark, double shift, double opacity, boolean front) {
        double s = 13;
        double jitter = 4.5;
        int cols = (int) (w / s) + 3;
        int rows = (int) (h / s) + 3;
        double[][] xs = new double[rows][cols];
        double[][] ys = new double[rows][cols];
        boolean[][] on = new boolean[rows][cols];
        boolean[][] linked = new boolean[rows][cols];
        for (int r = 0; r < rows; r++) {
            for (int c = 0; c < cols; c++) {
                double x = -s + c * s + (rnd.nextDouble() - 0.5) * 2 * jitter;
                double y = -s + r * s + (rnd.nextDouble() - 0.5) * 2 * jitter;
                xs[r][c] = x;
                ys[r][c] = y;
                on[r][c] = svgInMesh(x, y, w, h, shift);
            }
        }
        int[][] links = {{0, 1}, {1, -1}, {1, 0}, {1, 1}};
        double[] levels = {0.10, 0.18, 0.28};
        String debugColor = front ? "#ff0000" : "#0000ff";
        var accentPaths = new StringBuilder[levels.length];
        var sparkPaths = new StringBuilder[levels.length];
        for (int i = 0; i < levels.length; i++) {
            accentPaths[i] = new StringBuilder();
            sparkPaths[i] = new StringBuilder();
        }
        for (int r = 0; r < rows; r++) {
            for (int c = 0; c < cols; c++) {
                if (!on[r][c]) {
                    continue;
                }
                for (int[] d : links) {
                    int rr = r + d[0];
                    int cc = c + d[1];
                    if (rr < 0 || rr >= rows || cc < 0 || cc >= cols || !on[rr][cc]) {
                        continue;
                    }
                    boolean hot = rnd.nextDouble() < (front ? 0.25 : 0.10);
                    int level = svgDebug ? 0 : rnd.nextInt(levels.length);
                    linked[r][c] = true;
                    linked[rr][cc] = true;
                    (svgDebug ? accentPaths : (hot ? sparkPaths : accentPaths))[level]
                        .append("M").append(svgNum(xs[r][c])).append(' ').append(svgNum(ys[r][c]))
                        .append("L").append(svgNum(xs[rr][cc])).append(' ').append(svgNum(ys[rr][cc]));
                }
            }
        }
        for (int i = 0; i < levels.length; i++) {
            for (var pair : new Object[][] {{accentPaths[i], svgDebug ? debugColor : accent}, {sparkPaths[i], spark}}) {
                var d = (StringBuilder) pair[0];
                if (d.length() == 0) {
                    continue;
                }
                sb.append("<path d=\"").append(d).append("\" fill=\"none\" stroke=\"").append(pair[1])
                  .append("\" stroke-opacity=\"").append(svgNum(svgDebug ? 1.0 : opacity * levels[i]))
                  .append("\" stroke-width=\"").append(svgDebug ? "0.4" : "0.25").append("\"/>\n");
            }
        }
        var dots = new StringBuilder();
        for (int r = 0; r < rows; r++) {
            for (int c = 0; c < cols; c++) {
                if (!on[r][c] || !linked[r][c]) {
                    continue;
                }
                double px = xs[r][c] / w;
                double sparkP = 0.01 + 0.07 * px;
                if (!svgDebug && rnd.nextDouble() < sparkP) {
                    sb.append("<circle cx=\"").append(svgNum(xs[r][c])).append("\" cy=\"").append(svgNum(ys[r][c]))
                      .append("\" r=\"2.4\" fill=\"url(#spark)\"/>\n");
                    sb.append("<circle cx=\"").append(svgNum(xs[r][c])).append("\" cy=\"").append(svgNum(ys[r][c]))
                      .append("\" r=\"0.4\" fill=\"").append(spark).append("\"/>\n");
                } else {
                    dots.append("M").append(svgNum(xs[r][c])).append(' ').append(svgNum(ys[r][c])).append("h0.01");
                }
            }
        }
        if (dots.length() > 0) {
            sb.append("<path d=\"").append(dots).append("\" fill=\"none\" stroke=\"").append(svgDebug ? debugColor : accent)
              .append("\" stroke-opacity=\"").append(svgNum(svgDebug ? 1.0 : opacity * 0.7))
              .append("\" stroke-width=\"").append(svgDebug ? "0.8" : "0.6").append("\" stroke-linecap=\"round\"/>\n");
        }
    }

    static String svgRender(Theme theme, String kind, double w, double h) {
        long offset = switch (kind) {
            case "cover" -> 1;
            case "banner" -> 2;
            case "bands" -> 4;
            case "part" -> 5;
            default -> 3;
        };
        Random rnd = new Random(svgThemeSeed(theme) + offset);

        String base = svgColor(theme, "base");
        String deep = svgColor(theme, "deep");
        String line = svgColor(theme, "line");
        String accent = svgColor(theme, "accent");
        String spark = svgColor(theme, "spark");

        double r = switch (kind) {
            case "cover" -> 7;
            case "banner" -> 5.5;
            default -> 6;
        };
        double fillP = 0.10;
        double strokeP = 0.35;
        String outline = kind.equals("banner")
            ? " stroke=\"" + accent + "\" stroke-opacity=\"0.65\""
            : " stroke=\"" + line + "\"";

        var sb = new StringBuilder();
        sb.append("<svg xmlns=\"http://www.w3.org/2000/svg\" width=\"").append(svgNum(w)).append("mm\" height=\"")
          .append(svgNum(h)).append("mm\" viewBox=\"0 0 ").append(svgNum(w)).append(' ').append(svgNum(h)).append("\">\n");
        sb.append("<defs>\n");
        sb.append("<linearGradient id=\"bg\" x1=\"0\" y1=\"0\" x2=\"1\" y2=\"1\">")
          .append("<stop offset=\"0\" stop-color=\"").append(deep).append("\"/>")
          .append("<stop offset=\"1\" stop-color=\"").append(base).append("\"/></linearGradient>\n");
        String glowColor = kind.equals("part") ? svgLighten(accent, 0.55) : accent;
        sb.append("<radialGradient id=\"glow\">")
          .append("<stop offset=\"0\" stop-color=\"").append(glowColor).append("\" stop-opacity=\"")
          .append(kind.equals("part") ? "0.55" : "0.45").append("\"/>")
          .append("<stop offset=\"1\" stop-color=\"").append(glowColor).append("\" stop-opacity=\"0\"/></radialGradient>\n");
        if (kind.equals("bands")) {
            sb.append("<linearGradient id=\"tri\" x1=\"0\" y1=\"1\" x2=\"1\" y2=\"0\">")
              .append("<stop offset=\"0\" stop-color=\"").append(accent).append("\" stop-opacity=\"0.35\"/>")
              .append("<stop offset=\"0.65\" stop-color=\"").append(accent).append("\" stop-opacity=\"0\"/></linearGradient>\n");
            sb.append("<linearGradient id=\"tri2\" x1=\"1\" y1=\"1\" x2=\"0\" y2=\"0\">")
              .append("<stop offset=\"0\" stop-color=\"").append(accent).append("\" stop-opacity=\"0.35\"/>")
              .append("<stop offset=\"0.65\" stop-color=\"").append(accent).append("\" stop-opacity=\"0\"/></linearGradient>\n");
        }
        if (kind.equals("cover")) {
            sb.append("<radialGradient id=\"spark\">")
              .append("<stop offset=\"0\" stop-color=\"").append(spark).append("\" stop-opacity=\"0.28\"/>")
              .append("<stop offset=\"1\" stop-color=\"").append(spark).append("\" stop-opacity=\"0\"/></radialGradient>\n");
        }
        sb.append("</defs>\n");
        boolean flat = kind.equals("banner") || kind.equals("bands");
        String fill = svgDebug && kind.equals("cover") ? "#000000" : (flat ? base : "url(#bg)");
        sb.append("<rect width=\"").append(svgNum(w)).append("\" height=\"").append(svgNum(h))
          .append("\" fill=\"").append(fill).append("\"/>\n");

        if (!flat && !svgDebug) {
            double gx;
            double gy;
            double gr;
            if (kind.equals("part")) {
                // Huge glow in the bottom right corner: it lights the area where the part
                // page prints its outline, so the text stays readable on the dark gradient.
                gx = w * 0.88;
                gy = h * 0.90;
                gr = Math.max(w, h) * 0.85;
            } else if (kind.equals("cover")) {
                gx = w * 0.82;
                gy = h * 0.55;
                gr = Math.max(w, h) * 0.45;
            } else {
                gx = w * rnd.nextDouble();
                gy = h * rnd.nextDouble();
                gr = Math.max(w, h) * 0.45;
            }
            sb.append("<circle cx=\"").append(svgNum(gx)).append("\" cy=\"").append(svgNum(gy))
              .append("\" r=\"").append(svgNum(gr)).append("\" fill=\"url(#glow)\"/>\n");
        }

        if (kind.equals("banner")) {
            double dy = r * Math.sqrt(3);
            for (int q = -1; q * 1.5 * r <= w + r; q++) {
                double cx = q * 1.5 * r;
                double oddShift = (q & 1) == 1 ? dy / 2 : 0;
                for (int row = -1; row * dy + oddShift <= h + dy; row++) {
                    double cy = row * dy + oddShift;
                    double roll = rnd.nextDouble();
                    String d = svgHex(cx, cy, r, 0);
                    if (roll < fillP) {
                        sb.append("<path d=\"").append(d).append("\" fill=\"").append(line).append("\" fill-opacity=\"0.9\"/>\n");
                    } else if (roll < fillP + strokeP) {
                        sb.append("<path d=\"").append(d).append("\" fill=\"none\"").append(outline)
                          .append(" stroke-width=\"0.3\"/>\n");
                    }
                }
            }
        }

        if (kind.equals("cover")) {
            // Variant in use: one single mesh, small dots on every vertex, a few glowing
            // dots, denser on the right where the pattern is fully visible.
            svgMesh(sb, rnd, w, h, accent, spark, -0.35, 1.0, true);

            // Variant with two meshes: dimmer one behind, shifted left, without glowing dots.
            // svgMesh(sb, rnd, w, h, accent, spark, -0.35, 0.85, false);
            // svgMesh(sb, rnd, w, h, accent, spark, -0.09, 1.0, true);

            if (svgDebug) {
                svgBoundary(sb, w, h, -0.35, "#ff0000");
            }
        }
        if (kind.equals("wave")) {
            svgWaves(sb, rnd, w, h, accent);
        }
        if (kind.equals("bands")) {
            svgPeaks(sb, rnd, w, h, accent);
        }

        return sb.append("</svg>\n").toString();
    }

    public static void main(String[] args) throws Exception {
        Path configFile = discoverConfig();
        Path booksRoot = configFile.getParent().getParent().normalize();
        Map<String, Object> root = loadYaml(configFile);
        long seed = longValue(root, "seed", configFile, -1);
        svgOut = booksRoot.resolve(required(root, "output", configFile)).normalize();
        svgDebug = Boolean.getBoolean("svg.debug");
        List<Theme> themes = loadThemes(root, configFile, seed);

        // Fingerprint of everything that drives the output: the configuration,
        // the debug switch and the generator itself. When it matches the stored
        // stamp and every expected file exists, nothing is written, so a rebuild
        // only pays the JVM startup. `-Dsvg.force=true` bypasses the check.
        String configText = Files.readString(configFile, StandardCharsets.UTF_8);
        Path generator = booksRoot.resolve("src/main/generator/GenerateSvgBackgrounds.java");
        String generatorText = Files.isRegularFile(generator)
            ? Files.readString(generator, StandardCharsets.UTF_8)
            : "";
        String fingerprint = "config=" + configText
            + "\ndebug=" + svgDebug
            + "\ngenerator=" + generatorText;
        String stamp = HexFormat.of().formatHex(
            MessageDigest.getInstance("SHA-256").digest(fingerprint.getBytes(StandardCharsets.UTF_8)));
        Path stampFile = svgOut.resolve(".stamp");
        boolean upToDate = !Boolean.getBoolean("svg.force")
            && Files.isRegularFile(stampFile)
            && Files.readString(stampFile, StandardCharsets.UTF_8).trim().equals(stamp);
        if (upToDate) {
            for (Theme theme : themes) {
                for (String name : SVG_FILES) {
                    if (!Files.isRegularFile(svgOut.resolve(theme.id()).resolve(name))) {
                        upToDate = false;
                    }
                }
            }
        }

        if (upToDate) {
            System.out.println("svg backgrounds up to date in " + svgOut);
            return;
        }

        Files.createDirectories(svgOut);
        for (Theme theme : themes) {
            Path dir = svgOut.resolve(theme.id());
            Files.createDirectories(dir);
            Files.writeString(dir.resolve("cover.svg"), svgRender(theme, "cover", 210, 297), StandardCharsets.UTF_8);
            Files.writeString(dir.resolve("part.svg"), svgRender(theme, "part", 210, 297), StandardCharsets.UTF_8);
            Files.writeString(dir.resolve("banner-hexagon.svg"), svgRender(theme, "banner", 210, 94), StandardCharsets.UTF_8);
            Files.writeString(dir.resolve("banner-wave.svg"), svgRender(theme, "wave", 210, 94), StandardCharsets.UTF_8);
            Files.writeString(dir.resolve("banner-bands.svg"), svgRender(theme, "bands", 210, 94), StandardCharsets.UTF_8);
            System.out.println("generated " + dir + " (" + theme.name() + ")");
        }
        Files.writeString(stampFile, stamp + "\n", StandardCharsets.UTF_8);
    }

    static List<Theme> loadThemes(Map<String, Object> root, Path file, long seed) {
        Map<String, Object> themeMap = mapValue(root, "themes", file);
        List<Theme> themes = new ArrayList<>();
        for (String id : themeMap.keySet()) {
            Map<String, Object> theme = asMap(themeMap.get(id), file, "themes." + id);
            String name = required(theme, "name", file);
            long offset = longValue(theme, "seed", file, 0);
            Map<String, String> colors = new LinkedHashMap<>();
            for (String role : ROLES) {
                colors.put(role, color(theme, role, file));
            }
            themes.add(new Theme(id, name, seed + offset, colors));
        }
        if (themes.isEmpty()) {
            throw new IllegalArgumentException(file + ": 'themes' is empty");
        }
        return themes;
    }

    static String color(Map<String, Object> map, String key, Path file) {
        String value = required(map, key, file);
        if (!value.matches("#[0-9a-fA-F]{6}")) {
            throw new IllegalArgumentException(file + ": key '" + key
                + "' must be a #rrggbb colour, got '" + value + "'");
        }
        return value;
    }

    static long longValue(Map<String, Object> map, String key, Path file, long fallback) {
        Object value = map.get(key);
        if (value == null) {
            if (fallback >= 0) {
                return fallback;
            }
            throw new IllegalArgumentException(file + ": missing key '" + key + "'");
        }
        try {
            return Long.parseLong(value.toString().trim());
        } catch (NumberFormatException e) {
            throw new IllegalArgumentException(file + ": key '" + key + "' must be an integer, got '"
                + value + "'", e);
        }
    }

    // `config/themes.yaml` from the current directory, or from its `books`
    // sub-directory when the tool runs from the repository root.
    static Path discoverConfig() {
        String configured = System.getProperty("svg.config");
        if (configured != null && !configured.isBlank()) {
            return Path.of(configured).toAbsolutePath().normalize();
        }
        Path cwd = Path.of("").toAbsolutePath().normalize();
        for (Path candidate : List.of(
                cwd.resolve("config").resolve("themes.yaml"),
                cwd.resolve("books").resolve("config").resolve("themes.yaml"))) {
            if (Files.isRegularFile(candidate)) {
                return candidate.normalize();
            }
        }
        return cwd.resolve("config").resolve("themes.yaml");
    }

    static Map<String, Object> loadYaml(Path file) throws Exception {
        if (!Files.isRegularFile(file)) {
            throw new IllegalArgumentException("Missing configuration file: " + file);
        }
        LoaderOptions options = new LoaderOptions();
        options.setAllowDuplicateKeys(false);
        Object data;
        try (var reader = Files.newBufferedReader(file, StandardCharsets.UTF_8)) {
            data = new Yaml(options).load(reader);
        }
        return asMap(data, file, "root");
    }

    static Map<String, Object> mapValue(Map<String, Object> map, String key, Path file) {
        return asMap(map.get(key), file, key);
    }

    static Map<String, Object> asMap(Object value, Path file, String path) {
        if (!(value instanceof Map<?, ?> raw)) {
            throw new IllegalArgumentException(file + ": '" + path + "' must be a YAML mapping");
        }
        Map<String, Object> map = new LinkedHashMap<>();
        for (var entry : raw.entrySet()) {
            map.put(String.valueOf(entry.getKey()), entry.getValue());
        }
        return map;
    }

    static String required(Map<String, Object> map, String key, Path file) {
        Object value = map.get(key);
        if (value == null || value.toString().isBlank()) {
            throw new IllegalArgumentException(file + ": missing key '" + key + "'");
        }
        return value.toString().trim();
    }
}
