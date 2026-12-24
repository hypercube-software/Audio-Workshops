import org.w3c.dom.Document;
import org.w3c.dom.Element;
import org.w3c.dom.Node;
import org.w3c.dom.NodeList;
import org.w3c.dom.ProcessingInstruction;
import org.xml.sax.SAXException;

import javax.xml.parsers.DocumentBuilder;
import javax.xml.parsers.DocumentBuilderFactory;
import javax.xml.parsers.ParserConfigurationException;
import java.io.File;
import java.io.FileWriter;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Collectors;
import java.util.stream.IntStream;
import java.util.stream.Stream;

/*
This Java source-file script (run with `java JavaFXGenerator.java`) generates the
right Node class for all FXML using fx:root. This is required to be able to use
SceneBuilder.
*/
public class JavaFXGenerator {

    private static final String BASE_DIR = "./src/main/java";
    private static final String OUTPUT_DIR = "./target/generated-sources";

    public static void main(String[] args) {
        System.out.println("===========================================================================");
        System.out.println("JavaFXGenerator: build widget from FXML files   ");
        System.out.println("Running in directory: " + System.getProperty("user.dir"));
        System.out.println("Input directory     : " + BASE_DIR);
        System.out.println("Output directory    : " + OUTPUT_DIR);
        System.out.println("===========================================================================");

        try {
            generate();
        } catch (Exception e) {
            System.err.println("Error during generation: " + e.toString());
            System.exit(-1);
        }
    }

    private static void generate() throws IOException {
        Files.createDirectories(Paths.get(OUTPUT_DIR));

        try (Stream<Path> paths = Files.walk(Paths.get(BASE_DIR))) {
            paths.filter(Files::isRegularFile)
                    .filter(path -> path.toString().endsWith(".fxml"))
                    .forEach(path -> {
                        try {
                            File fxmlFile = path.toFile();
                            DocumentBuilderFactory dbFactory = DocumentBuilderFactory.newInstance();
                            DocumentBuilder dBuilder = dbFactory.newDocumentBuilder();
                            Document doc = dBuilder.parse(fxmlFile);
                            doc.getDocumentElement().normalize();

                            List<String> javaFxImports = extractImports(doc);

                            Element fxRoot = (Element) doc.getElementsByTagName("fx:root").item(0);
                            if (fxRoot != null && fxRoot.hasAttribute("type")) {
                                String typeAttribute = fxRoot.getAttribute("type");
                                String className = calculateClassName(path);
                                checkRootTypeInstantiable(typeAttribute, path);

                                List<String> widgetProperties = extractPropertiesDefinitions(fxRoot);

                                var result = fxRoot.getElementsByTagName("fx:define");
                                if (result.getLength() > 0) {
                                    Element fxDefine = (Element) result.item(0);
                                    NodeList childNodes = fxDefine.getChildNodes();
                                    for (int idx = 0; idx < childNodes.getLength(); idx++) {
                                        Node child = childNodes.item(idx);
                                        if (child instanceof Element element) {
                                            String id = element.getAttribute("fx:id");
                                            System.out.println("Widget property: " + id);
                                            widgetProperties.add(id);
                                        }
                                    }
                                }

                                String javaCode = generateJavaCode(className, typeAttribute, javaFxImports, widgetProperties);
                                String relativePath = Paths.get(BASE_DIR).relativize(path).getParent().toString();
                                if (!relativePath.isEmpty()) {
                                    relativePath = relativePath + File.separator;
                                }
                                String javaFile = relativePath + className.substring(className.lastIndexOf(".") + 1) + ".java";
                                System.out.println("Generate: " + javaFile);
                                writeJavaFile(Paths.get(OUTPUT_DIR), javaFile, javaCode, className);
                            } else {
                                System.out.println("Warning, skip file: " + path + ", fx:root tag or 'type' attribute not found.");
                            }
                        } catch (ParserConfigurationException | SAXException | IOException e) {
                            throw new RuntimeException(e);
                        }
                    });
        }
    }

