import java.net.DatagramPacket;
import java.net.DatagramSocket;
import java.net.InetAddress;
import java.nio.charset.StandardCharsets;
import java.util.Scanner;
import java.util.Set;
import java.util.TreeSet;

public class GoBackN_Server {
    private static final int PORT = 3333;

    public static void main(String[] args) {
        Set<Integer> receivedFrames = new TreeSet<>();
        try (DatagramSocket socket = new DatagramSocket(PORT); Scanner input = new Scanner(System.in)) {
            System.out.println("Go-Back-N receiver listening on UDP port " + PORT + "...");
            InetAddress clientAddress = null;
            int clientPort = -1, sequenceSpace = -1, totalFrames = -1;
            int ackNumber = 1;
            boolean started = false;

            while (true) {
                DatagramPacket packet = receivePacket(socket);
                String message = packetText(packet);
                if (message.startsWith("START:")) {
                    String[] parts = message.split(":");
                    if (parts.length != 3) continue;
                    try {
                        int bits = Integer.parseInt(parts[1]);
                        int count = Integer.parseInt(parts[2]);
                        if (bits < 1 || bits > 10 || count < 1) continue;
                        clientAddress = packet.getAddress();
                        clientPort = packet.getPort();
                        sequenceSpace = 1 << bits;
                        totalFrames = count;
                        ackNumber = 1;
                        receivedFrames.clear();
                        started = true;
                        send(socket, "READY", clientAddress, clientPort);
                        System.out.println("\nClient connected. Window size: " + (sequenceSpace - 1)
                                + ", total frames: " + totalFrames + "\n");
                    } catch (NumberFormatException ignored) { }
                    continue;
                }
                if (!started || !packet.getAddress().equals(clientAddress) || packet.getPort() != clientPort) continue;
                if ("END".equals(message)) {
                    printCompletion(receivedFrames, totalFrames);
                    break;
                }
                if (!message.startsWith("DATA:") && !"BATCH_END".equals(message)) continue;

                // Read and display every frame in the batch before asking for one ACK.
                if (message.startsWith("DATA:")) {
                    String[] fields = message.split(":");
                    if (fields.length != 4 || !fields[3].matches("[01]")) continue;
                    try {
                        int frame = Integer.parseInt(fields[1]);
                        int seq = Integer.parseInt(fields[2]);
                        int bit = Integer.parseInt(fields[3]);
                        if (frame < 1 || frame > totalFrames || seq != (frame - 1) % sequenceSpace) continue;
                        System.out.println("Received frame " + frame + " | Sequence No: " + seq
                                + " | Data Bit: " + bit);
                        receivedFrames.add(frame);
                    } catch (NumberFormatException ignored) { }
                    continue;
                }

                System.out.println();
                System.out.print("Send ACK " + ackNumber + "? (yes/no): ");
                String answer = input.nextLine().trim();
                if (answer.equalsIgnoreCase("yes") || answer.equalsIgnoreCase("y")) {
                    send(socket, "ACK:" + ackNumber, clientAddress, clientPort);
                    System.out.println("ACK " + ackNumber + " sent.\n");
                    ackNumber++;
                } else {
                    send(socket, "NACK:" + ackNumber, clientAddress, clientPort);
                    System.out.println("ACK " + ackNumber + " not sent; requested window will be retransmitted.\n");
                }
            }
        } catch (Exception e) {
            System.out.println("Server error: " + e.getMessage());
            e.printStackTrace();
        }
    }

    private static void printCompletion(Set<Integer> receivedFrames, int totalFrames) {
        System.out.println("\n========== RECEIVER DONE ==========");
        System.out.println("Total unique frames received: " + receivedFrames.size() + " / " + totalFrames);
        if (receivedFrames.size() == totalFrames) System.out.println("All frames received successfully.");
        else System.out.println("Some frames are still missing.");
    }

    private static DatagramPacket receivePacket(DatagramSocket socket) throws Exception {
        byte[] buffer = new byte[2048];
        DatagramPacket packet = new DatagramPacket(buffer, buffer.length);
        socket.receive(packet);
        return packet;
    }

    private static String packetText(DatagramPacket packet) {
        return new String(packet.getData(), packet.getOffset(), packet.getLength(), StandardCharsets.UTF_8).trim();
    }

    private static void send(DatagramSocket socket, String message, InetAddress address, int port) throws Exception {
        byte[] data = message.getBytes(StandardCharsets.UTF_8);
        socket.send(new DatagramPacket(data, data.length, address, port));
    }
}
