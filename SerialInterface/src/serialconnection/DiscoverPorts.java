package serialconnection;

import java.util.ArrayList;

import com.fazecast.jSerialComm.SerialPort;

public class DiscoverPorts {

    public static ArrayList<String> listPorts() {
        ArrayList<String> ports = new ArrayList<>();
        SerialPort[] commPorts = SerialPort.getCommPorts();
        for (SerialPort port : commPorts) {
            ports.add(port.getSystemPortName());
        }
        return ports;
    }
}