    /**
     * SceneBuilder instantiates the {@code type} of {@code <fx:root>} directly with FXMLLoader.
     * An abstract class or interface in the module cannot be instantiated and breaks the preview
     * with an InstantiationException, so reject it at generation time.
     */
    private static void checkRootTypeInstantiable(String typeAttribute, Path fxmlPath) throws IOException {
        if (!typeAttribute.contains(".")) {
            return;
        }
        Path sourceFile = Paths.get(BASE_DIR, typeAttribute.replace('.', File.separatorChar) + ".java");
        if (!Files.isRegularFile(sourceFile)) {
            return;
        }
        String simpleName = typeAttribute.substring(typeAttribute.lastIndexOf('.') + 1);
        String source = Files.readString(sourceFile);
        Pattern abstractType = Pattern.compile("\\babstract\\s+(?:class|record)\\s+" + Pattern.quote(simpleName) + "\\b");
        Pattern interfaceType = Pattern.compile("\\binterface\\s+" + Pattern.quote(simpleName) + "\\b");
        if (abstractType.matcher(source)
                .find() || interfaceType.matcher(source)
                        .find()) {
            throw new IllegalStateException("Invalid fx:root type in " + fxmlPath + ": " + typeAttribute
                    + " is abstract. SceneBuilder instantiates the fx:root type directly and cannot instantiate an abstract class.");
        }
    }

    private static void writeJavaFile(Path directory, String fileName, String content, String className) throws IOException {
        String packagePath = className.substring(0, className.lastIndexOf(".")).replace(".", File.separator);
        Path packageDir = directory.resolve(packagePath);
        Files.createDirectories(packageDir);
        Path filePath = directory.resolve(fileName);
        try (FileWriter writer = new FileWriter(filePath.toFile())) {
            writer.write(content);
        }
    }

    private static String calculateClassName(Path filePath) {
        String relativePath = Paths.get(BASE_DIR).relativize(filePath).toString();
        String fileName = filePath.getFileName().toString();
        return relativePath
                .replace(File.separator, ".")
                .replace(fileName, fileName.replace(".fxml", ""));
    }

    private static List<String> extractPropertiesDefinitions(Element fxRoot) {
        Pattern propertyDefinition = Pattern.compile("DEFINE PROPERTY ([A-Za-z0-9><:.]+)");
        NodeList childNodes = fxRoot.getChildNodes();
        List<String> properties = IntStream.range(0, childNodes.getLength())
                .mapToObj(childNodes::item)
                .filter(node -> node.getNodeType() == Node.COMMENT_NODE)
                .filter(node -> node.getTextContent()
                        .contains("DEFINE PROPERTY"))
                .map(node -> {
                    Matcher m = propertyDefinition.matcher(node.getTextContent());
                    if (m.find()) {
                        return Optional.of(m.group(1));
                    } else {
                        return Optional.<String>empty();
                    }
                })
                .flatMap(Optional::stream)
                .collect(Collectors.toList());
        return properties;
    }

    private static List<String> extractImports(Document doc) {
        List<String> imports = new ArrayList<>();
        NodeList children = doc.getChildNodes();

        for (int i = 0; i < children.getLength(); i++) {
            Node node = children.item(i);

            if (node.getNodeType() == Node.PROCESSING_INSTRUCTION_NODE) {
                ProcessingInstruction pi = (ProcessingInstruction) node;

                if ("import".equals(pi.getTarget())) {
                    imports.add(pi.getData().trim());
                }
            }
        }
        return imports;
    }

