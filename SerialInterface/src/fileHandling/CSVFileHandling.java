package fileHandling;

import java.io.FileWriter;
import java.io.IOException;

import guiBlock.GUI;

public class CSVFileHandling {
    private static final char Deliminator = ',';

    static FileWriter fileWriter = null;

    public static synchronized boolean WriteFile(String Filename) {
        if (Filename == null || Filename.trim().isEmpty()) {
            return false;
        }
        try {
            if (fileWriter != null) {
                SaveCSV();
            }
            int lastSep = Math.max(Filename.lastIndexOf('/'), Filename.lastIndexOf('\\'));
            int lastDot = Filename.lastIndexOf('.');
            if (lastDot > lastSep) {
                Filename = Filename.substring(0, lastDot);
            }
            //System.out.println(Filename + ".csv"); Used for testing, done with it for now
            fileWriter = new FileWriter(Filename + ".csv");
            AppendCSV("Display One,Display Two");
            return true;
        } catch (IOException e1) {
            System.out.println("Error: File could not be created.");
            GUI.errorDialog("File could not be created.");
            e1.printStackTrace();
            fileWriter = null;
            return false;
        }
    }

    public static synchronized void AppendCSV(String DataIn) {
        if (fileWriter == null) {
            return;
        }
        try {
            fileWriter.append(DataIn);
            fileWriter.append(Deliminator);
            fileWriter.append("\r\n");
        } catch (IOException e) {
            System.out.println("Error: File could not be Appended.");
            GUI.errorDialog("Unable to append file.");
            e.printStackTrace();
        }
    }

    public static synchronized void SaveCSV() {
        if (fileWriter == null) {
            return;
        }
        try {
            fileWriter.flush();
            fileWriter.close();
        } catch (IOException e) {
            System.out.println("Error while flushing or closing the fileWriter.");
            GUI.errorDialog("Unable to close or flush the fileWriter.");
            e.printStackTrace();
        } finally {
            fileWriter = null;
        }
    }
}
