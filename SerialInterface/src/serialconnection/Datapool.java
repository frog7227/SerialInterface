package serialconnection;

import com.fazecast.jSerialComm.SerialPort;
import com.fazecast.jSerialComm.SerialPortEvent;
import com.fazecast.jSerialComm.SerialPortMessageListener;
import commsCommander.IOCommander;
import fileHandling.CSVFileHandling;
import guiBlock.GUI;

import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.nio.charset.StandardCharsets;

/**
 * Manages serial communication with the GDM-8251A using jSerialComm's
 * event-driven message listener so serial I/O works cleanly inside a standalone JAR.
 */
public class Datapool {
    //-- begin global vars
    public static int DataDestination = 0;
    public static volatile boolean commActive;
    public static SerialPort commPort;
    public static InputStream in;
    public static OutputStream out;
    private static final Object WRITE_LOCK = new Object();
    //-- end global vars

    public synchronized void connect(String portName, int baudRate) throws Exception {
        if (portName == null || portName.trim().isEmpty() || "noport".equals(portName)) {
            throw new IOException("No serial port selected.");
        }

        // Close any previously open connection before opening a new one.
        disconnect();

        SerialPort serialPort;
        try {
            serialPort = SerialPort.getCommPort(portName);
        } catch (com.fazecast.jSerialComm.SerialPortInvalidPortException e) {
            throw new IOException("Invalid serial port: " + portName, e);
        }
        serialPort.setComPortParameters(baudRate, 8, SerialPort.ONE_STOP_BIT, SerialPort.NO_PARITY);
        serialPort.setComPortTimeouts(SerialPort.TIMEOUT_READ_SEMI_BLOCKING, 100, 0);

        if (!serialPort.openPort()) {
            throw new IOException("Unable to open serial port: " + portName);
        }

        commPort = serialPort;
        in = serialPort.getInputStream();
        out = serialPort.getOutputStream();
        commActive = true;
        SerialWriter.setOutputStream(out);

        serialPort.addDataListener(new SerialReader());
    }

    public static synchronized void disconnect() {
        commActive = false;
        SerialWriter.setOutputStream(null);

        if (commPort != null) {
            try {
                commPort.removeDataListener();
            } catch (Exception ignored) {
                // Best-effort cleanup on disconnect
            }
            if (out != null) {
                try {
                    out.close();
                } catch (IOException ignored) {
                    // Best-effort cleanup on disconnect
                }
                out = null;
            }
            if (in != null) {
                try {
                    in.close();
                } catch (IOException ignored) {
                    // Best-effort cleanup on disconnect
                }
                in = null;
            }
            commPort.closePort();
            commPort = null;
        }
    }

    public static synchronized boolean isPortOpen() {
        return commPort != null && commPort.isOpen();
    }

    /**
     * Handles complete newline-delimited messages coming from the serial port.
     */
    public static class SerialReader implements SerialPortMessageListener {
        private static final byte[] NEWLINE_DELIMITER = new byte[] { (byte) '\n' };

        @Override
        public int getListeningEvents() {
            return SerialPort.LISTENING_EVENT_DATA_RECEIVED;
        }

        @Override
        public byte[] getMessageDelimiter() {
            return NEWLINE_DELIMITER;
        }

        @Override
        public boolean delimiterIndicatesEndOfMessage() {
            return true;
        }

        @Override
        public void serialEvent(SerialPortEvent event) {
            byte[] delimitedMessage = event.getReceivedData();
            if (delimitedMessage == null || delimitedMessage.length == 0) {
                return;
            }

            String received = new String(delimitedMessage, StandardCharsets.US_ASCII)
                    .replace("\r", "")
                    .replace("\n", "");
            if (!received.isEmpty()) {
                SerialRead(received);
            }
        }
    }

    /**
     * Writes SCPI/instrument commands terminated with CRLF to the active serial port.
     */
    public static class SerialWriter {
        private static volatile OutputStream out;

        public SerialWriter(OutputStream out) {
            SerialWriter.out = out;
        }

        public static void setOutputStream(OutputStream out) {
            synchronized (WRITE_LOCK) {
                SerialWriter.out = out;
            }
        }

        public static void Send(String command) {
            synchronized (WRITE_LOCK) {
                OutputStream currentOut = out;
                if (currentOut == null || !isPortOpen()) {
                    System.err.println("Cannot write to serial port: port is not open.");
                    return;
                }
                try {
                    byte[] payload = (command + "\r\n").getBytes(StandardCharsets.US_ASCII);
                    currentOut.write(payload);
                    currentOut.flush();
                } catch (IOException e) {
                    e.printStackTrace();
                    System.err.println("Oh Fiddlesticks! I could not write anything to the serial port or its buffer!");
                }
            }
        }
    }

    public static void SerialRead(String received) {
        if (received.indexOf('E') != -1) {
            CSVFileHandling.AppendCSV(received);
            GUI.AppendText(received);
            System.out.println(received);
        } else {
            IOCommander.processCommand(received);
        }
    }
}