    private static String generateJavaCode(String className, String typeAttribute, List<String> javaFxImports, List<String> widgetProperties) {
        String packageName = className.substring(0, className.lastIndexOf("."));
        String simpleClassName = className.substring(className.lastIndexOf(".") + 1);
        String fxmlImports = javaFxImports.stream().map(i -> "import %s;".formatted(i)).collect(Collectors.joining("\n"));
        String properties = widgetProperties.stream()
                .map(property -> {
                    System.out.println("Widget property: " + property);
                    String[] v = property.split(":");
                    String propertyName = v.length == 2 ? v[1] : v[0];
                    String propertyType = v.length == 2 ? v[0] : "String";
                    String parametricType = "";
                    String propertyInnerType = propertyType;
                    String camelPropertyName = propertyName.substring(0, 1)
                            .toUpperCase() + propertyName.substring(1);
                    if (propertyType.contains(".")) {
                        propertyInnerType = propertyType;
                        parametricType = "<" + propertyInnerType + ">";
                        propertyType = "Object";
                    }
                    return """
                                // PROPERTY @@NAME@@ ------------------------------------------------
                                private final @@TYPE@@Property@@ParametricType@@ @@NAME@@ = new Simple@@TYPE@@Property@@ParametricType@@();
                                public @@INNER_TYPE@@ get@@CAMELNAME@@() {
                                    return @@NAME@@.get();
                                }
                                public void set@@CAMELNAME@@(@@INNER_TYPE@@ value) {
                                    this.@@NAME@@.set(value);
                                }
                                public @@TYPE@@Property@@ParametricType@@ @@NAME@@Property() {
                                    return @@NAME@@;
                                }
                            """.replace("@@NAME@@", propertyName)
                            .replace("@@TYPE@@", propertyType)
                            .replace("@@INNER_TYPE@@", propertyInnerType)
                            .replace("@@ParametricType@@", parametricType)
                            .replace("@@CAMELNAME@@", camelPropertyName);
                })
                .collect(Collectors.joining());

        String installPropertiesListeners = widgetProperties.stream()
                .map(property -> {
                    String[] v = property.split(":");
                    String propertyName = v.length == 2 ? v[1] : v[0];
                    String propertyType = v.length == 2 ? v[0] : "String";
                    if (propertyType.contains("javafx.event.EventHandler")) {
                        String paramType = propertyType.replaceAll(".*<|>", "");
                        return """
                               \t\tpropertiesHelper.declareEventHandlerListener("@@NAME@@",@@NAME@@Property(),@@CLASS@@);
                               \t""".replace("@@NAME@@", propertyName)
                                .replace("@@CLASS@@", paramType + ".class");
                    } else if (propertyType.contains(".")) {
                        // SimpleObjectProperty
                        return """
                               \t\tpropertiesHelper.declareListener("@@NAME@@",@@NAME@@Property(),@@CLASS@@);
                               \t""".replace("@@NAME@@", propertyName)
                                .replace("@@CLASS@@", propertyType + ".class");
                    } else {
                        // StringProperty and other simple types
                        return """
                               \t\tpropertiesHelper.declareListener("@@NAME@@",@@NAME@@Property());
                               \t""".replace("@@NAME@@", propertyName);
                    }
                })
                .collect(Collectors.joining());

        return """
                package @@PKG@@;

                import com.hypercube.util.javafx.controller.ControllerHelper;
                import com.hypercube.util.javafx.view.View;
                import com.hypercube.util.javafx.view.properties.PropertiesHelper;
                import javafx.scene.Scene;
                @@FXML_IMPORTS@@
                import javafx.beans.property.*;

                //
                // THIS FILE IS GENERATED, DON'T EDIT IT
                //
                public class @@CLS@@ extends @@SUPERCLS@@ implements View<@@CLS@@Controller> {
                    PropertiesHelper propertiesHelper = new PropertiesHelper(this);

                    public @@CLS@@() {
                        ControllerHelper.loadFXML(this);
                        if (ControllerHelper.isNonSceneBuilderLaunch()) {
                            propertiesHelper.installSceneObserver();
                    @@LISTENERS@@
                        }
                    }

                    @Override
                    public @@CLS@@Controller getCtrl() {
                        return ControllerHelper.getController(this);
                    }

                @@PROPS@@
                }
                """
                .replace("@@PKG@@", packageName)
                .replace("@@CLS@@", simpleClassName)
                .replace("@@SUPERCLS@@", typeAttribute)
                .replace("@@FXML_IMPORTS@@", fxmlImports)
                .replace("@@LISTENERS@@", installPropertiesListeners)
                .replace("@@PROPS@@", properties);
    }
}
