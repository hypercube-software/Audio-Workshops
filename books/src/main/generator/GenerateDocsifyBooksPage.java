// =============================================================================
// Generates the Docsify books pages from config/books/*.yaml.
//
// Launched by books/pom.xml (exec-maven-plugin, generate-resources phase) in
// source-file mode (`java -cp <tool-libs> GenerateDocsifyBooksPage.java`), with:
//   -Dbooks.config=<dir>   configuration directory (default: config)
//   -Dbooks.target=<dir>   directory of the compiled PDFs (default: <books>/target)
//   -Ddocsify.page=<file>  guides page to update (default: ../site/docs/workshop/sysex-guides.md)
//
// The generator updates 2 pages:
//
//   1. workshop/sysex-guides.md: the block between
//      <!-- BEGIN BOOKS TABLE --> and <!-- END BOOKS TABLE -->;
//   2. workshop/midi-sysex.md: every <book-card ...>...</book-card> element,
//      matched by its pdf attribute.
//
// The rest of the pages is left untouched. The table row order is the
// manufacturer, then the device, both case-insensitive. The Pages column comes
// from the page count of the compiled PDF, read with PDFBox. A PDF that was not
// compiled (a `-Dbooks.only` build) keeps the count already present in the page.
// A configured book with no <book-card> is reported as a warning, because the
// page presents every book in the chapter of its manufacturer.
//
// This is the JDK 11+ single-file source-code launcher, JEP 330 ("Launch
// Single-File Source-Code Programs"): the JDK compiles this file in memory and
// runs it, with no build step and no installed class. A marvel of the JDK.
// =============================================================================
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import org.apache.pdfbox.Loader;
import org.apache.pdfbox.pdmodel.PDDocument;
import org.yaml.snakeyaml.LoaderOptions;
import org.yaml.snakeyaml.Yaml;

public class GenerateDocsifyBooksPage {

    static final String BEGIN = "<!-- BEGIN BOOKS TABLE -->";
    static final String END = "<!-- END BOOKS TABLE -->";
    static final Pattern BOOK_CARD = Pattern.compile("(?s)<book-card\\b[^>]*>.*?</book-card>");
    static final Pattern PDF_ATTR = Pattern.compile("\\bpdf\\s*=\\s*\"([^\"]*)\"");

    record Book(
        String id,
        String brand,
        String device,
        String siteTitle,
        String title,
        String subtitle,
        String description,
        String pdf,
        String coverUrl) {}

    public static void main(String[] args) throws Exception {
        Path configDir = discoverConfig();
        Path booksRoot = configDir.getParent();
        Path workshopDir = booksRoot.resolve("../site/docs/workshop").normalize();
        Path guidesPage = Path.of(System.getProperty("docsify.page", workshopDir.resolve("sysex-guides.md").toString()))
            .toAbsolutePath()
            .normalize();
        Path sysexPage = workshopDir.resolve("midi-sysex.md").toAbsolutePath().normalize();

        List<Book> books = loadBooks(configDir.resolve("books"), booksRoot, workshopDir);
        Map<String, Integer> pages = pageCounts(books, targetDir(booksRoot));
        updateTablePage(guidesPage, books, pages);
        updateCardsPage(sysexPage, books);
        System.out.println("Docsify books page: " + guidesPage);
    }

    static Path targetDir(Path booksRoot) {
        String configured = System.getProperty("books.target");
        Path target = configured != null && !configured.isBlank()
            ? Path.of(configured)
            : booksRoot.resolve("target");
        return target.toAbsolutePath().normalize();
    }

    // The page count of every compiled PDF, keyed by PDF name. A book that was
    // not compiled in this build is absent from the map: the caller keeps the
    // count already written in the page.
    static Map<String, Integer> pageCounts(List<Book> books, Path target) {
        Map<String, Integer> counts = new LinkedHashMap<>();
        for (Book book : books) {
            Path pdf = target.resolve(book.pdf());
            if (!Files.isRegularFile(pdf)) {
                continue;
            }
            try (PDDocument document = Loader.loadPDF(pdf.toFile())) {
                counts.put(book.pdf(), document.getNumberOfPages());
            } catch (IOException e) {
                System.out.println("Warning: cannot read " + pdf + ": " + e.getMessage());
            }
        }
        return counts;
    }

