import java.net.*;
import java.io.*;

public class ServerARQ {

    public static void main(String[] args) throws Exception {

        DatagramSocket socket = new DatagramSocket(3333);

        BufferedReader br = new BufferedReader(
                new InputStreamReader(System.in));

        int expectedSequenceNumber = 0;
        int pendingAckSequence = -1;
        String receivedMessage = "";

        System.out.println("STOP-AND-WAIT ARQ SERVER");
        System.out.println("Waiting for bits...\n");

        while (true) {

            byte[] data = new byte[1024];
            DatagramPacket packet =
                    new DatagramPacket(data, data.length);

            socket.receive(packet);

            String frame = new String(
                    packet.getData(), 0, packet.getLength());

            if (frame.equals("END")) {
                System.out.println("\nTRANSMISSION COMPLETED");
                System.out.println("Complete Message: " + receivedMessage);
                break;
            }

            String[] parts = frame.split(":");
            int seq = Integer.parseInt(parts[0]);
            String bit = parts[1];

            System.out.println("\nReceived bit: " + bit
                    + " | Sequence: " + seq);

            boolean newBit = (seq == expectedSequenceNumber);

            if (newBit) {
                receivedMessage += bit;
                expectedSequenceNumber = 1 - expectedSequenceNumber;
                pendingAckSequence = seq;

                System.out.println("New bit accepted.");
                System.out.println("Message so far: " + receivedMessage);

            } else {
                System.out.println("Duplicate bit received.");
                System.out.println("Message unchanged: " + receivedMessage);

                // If this bit was already acknowledged,
                // resend its ACK without asking again.
                if (seq != pendingAckSequence) {
                    sendAck(socket, packet, seq);
                    System.out.println("Duplicate ACK sent automatically.");
                    continue;
                }
            }

            // Ask for ACK for a new bit or a pending retransmission.
            System.out.print("Send ACK? (yes/no): ");
            String choice = br.readLine().trim();

            if (choice.equalsIgnoreCase("yes")) {
                sendAck(socket, packet, seq);
                System.out.println("ACK" + seq + " sent.");

                pendingAckSequence = -1;

            } else {
                System.out.println("ACK skipped. Waiting for retransmission.");
            }
        }

        socket.close();
    }

    private static void sendAck(
            DatagramSocket socket,
            DatagramPacket receivedPacket,
            int sequenceNumber) throws IOException {

        String ack = "ACK" + sequenceNumber;
        byte[] ackData = ack.getBytes();

        DatagramPacket ackPacket = new DatagramPacket(
                ackData,
                ackData.length,
                receivedPacket.getAddress(),
                receivedPacket.getPort());

        socket.send(ackPacket);
    }
}
