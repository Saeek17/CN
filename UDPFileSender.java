
import java.io.*;
import java.net.*;
import java.nio.ByteBuffer;
import java.nio.charset.StandardCharsets;
import java.util.Scanner;

public class UDPFileSender {

    static final int PORT = 5000;
    static final int CHUNK_SIZE = 1200;

    static final int TIMEOUT = 1000;
    static final int MAX_RETRIES = 5;

    static final short MAGIC = 21828;
    static final byte VERSION = 1;

    static final byte TYPE_TEXT = 1;
    static final byte TYPE_AUDIO = 2;
    static final byte TYPE_VIDEO = 3;

    static final byte DATA_PACKET = 1;
    static final byte ACK_PACKET = 2;

    public static void main(String[] args) {

        Scanner sc = new Scanner(System.in);

        try {
            System.out.println("================================");
            System.out.println("        UDP FILE SENDER");
            System.out.println("================================");

            System.out.print("Enter receiver IP address: ");
            String receiverIP = sc.nextLine().trim();

            System.out.print("Enter file path: ");
            String filePath = sc.nextLine().trim();

            File file = new File(filePath);

            if (!file.exists()) {
                System.out.println("File does not exist.");
                return;
            }

            if (!file.isFile()) {
                System.out.println("The specified path is not a file.");
                return;
            }

            // Detect file type
            byte fileType = detectFileType(file.getName());

            long fileSize = file.length();

            // Calculate number of chunks
            int totalPackets =
                    (int) Math.ceil((double) fileSize / CHUNK_SIZE);

            System.out.println("\nFile information:");
            System.out.println("Name   : " + file.getName());
            System.out.println("Size   : " + fileSize + " bytes");
            System.out.println("Type   : " + getFileTypeName(fileType));
            System.out.println("Chunks : " + totalPackets);

            // Read file and divide it into chunks
            byte[][] chunks = new byte[totalPackets][];

            try (FileInputStream fis = new FileInputStream(file)) {

                for (int i = 0; i < totalPackets; i++) {

                    int chunkSize = (int) Math.min(
                            CHUNK_SIZE,
                            fileSize - (long) i * CHUNK_SIZE);

                    byte[] chunk = new byte[chunkSize];

                    int bytesRead = 0;

                    while (bytesRead < chunkSize) {

                        int count = fis.read(
                                chunk, bytesRead,
                                chunkSize - bytesRead);

                        if (count == -1) {
                            throw new IOException(
                                    "Could not read complete chunk.");
                        }

                        bytesRead += count;
                    }

                    chunks[i] = chunk;
                }
            }

            DatagramSocket socket = new DatagramSocket();

            socket.setSoTimeout(TIMEOUT);

            InetAddress receiverAddress =
                    InetAddress.getByName(receiverIP);

            System.out.println("\nStarting UDP file transfer...\n");

            // Send chunks one by one
            for (int i = 0; i < totalPackets; i++) {

                boolean acknowledged = false;
                int retries = 0;

                while (!acknowledged && retries < MAX_RETRIES) {

                    // Create data packet
                    byte[] packetData = createDataPacket(
                            file.getName(),
                            fileType,
                            i,
                            totalPackets,
                            fileSize,
                            chunks[i]
                    );

                    DatagramPacket sendPacket =
                            new DatagramPacket(
                                    packetData,
                                    packetData.length,
                                    receiverAddress,
                                    PORT
                            );

                    socket.send(sendPacket);

                    System.out.println(
                            "Sent packet " + (i + 1) +
                            "/" + totalPackets +
                            " | " + chunks[i].length + " bytes");

                    try {
                        // Wait for ACK
                        byte[] ackBuffer = new byte[64];

                        DatagramPacket ackPacket =
                                new DatagramPacket(
                                        ackBuffer,
                                        ackBuffer.length);

                        socket.receive(ackPacket);

                        int ackNumber = parseAck(ackPacket);

                        if (ackNumber == i &&
                            ackPacket.getAddress().equals(receiverAddress) &&
                            ackPacket.getPort() == PORT) {

                            acknowledged = true;

                            System.out.println(
                                    "ACK received for packet " +
                                    (i + 1));
                        }

                    } catch (SocketTimeoutException e) {

                        retries++;

                        System.out.println(
                                "Timeout for packet " + (i + 1) +
                                " | Retry " + retries);
                    }
                }

                if (!acknowledged) {

                    System.out.println(
                            "\nTransfer failed at packet " + (i + 1));

                    socket.close();
                    return;
                }
            }

            System.out.println("\n================================");
            System.out.println("      FILE TRANSFER COMPLETE");
            System.out.println("================================");
            System.out.println("File Name : " + file.getName());
            System.out.println("File Size : " + fileSize + " bytes");
            System.out.println("Packets   : " + totalPackets);
            System.out.println("File Type : " +
                    getFileTypeName(fileType));
            System.out.println("================================");

            socket.close();

        } catch (Exception e) {

            System.out.println("Error: " + e.getMessage());
            e.printStackTrace();

        } finally {
            sc.close();
        }
    }