    static List<Book> loadBooks(Path booksDir, Path booksRoot, Path siteDocs) throws IOException {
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
            String brand = required(map, "brand", file);
            List<String> models = listValue(map, "models", file);
            String device = optional(map, "device", join(brand, models));
            String title = required(map, "title", file);
            String subtitle = optional(map, "subtitle", "");
            String siteTitle = optional(map, "site-title", subtitle.isBlank() ? title : subtitle);
            Path cover = booksRoot.resolve(required(map, "cover", file)).normalize();
            books.add(new Book(
                id,
                brand,
                device,
                siteTitle,
                title,
                subtitle,
                required(map, "description", file),
                required(map, "pdf", file),
                coverUrl(siteDocs, cover)));
        }
        books.sort(Comparator
            .comparing(Book::brand, String.CASE_INSENSITIVE_ORDER)
            .thenComparing(Book::device, String.CASE_INSENSITIVE_ORDER));
        return books;
    }

    static String join(String brand, List<String> models) {
        return models.isEmpty() ? brand : brand + " " + String.join(" & ", models);
    }

    static String coverUrl(Path siteDocs, Path cover) {
        try {
            return siteDocs.relativize(cover).toString().replace('\\', '/');
        } catch (IllegalArgumentException e) {
            return cover.toString().replace('\\', '/');
        }
    }

    static String renderTable(List<Book> books, Map<String, Integer> pages) {
        StringBuilder out = new StringBuilder();
        out.append("| Cover | Manufacturer | Device | Title | Description | Pages | Download |\n");
        out.append("| :---: | --- | --- | --- | --- | :---: | --- |\n");
        for (Book book : books) {
            Integer count = pages.get(book.pdf());
            out.append("| ").append(coverCell(book))
                .append(" | ").append(manufacturerCell(book))
                .append(" | **").append(cell(book.device())).append("**")
                .append(" | ").append(cell(book.siteTitle()))
                .append(" | ").append(cell(book.description()))
                .append(" | ").append(count == null ? "\u2014" : count.toString())
                .append(" | <a href=\"").append(escapeHtml(pdfHref(book)))
                .append("\" target=\"_blank\" rel=\"noopener noreferrer\">PDF</a> |\n");
        }
        return out.toString().stripTrailing();
    }

    static String pdfHref(Book book) {
        return "../books/" + book.pdf();
    }

    static String coverCell(Book book) {
        return "<a class=\"guide-cover-link\" href=\"" + escapeHtml(pdfHref(book))
            + "\" target=\"_blank\" rel=\"noopener noreferrer\"><img class=\"guide-cover\" src=\""
            + escapeHtml(book.coverUrl()) + "\" alt=\"" + escapeHtml(book.device()) + " cover\"></a>";
    }

    static String manufacturerCell(Book book) {
        return "[" + escapeMarkdown(book.brand()) + "](midi-sysex.md#" + slug(book.brand()) + ")";
    }

    static String renderCard(Book book) {
        return "<book-card pdf=\"" + escapeHtml(pdfHref(book))
            + "\" cover=\"" + escapeHtml(book.coverUrl())
            + "\" title=\"" + escapeHtml(cardTitle(book)) + "\">\n"
            + book.description() + "\n</book-card>";
    }

    static String cardTitle(Book book) {
        String title = book.subtitle().isBlank()
            ? book.title()
            : book.title() + " \u2014 " + book.subtitle();
        return title.endsWith(".") ? title : title + ".";
    }

    static String cell(String text) {
        return text.replaceAll("\\s*\\R\\s*", " ")
            .replace("|", "\\|")
            .trim();
    }

    static String escapeMarkdown(String text) {
        return text.replace("[", "\\[").replace("]", "\\]");
    }

    static String escapeHtml(String text) {
        return text.replace("&", "&amp;")
            .replace("<", "&lt;")
            .replace(">", "&gt;")
            .replace("\"", "&quot;");
    }

    static String slug(String text) {
        return text.toLowerCase(Locale.ROOT)
            .replaceAll("[^a-z0-9]+", "-")
            .replaceAll("(^-|-$)", "");
    }

    static void updateTablePage(Path page, List<Book> books, Map<String, Integer> pages) throws IOException {
        if (!Files.isRegularFile(page)) {
            throw new IllegalArgumentException("Missing Docsify page: " + page);
        }
        String text = Files.readString(page, StandardCharsets.UTF_8);
        String newline = text.contains("\r\n") ? "\r\n" : "\n";

        Map<String, Integer> counts = withPreviousCounts(text, books, pages);
        String updated = replaceTable(text, renderTable(books, counts), newline, page);

        if (updated.equals(text)) {
            System.out.println("Docsify guides page up to date: " + page);
        } else {
            Files.writeString(page, updated, StandardCharsets.UTF_8);
            System.out.println("Docsify guides page updated: " + page);
        }
    }

    static void updateCardsPage(Path page, List<Book> books) throws IOException {
        if (!Files.isRegularFile(page)) {
            throw new IllegalArgumentException("Missing Docsify page: " + page);
        }
        String text = Files.readString(page, StandardCharsets.UTF_8);
        String newline = text.contains("\r\n") ? "\r\n" : "\n";

        String updated = replaceCards(text, books, newline);

        if (updated.equals(text)) {
            System.out.println("Docsify book cards up to date: " + page);
        } else {
            Files.writeString(page, updated, StandardCharsets.UTF_8);
            System.out.println("Docsify book cards updated: " + page);
        }
    }

    // The PDFs of a partial build (`-Dbooks.only`) are not in the target
    // directory: keep the count already written in the page rather than
    // blanking the column.
    static Map<String, Integer> withPreviousCounts(String text, List<Book> books, Map<String, Integer> pages) {
        Map<String, Integer> counts = new LinkedHashMap<>(pages);
        for (Book book : books) {
            if (counts.containsKey(book.pdf())) {
                continue;
            }
            Integer previous = previousPageCount(text, book.pdf());
            if (previous != null) {
                counts.put(book.pdf(), previous);
            } else {
                System.out.println("Warning: no page count for " + book.pdf()
                    + "; compile the book or keep its previous value in the page");
            }
        }
        return counts;
    }

    // The Pages cell sits just before the Download cell of its row.
    static Integer previousPageCount(String text, String pdf) {
        Pattern pattern = Pattern.compile(
            "\\|\\s*(\\d+)\\s*\\|\\s*(?:\\[PDF\\]\\((?:[^)]*/)?|<a\\b[^>]*href=\"(?:[^\"]*/)?)"
            + Pattern.quote(pdf) + "(?:\\)|\"[^>]*>PDF</a>)");
        Matcher matcher = pattern.matcher(text);
        return matcher.find() ? Integer.valueOf(matcher.group(1)) : null;
    }

    static String replaceTable(String text, String table, String newline, Path page) {
        int start = text.indexOf(BEGIN);
        int stop = text.indexOf(END);
        if (start < 0 || stop < 0 || stop < start) {
            throw new IllegalArgumentException(page + ": missing " + BEGIN + " / " + END + " markers");
        }
        String block = BEGIN + newline + newline
            + table.replace("\n", newline)
            + newline + newline + END;
        return text.substring(0, start) + block + text.substring(stop + END.length());
    }

    static String replaceCards(String text, List<Book> books, String newline) {
        Map<String, Book> byPdf = new LinkedHashMap<>();
        for (Book book : books) {
            byPdf.put(book.pdf(), book);
        }

        Set<String> found = new LinkedHashSet<>();
        Matcher matcher = BOOK_CARD.matcher(text);
        StringBuilder out = new StringBuilder();
        while (matcher.find()) {
            String card = matcher.group();
            Matcher pdfMatcher = PDF_ATTR.matcher(card);
            if (!pdfMatcher.find()) {
                throw new IllegalArgumentException("book-card without pdf attribute: " + card);
            }
            String pdf = pdfMatcher.group(1).replace('\\', '/');
            pdf = pdf.substring(pdf.lastIndexOf('/') + 1);
            Book book = byPdf.get(pdf);
            if (book == null) {
                throw new IllegalArgumentException("book-card references unknown PDF: " + pdf);
            }
            found.add(pdf);
            matcher.appendReplacement(out,
                Matcher.quoteReplacement(renderCard(book).replace("\n", newline)));
        }
        matcher.appendTail(out);

        for (Book book : books) {
            if (!found.contains(book.pdf())) {
                System.out.println("Warning: no <book-card> for " + book.pdf()
                    + " in the Docsify page; add one to the chapter of " + book.brand());
            }
        }
        return out.toString();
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
            List<String> result = new ArrayList<>();
            for (String item : text.split(",")) {
                String trimmed = item.trim();
                if (!trimmed.isEmpty()) {
                    result.add(trimmed);
                }
            }
            return result;
        }
        throw new IllegalArgumentException(file + ": key '" + key
            + "' must be a YAML list or a comma-separated string");
    }
}
