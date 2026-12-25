package serialconnection;

import fileHandling.CSVFileHandling;
import guiBlock.GUI;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.net.URL;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;

import static org.junit.jupiter.api.Assertions.*;

class SerialInterfaceTest {

    @AfterEach
    void tearDown() {
        Datapool.disconnect();
        CSVFileHandling.SaveCSV();
    }

    @Test
    void discoverPortsLoadsNativeLibraryAndReturnsList() {
        ArrayList<String> ports = DiscoverPorts.listPorts();
        assertNotNull(ports, "DiscoverPorts.listPorts() should return a non-null list");
    }

    @Test
    void iconResourceIsPackagedOnClasspath() {
        URL iconUrl = GUI.class.getResource("/icon/IOIOI_mini.png");
        assertNotNull(iconUrl, "Icon resource /icon/IOIOI_mini.png must be loadable from the classpath");
        assertNotNull(GUI.IOIOIcon);
        assertTrue(GUI.IOIOIcon.getIconWidth() > 0, "Loaded ImageIcon should have positive width");
    }

    @Test
    void connectRejectsInvalidOrMissingPort() {
        Datapool datapool = new Datapool();
        assertThrows(IOException.class, () -> datapool.connect(null, 115200));
        assertThrows(IOException.class, () -> datapool.connect("noport", 115200));
        assertThrows(IOException.class, () -> datapool.connect("NON_EXISTENT_SERIAL_PORT_999", 115200));
        assertFalse(Datapool.isPortOpen());
    }

    @Test
    void csvHandlingSupportsDotsInParentDirectoryAndLogsReadings(@TempDir Path tempDir) throws IOException {
        Path dottedDir = Files.createDirectory(tempDir.resolve("dir.with.dots"));
        Path targetBase = dottedDir.resolve("readings");

        assertTrue(CSVFileHandling.WriteFile(targetBase.toString()));
        Datapool.SerialRead("+1.23456E+00,+0.00000E+00");
        Datapool.SerialRead("STATUS_OK");
        CSVFileHandling.SaveCSV();

        Path expectedCsv = dottedDir.resolve("readings.csv");
        assertTrue(Files.exists(expectedCsv), "CSV file should be created with .csv extension");
        String content = new String(Files.readAllBytes(expectedCsv), StandardCharsets.UTF_8);
        assertTrue(content.contains("Display One,Display Two,"), "CSV should contain header");
        assertTrue(content.contains("+1.23456E+00,+0.00000E+00,"), "CSV should contain scientific-notation reading");
        assertFalse(content.contains("STATUS_OK"), "Non-measurement responses should not be written to CSV");
    }
}
