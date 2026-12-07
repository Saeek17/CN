
import java.io.*;
import java.net.*;
import java.nio.ByteBuffer;
import java.nio.charset.StandardCharsets;
import java.util.HashMap;
import java.util.Map;
import java.util.Scanner;

public class UDPFileReceiver {

    static final int PORT = 5000;

    static final short MAGIC = 21828;
    static final byte VERSION = 1;

    static final byte DATA_PACKET = 1;
    static final byte ACK_PACKET = 2;

    public static void main(String[] args) {

        Scanner sc = new Scanner(System.in);

        try {
            System.out.println("================================");
            System.out.println("       UDP FILE RECEIVER");
            System.out.println("================================");

            System.out.print("Enter output directory: ");
            String directory = sc.nextLine().trim();

            File outputDir = new File(directory);

            if (!outputDir.exists()) {
                outputDir.mkdirs();
            }

            DatagramSocket socket = new DatagramSocket(PORT);

            System.out.println("\nReceiver started.");
            System.out.println("Listening on UDP port: " + PORT);
            System.out.println("Waiting for file...\n");

            // Stores received chunks using sequence numbers
            Map<Integer, byte[]> receivedChunks = new HashMap<>();

            String fileName = null;
            long fileSize = 0;
            int totalPackets = 0;
            byte fileType = 0;

            boolean complete = false;

            while (!complete) {

                byte[] buffer = new byte[65535];

                DatagramPacket packet =
                        new DatagramPacket(buffer, buffer.length);

                socket.receive(packet);

                ByteBuffer data = ByteBuffer.wrap(
                        packet.getData(), 0, packet.getLength());

                // Read packet header
                short magic = data.getShort();
                byte version = data.get();
                byte packetType = data.get();

                if (magic != MAGIC ||
                    version != VERSION ||
                    packetType != DATA_PACKET) {

                    System.out.println("Invalid packet received.");
                    continue;
                }

                fileType = data.get();

                int sequenceNumber = data.getInt();
                totalPackets = data.getInt();
                fileSize = data.getLong();

                short nameLength = data.getShort();
                short dataLength = data.getShort();

                // Read filename (present only in first packet)
                if (nameLength > 0) {

                    byte[] nameBytes = new byte[nameLength];

                    data.get(nameBytes);

                    fileName = new String(
                            nameBytes, StandardCharsets.UTF_8);
                }

                // Read actual file data
                byte[] chunk = new byte[dataLength];

                data.get(chunk);

                if (fileName == null ||
                    sequenceNumber < 0 ||
                    sequenceNumber >= totalPackets ||
                    dataLength < 0 ||
                    dataLength > 1200 ||
                    dataLength > data.remaining() + dataLength) {

                    // Invalid packet
                    continue;
                }

                // Store only new packets
                if (!receivedChunks.containsKey(sequenceNumber)) {

                    receivedChunks.put(sequenceNumber, chunk);

                    System.out.println(
                            "Received packet " +
                            (sequenceNumber + 1) + "/" +
                            totalPackets +
                            " | " + dataLength + " bytes");
                }

                // Send ACK for received packet
                sendAck(
                        socket,
                        packet.getAddress(),
                        packet.getPort(),
                        sequenceNumber
                );

                // Check whether all packets arrived
                if (receivedChunks.size() == totalPackets) {

                    System.out.println("\nAll packets received.");
                    System.out.println("Reconstructing file...");

                    File outputFile = new File(outputDir, fileName);

                    try (FileOutputStream fos =
                                 new FileOutputStream(outputFile)) {

                        // Write chunks in correct order
                        for (int i = 0; i < totalPackets; i++) {

                            byte[] chunkData = receivedChunks.get(i);

                            if (chunkData == null) {
                                throw new IOException(
                                        "Missing packet: " + i);
                            }

                            fos.write(chunkData);
                        }
                    }

                    System.out.println("\n================================");
                    System.out.println("         FILE RECEIVED");
                    System.out.println("================================");
                    System.out.println("File Name : " + fileName);
                    System.out.println("File Size : " + fileSize + " bytes");
                    System.out.println("Packets   : " + totalPackets);
                    System.out.println("File Type : " +
                            getFileTypeName(fileType));
                    System.out.println("Saved At  : " +
                            outputFile.getAbsolutePath());
                    System.out.println("================================");

                    complete = true;
                }
            }

            socket.close();

        } catch (Exception e) {

            System.out.println("Error: " + e.getMessage());
            e.printStackTrace();

        } finally {
            sc.close();
        }
    }

    // Send acknowledgment to sender
    static void sendAck(
            DatagramSocket socket,
            InetAddress address,
            int port,
            int sequenceNumber) throws IOException {

        ByteBuffer buffer = ByteBuffer.allocate(8);

        buffer.putShort(MAGIC);
        buffer.put(VERSION);
        buffer.put(ACK_PACKET);
        buffer.putInt(sequenceNumber);

        byte[] ackData = buffer.array();

        DatagramPacket ackPacket =
                new DatagramPacket(
                        ackData,
                        ackData.length,
                        address,
                        port);

        socket.send(ackPacket);
    }

    // Display file type
    static String getFileTypeName(byte type) {

        switch (type) {

            case 1:
                return "TEXT";

            case 2:
                return "AUDIO";

            case 3:
                return "VIDEO";

            default:
                return "UNKNOWN";
        }
    }
}
