// =============================================================================
// Renders the first page of each book PDF as a WebP, for the Docsify site.
//
// Launched by books/pom.xml (exec-maven-plugin, prepare-package phase) in
// source-file mode (`java -cp <tool-libs> GenerateBookCovers.java`), with:
//
// This is the JDK 11+ single-file source-code launcher, JEP 330 ("Launch
// Single-File Source-Code Programs"): the JDK compiles this file in memory and
// runs it, with no build step and no installed class. A marvel of the JDK.
//
//   -Dbooks.config=<dir>       configuration directory (default: config)
//   -Dbooks.target=<dir>       directory of the PDFs (default: target)
//   -Dbooks.only=<id,id>       render only those books (empty = every book)
//   -Dcover.dpi=<float>        render resolution (default 150)
//   -Dcover.quality=<float>    WebP quality 0..1 (default 0.85)
//   -Dcover.max-width=<int>    cap the rendered width in pixels (default 800)
//
// The book configuration owns the PDF name and the cover path
// (config/books/<book>.yaml):
//
//   pdf: akai-mpk-261-sysex-guide.pdf
//   cover: ../site/docs/workshop/assets/akai-mpk-261-sysex-guide-cover.webp
//
// Both paths are relative to the books module; the PDF is read from
// books.target, the WebP is written where the configuration says, which is
// site/docs/workshop/assets/ so midi-sysex.md references it without any copy step.
//
// The PDFs are A4 portrait: at 150 dpi the first page is about 1240 x 1753
// pixels, then it is scaled down to cover.max-width (800 px), which keeps the
// thumbnails light while staying sharp enough to zoom.
//
// Unlike the SVG generator, there is no stamp: the PDFs are rebuilt on every
// `mvn clean package`, so the covers are rendered again too. The render is
// deterministic for a given PDF, dpi and quality, so an unchanged book
// produces the same WebP bytes.
// =============================================================================
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.image.BufferedImage;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

import javax.imageio.IIOImage;
import javax.imageio.ImageIO;
import javax.imageio.ImageWriteParam;
import javax.imageio.ImageWriter;
import javax.imageio.stream.ImageOutputStream;

import com.luciad.imageio.webp.WebPWriteParam;
import org.apache.pdfbox.Loader;
import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.rendering.PDFRenderer;
import org.yaml.snakeyaml.LoaderOptions;
import org.yaml.snakeyaml.Yaml;

public class GenerateBookCovers {

    record Book(String id, String pdf, Path cover) {}

    public static void main(String[] args) throws Exception {
        Path configDir = discoverConfig();
        Path booksRoot = configDir.getParent();
        Path target = Path.of(System.getProperty("books.target", booksRoot.resolve("target").toString()))
            .toAbsolutePath().normalize();
        Set<String> only = splitList(System.getProperty("books.only", ""));
        float dpi = Float.parseFloat(System.getProperty("cover.dpi", "150"));
        float quality = Float.parseFloat(System.getProperty("cover.quality", "0.85"));
        int maxWidth = Integer.parseInt(System.getProperty("cover.max-width", "800"));
        List<Book> books = loadBooks(configDir.resolve("books"), booksRoot);
        Set<String> knownIds = new LinkedHashSet<>();
        for (Book book : books) {
            knownIds.add(book.id());
        }
        Set<String> unknown = new LinkedHashSet<>(only);
        unknown.removeAll(knownIds);
        if (!unknown.isEmpty()) {
            throw new IllegalArgumentException("Unknown book id(s) in books.only: " + unknown
                + ". Available book ids: " + knownIds);
        }
        for (Book book : books) {
            if (!only.isEmpty() && !only.contains(book.id())) {
                continue;
            }
            Path pdf = target.resolve(book.pdf());
            if (!Files.isRegularFile(pdf)) {
                throw new IllegalStateException("Missing PDF " + pdf + " for book '" + book.id()
                    + "'. Compile the book before rendering its cover.");
            }
            renderFirstPage(pdf, book.cover(), dpi, quality, maxWidth);
        }
    }