    // Create a data packet
    static byte[] createDataPacket(
            String fileName,
            byte fileType,
            int sequenceNumber,
            int totalPackets,
            long fileSize,
            byte[] chunk) throws IOException {

        byte[] nameBytes;

        // Send filename only with first packet
        if (sequenceNumber == 0) {
            nameBytes = fileName.getBytes(StandardCharsets.UTF_8);
        } else {
            nameBytes = new byte[0];
        }

        // Header size = 25 bytes
        ByteBuffer buffer = ByteBuffer.allocate(
                25 + nameBytes.length + chunk.length);

        buffer.putShort(MAGIC);
        buffer.put(VERSION);
        buffer.put(DATA_PACKET);
        buffer.put(fileType);

        buffer.putInt(sequenceNumber);
        buffer.putInt(totalPackets);
        buffer.putLong(fileSize);

        buffer.putShort((short) nameBytes.length);
        buffer.putShort((short) chunk.length);

        buffer.put(nameBytes);
        buffer.put(chunk);

        return buffer.array();
    }

    // Read and validate ACK packet
    static int parseAck(DatagramPacket packet) {

        if (packet.getLength() != 8) {
            return -1;
        }

        ByteBuffer buffer = ByteBuffer.wrap(
                packet.getData(),
                packet.getOffset(),
                packet.getLength());

        short magic = buffer.getShort();
        byte version = buffer.get();
        byte type = buffer.get();
        int sequenceNumber = buffer.getInt();

        if (magic == MAGIC &&
            version == VERSION &&
            type == ACK_PACKET) {

            return sequenceNumber;
        }

        return -1;
    }

    // Detect file type using extension
    static byte detectFileType(String fileName) {

        String name = fileName.toLowerCase();

        if (name.endsWith(".txt") ||
            name.endsWith(".text") ||
            name.endsWith(".csv") ||
            name.endsWith(".java") ||
            name.endsWith(".c") ||
            name.endsWith(".cpp") ||
            name.endsWith(".py")) {

            return TYPE_TEXT;
        }

        if (name.endsWith(".mp3") ||
            name.endsWith(".wav") ||
            name.endsWith(".aac") ||
            name.endsWith(".m4a") ||
            name.endsWith(".ogg")) {

            return TYPE_AUDIO;
        }

        if (name.endsWith(".mp4") ||
            name.endsWith(".avi") ||
            name.endsWith(".mkv") ||
            name.endsWith(".mov") ||
            name.endsWith(".webm")) {

            return TYPE_VIDEO;
        }

        return TYPE_TEXT;
    }

    // Display file type
    static String getFileTypeName(byte type) {

        switch (type) {

            case TYPE_TEXT:
                return "TEXT";

            case TYPE_AUDIO:
                return "AUDIO";

            case TYPE_VIDEO:
                return "VIDEO";

            default:
                return "UNKNOWN";
        }
    }
}
