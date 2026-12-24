package com.hypercube.mpm.javafx.widgets.dialog;

import com.hypercube.mpm.javafx.JavaFxTestSupport;
import com.hypercube.util.javafx.controller.ControllerHelper;
import javafx.fxml.FXMLLoader;
import javafx.scene.Node;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.w3c.dom.Document;
import org.w3c.dom.Element;

import javax.xml.parsers.DocumentBuilderFactory;
import java.net.URL;

import static org.junit.jupiter.api.Assertions.assertNotNull;

/**
 * The SceneBuilder kit loads a {@code fx:root} FXML with {@link FXMLLoader} and no Spring
 * context: it instantiates the declared {@code type} with a no-argument constructor and passes
 * that instance to {@code setRoot}. Reproduce that load headlessly so an abstract root type, a
 * missing no-argument controller or a failing expression breaks the build instead of the editor.
 */
class SceneBuilderPreviewTest {

    @BeforeAll
    static void startJavaFX() throws Exception {
        JavaFxTestSupport.startToolkit();
    }

    @ParameterizedTest
    @ValueSource(strings = {
            "project/ProjectDialog.fxml",
            "sysex/SysexToolboxDialog.fxml",
            "ports/DevicesPortsDialog.fxml",
            "modulation/ModulationMatrixDialog.fxml",
            "server/ServerSettingsDialog.fxml",
            "client/ClientSettingsDialog.fxml",
            "sonobus/SonoBusMissingDialog.fxml",
            "sonobus/SonoBusVstDialog.fxml"
    })
    void fxmlLoadsWithoutSpringContext(String fxml) throws Exception {
        URL resource = MpmDialog.class.getResource(fxml);
        assertNotNull(resource, fxml);
        Document document = DocumentBuilderFactory.newInstance()
                .newDocumentBuilder()
                .parse(resource.openStream());
        Element root = document.getDocumentElement();
        Class<?> rootType = Class.forName(root.getAttribute("type"));
        ControllerHelper.setSpringContext(null);
        ControllerHelper.setNonSceneBuilderLaunch(false);
        JavaFxTestSupport.runOnFxThread(() -> {
            Node rootInstance = (Node) rootType.getConstructor()
                    .newInstance();
            FXMLLoader loader = new FXMLLoader(resource);
            loader.setRoot(rootInstance);
            loader.load();
        });
    }
}