    static List<Book> loadBooks(Path booksDir, Path booksRoot) throws IOException {
        if (!Files.isDirectory(booksDir)) {
            throw new IllegalArgumentException("Missing book configuration directory: " + booksDir);
        }
        List<Path> files;
        try (var stream = Files.list(booksDir)) {
            files = stream
                .filter(path -> path.getFileName().toString().endsWith(".yaml"))
                .sorted()
                .toList();
        }
        List<Book> books = new ArrayList<>();
        for (Path file : files) {
            String id = file.getFileName().toString().replaceFirst("\\.yaml$", "");
            Map<String, Object> map = loadYaml(file);
            books.add(new Book(
                id,
                required(map, "pdf", file),
                booksRoot.resolve(required(map, "cover", file)).normalize()));
        }
        return books;
    }

    // `config` from the current directory, or from its `books` sub-directory
    // when Maven runs from the repository root. -Dbooks.config wins.
    static Path discoverConfig() {
        String configured = System.getProperty("books.config");
        if (configured != null && !configured.isBlank()) {
            return Path.of(configured).toAbsolutePath().normalize();
        }
        Path cwd = Path.of("").toAbsolutePath().normalize();
        for (Path candidate : List.of(cwd.resolve("config"), cwd.resolve("books").resolve("config"))) {
            if (Files.isDirectory(candidate)) {
                return candidate.normalize();
            }
        }
        return cwd.resolve("config");
    }

    static Map<String, Object> loadYaml(Path file) throws IOException {
        if (!Files.isRegularFile(file)) {
            throw new IllegalArgumentException("Missing configuration file: " + file);
        }
        LoaderOptions options = new LoaderOptions();
        options.setAllowDuplicateKeys(false);
        Object data;
        try (var reader = Files.newBufferedReader(file, StandardCharsets.UTF_8)) {
            data = new Yaml(options).load(reader);
        }
        if (!(data instanceof Map<?, ?> raw)) {
            throw new IllegalArgumentException(file + ": the configuration must be a YAML mapping");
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

    static Set<String> splitList(String value) {
        Set<String> items = new LinkedHashSet<>();
        for (String item : value.split(",")) {
            String trimmed = item.trim();
            if (!trimmed.isEmpty()) {
                items.add(trimmed);
            }
        }
        return items;
    }

    static void renderFirstPage(Path pdf, Path cover, float dpi, float quality, int maxWidth) throws IOException {
        Files.createDirectories(cover.toAbsolutePath().getParent());
        BufferedImage image;
        try (PDDocument document = Loader.loadPDF(pdf.toFile())) {
            image = new PDFRenderer(document).renderImageWithDPI(0, dpi);
        }
        if (image.getWidth() > maxWidth) {
            image = scaleToWidth(image, maxWidth);
        }
        writeWebp(image, cover, quality);
        System.out.printf(Locale.ROOT, "generated %s (%dx%d, max width %d px)%n",
            cover, image.getWidth(), image.getHeight(), maxWidth);
    }

    // Scales down to maxWidth, preserving the aspect ratio. Rendered at dpi and
    // then downsampled with bicubic interpolation, so the text stays clean.
    static BufferedImage scaleToWidth(BufferedImage image, int maxWidth) {
        int height = (int) Math.round(image.getHeight() * (double) maxWidth / image.getWidth());
        BufferedImage scaled = new BufferedImage(maxWidth, height, BufferedImage.TYPE_INT_RGB);
        Graphics2D g = scaled.createGraphics();
        g.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BICUBIC);
        g.setRenderingHint(RenderingHints.KEY_RENDERING, RenderingHints.VALUE_RENDER_QUALITY);
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g.drawImage(image, 0, 0, maxWidth, height, null);
        g.dispose();
        return scaled;
    }

    // Encodes to a byte array first, then Files.write: writing straight into a
    // FileImageOutputStream would not truncate an existing, larger file, leaving
    // stale trailing bytes behind the WebP end marker and bloating the file.
    static void writeWebp(BufferedImage image, Path out, float quality) throws IOException {
        ImageWriter writer = ImageIO.getImageWritersByMIMEType("image/webp").next();
        ByteArrayOutputStream bytes = new ByteArrayOutputStream();
        try (ImageOutputStream ios = ImageIO.createImageOutputStream(bytes)) {
            writer.setOutput(ios);
            WebPWriteParam param = new WebPWriteParam(writer.getLocale());
            param.setCompressionMode(ImageWriteParam.MODE_EXPLICIT);
            param.setCompressionType(param.getCompressionTypes()[WebPWriteParam.LOSSY_COMPRESSION]);
            param.setCompressionQuality(quality);
            writer.write(null, new IIOImage(image, null, null), param);
        } finally {
            writer.dispose();
        }
        Files.write(out, bytes.toByteArray());
    }
}
