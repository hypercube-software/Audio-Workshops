package com.hypercube.mpm.javafx.widgets.dialog;

import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.w3c.dom.Document;
import org.w3c.dom.Element;

import javax.xml.parsers.DocumentBuilderFactory;
import java.net.URL;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class MpmDialogConventionTest {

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
    void editingDialogsExtendMpmDialogAndDeclareTheirTitle(String fxml) throws Exception {
        URL resource = MpmDialog.class.getResource(fxml);
        assertNotNull(resource, fxml);
        Document document = DocumentBuilderFactory.newInstance()
                .newDocumentBuilder()
                .parse(resource.openStream());
        Element root = document.getDocumentElement();
        assertEquals("fx:root", root.getTagName());
        assertEquals(MpmDialog.class.getName(), root.getAttribute("type"));
        assertFalse(root.getAttribute("title")
                .isBlank());
        assertFalse(hasDirectChildWithStyleClass(root, "mpmDialogShadow"));
        assertFalse(hasDirectChildWithStyleClass(root, "mpmDialog"));
        assertFalse(hasDirectChildWithStyleClass(root, "dialogTitle"));
        assertTrue(root.getElementsByTagName("padding")
                .getLength() == 0);
    }

    private static boolean hasDirectChildWithStyleClass(Element root, String styleClass) {
        for (var node = root.getFirstChild(); node != null; node = node.getNextSibling()) {
            if (node instanceof Element element && element.getAttribute("styleClass")
                    .contains(styleClass)) {
                return true;
            }
        }
        return false;
    }
}
