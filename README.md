# SerialInterface
A program to connect and receive data from the GW-Instek GDM-8251A DMM.

## Building a Runnable JAR

This project uses Maven and [jSerialComm](https://fazecast.github.io/jSerialComm/) (which bundles native serial libraries for Windows, macOS, and Linux inside the JAR—no external `rxtxSerial.dll` or Eclipse runtime setup required).

### Prerequisites
- JDK 8 or newer
- Apache Maven 3.6+

### Build
```bash
mvn clean package
```

This builds a self-contained runnable fat JAR at:
```text
target/SerialInterface.jar
```

### Run
```bash
java -jar target/SerialInterface.jar
```

You can also double-click `target/SerialInterface.jar` on systems configured to open `.jar` files with Java.

## Importing into Eclipse
Use **File → Import → Maven → Existing Maven Projects** and select this repository root directory.
