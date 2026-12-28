// =============================================================================
// Compiles every book described by config/books/*.yaml.
//
// Launched by books/pom.xml (exec-maven-plugin, generate-resources phase) in
// source-file mode (`java -cp <tool-libs> CompileTypstBooks.java`), with:
//
// This is the JDK 11+ single-file source-code launcher, JEP 330 ("Launch
// Single-File Source-Code Programs"): the JDK compiles this file in memory and
// runs it, with no build step and no installed class. A marvel of the JDK.
//
//   -Dbooks.config=<dir>       configuration directory (default: config)
//   -Dbooks.target=<dir>       output directory of the PDFs (default: target)
//   -Dbooks.only=<id,id>       compile only those books (empty = every book)
//   -Dtypst.executable=<path>  Typst CLI (default: typst on PATH)
//
// One book = one YAML file in <books.config>/books/. The file name is the book
// id used by -Dbooks.only. It declares the Typst root, the entry point, the
// theme, the PDF name, the Docsify cover and the metadata of the book:
//
//   title: AKAI MPK-261
//   subtitle: Sysex and Memory Reference
//   brand: AKAI
//   models:
//     - MPK-261
//   description: >-
//     A 61-key MIDI controller...
//   theme: green
//   root: src/main/typst
//   entry: akai-mpk261/main.typ
//   pdf: akai-mpk-261-sysex-guide.pdf
//   cover: ../site/docs/workshop/assets/akai-mpk-261-sysex-guide-cover.webp
//
// The theme is passed to Typst with --input book-theme=<theme>: settings.typ
// then picks the matching generated SVG set, so changing the theme here changes
// the artwork of the PDF without editing main.typ.
//
// Every path in a config file is relative to the books module (the parent of
// the configuration directory), so the build works whatever the current
// directory of Maven is.
//
// The PDFs of every book go to books/target/. A book is always compiled with
// --no-pdf-tags: Typst tags the PDF for screen readers, which accounts for
// about two thirds of the file, while the bookmarks, the links and the text
// stay. Remove the flag here if a PDF/UA build is ever needed.
// =============================================================================
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

import org.yaml.snakeyaml.LoaderOptions;
import org.yaml.snakeyaml.Yaml;

public class CompileTypstBooks {

    // Every file the SVG generator writes for a theme. Compiling a book with a
    // theme whose artwork is missing produces a Typst error far from its cause,
    // so the check happens here, before any compilation.
    static final List<String> THEME_FILES =
        List.of("cover.svg", "part.svg", "banner-hexagon.svg", "banner-wave.svg", "banner-bands.svg");

    record Book(
        String id,
        String title,
        String subtitle,
        String brand,
        List<String> models,
        String description,
        String theme,
        Path root,
        Path entry,
        String pdf,
        Path cover) {}

    public static void main(String[] args) throws Exception {
        Path configDir = discoverConfig();
        Path booksRoot = configDir.getParent();
        Path target = Path.of(System.getProperty("books.target", booksRoot.resolve("target").toString()))
            .toAbsolutePath().normalize();
        Set<String> only = splitList(System.getProperty("books.only", ""));

        List<Book> books = loadBooks(configDir.resolve("books"), booksRoot);
        Set<String> knownIds = books.stream().map(Book::id).collect(Collectors.toCollection(LinkedHashSet::new));
        Set<String> unknown = new LinkedHashSet<>(only);
        unknown.removeAll(knownIds);
        if (!unknown.isEmpty()) {
            throw new IllegalArgumentException("Unknown book id(s) in books.only: " + unknown
                + ". Available book ids: " + knownIds);
        }
        checkThemes(configDir.resolve("themes.yaml"), booksRoot, books);
        List<Book> selected = books.stream()
            .filter(book -> only.isEmpty() || only.contains(book.id()))
            .toList();
        if (selected.isEmpty()) {
            throw new IllegalArgumentException("No book matches books.only=" + only
                + ". Available book ids: " + books.stream().map(Book::id).collect(Collectors.joining(", ")));
        }

        Files.createDirectories(target);
        String typst = System.getProperty("typst.executable", "typst");
        for (Book book : selected) {
            compile(typst, booksRoot, target, book);
        }
        System.out.println("Compiled " + selected.size() + " book(s) into " + target);
    }

    static void compile(String typst, Path booksRoot, Path target, Book book) throws IOException, InterruptedException {
        Path pdf = target.resolve(book.pdf());
        System.out.println("Compiling " + book.id() + " (" + book.title() + ") -> " + pdf.getFileName());
        List<String> command = List.of(
            typst,
            "compile",
            "--no-pdf-tags",
            "--root", book.root().toString(),
            "--input", "book-theme=" + book.theme(),
            book.entry().toString(),
            pdf.toString());
        ProcessBuilder builder = new ProcessBuilder(command)
            .directory(booksRoot.toFile())
            .inheritIO();
        Process process;
        try {
            process = builder.start();
        } catch (IOException e) {
            throw new IOException("Cannot run '" + typst
                + "'. Install the Typst CLI and put it on PATH, or pass -Dtypst.executable=<path>.", e);
        }
        int status = process.waitFor();
        if (status != 0) {
            throw new IllegalStateException("Typst failed for book '" + book.id() + "' (exit code " + status + ")");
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
        if (files.isEmpty()) {
            throw new IllegalArgumentException("No book configuration in " + booksDir);
        }
        List<Book> books = new ArrayList<>();
        for (Path file : files) {
            String id = file.getFileName().toString().replaceFirst("\\.yaml$", "");
            Map<String, Object> map = loadYaml(file);
            Path root = booksRoot.resolve(required(map, "root", file)).normalize();
            String entryName = optional(map, "entry", id + "/main.typ");
            Path entry = root.resolve(entryName).normalize();
            if (!Files.isRegularFile(entry)) {
                throw new IllegalArgumentException(file + ": entry point not found: " + entry);
            }
            Path cover = booksRoot.resolve(required(map, "cover", file)).normalize();
            books.add(new Book(
                id,
                required(map, "title", file),
                optional(map, "subtitle", ""),
                required(map, "brand", file),
                listValue(map, "models", file),
                required(map, "description", file),
                required(map, "theme", file),
                root,
                entry,
                required(map, "pdf", file),
                cover));
        }
        return books;
    }

    // The book names a theme, the themes file owns its colours and its seed.
    // A book whose theme is unknown, or whose generated files are missing, is
    // reported before Typst starts, with the command that repairs it.
    static void checkThemes(Path themesFile, Path booksRoot, List<Book> books) throws IOException {
        Map<String, Object> themes = loadYaml(themesFile);
        Set<String> known = mapValue(themes, "themes", themesFile).keySet();
        Path generated = booksRoot.resolve(required(themes, "output", themesFile)).normalize();
        for (Book book : books) {
            if (!known.contains(book.theme())) {
                throw new IllegalArgumentException("Book '" + book.id() + "' uses theme '" + book.theme()
                    + "', which is not listed in " + themesFile + " (themes: " + known + ")");
            }
            for (String name : THEME_FILES) {
                Path asset = generated.resolve(book.theme()).resolve(name);
                if (!Files.isRegularFile(asset)) {
                    throw new IllegalStateException("Missing artwork " + asset
                        + ". Run the build without skipping the initialize phase (mvn package -f books/pom.xml).");
                }
            }
        }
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

    static String optional(Map<String, Object> map, String key, String fallback) {
        Object value = map.get(key);
        return value == null ? fallback : value.toString().trim();
    }

    static List<String> listValue(Map<String, Object> map, String key, Path file) {
        Object value = map.get(key);
        if (value == null) {
            return List.of();
        }
        if (value instanceof List<?> items) {
            List<String> result = new ArrayList<>();
            for (Object item : items) {
                String text = String.valueOf(item).trim();
                if (!text.isEmpty()) {
                    result.add(text);
                }
            }
            return result;
        }
        if (value instanceof String text) {
            return new ArrayList<>(splitList(text));
        }
        throw new IllegalArgumentException(file + ": key '" + key
            + "' must be a YAML list or a comma-separated string");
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
}
