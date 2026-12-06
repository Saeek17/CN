
import java.net.*;
import java.nio.charset.StandardCharsets;

public class ServerARQ {

    public static void main(String[] args) throws Exception {

        DatagramSocket socket = new DatagramSocket(3333);

        int expectedSequenceNumber = 0;
        String receivedMessage = "";

        System.out.println("Receiver started...");
        System.out.println("Waiting for bits...\n");

        while (true) {

            byte[] receiveData = new byte[1024];

            DatagramPacket receivePacket = new DatagramPacket(
                    receiveData,
                    receiveData.length);

            // Receive one-bit frame
            socket.receive(receivePacket);

            String frame = new String(
                    receivePacket.getData(),
                    0,
                    receivePacket.getLength(),
                    StandardCharsets.UTF_8);

            // Frame format: sequenceNumber:dataBit
            String[] parts = frame.split(":");

            if (parts.length != 2
                    || !parts[0].matches("[01]")
                    || !parts[1].matches("[01]")) {

                System.out.println("Invalid frame received!");
                continue;
            }

            int sequenceNumber = Integer.parseInt(parts[0]);
            String bit = parts[1];

            System.out.println("\nBit received: " + bit
                    + " | Sequence Number: " + sequenceNumber);

            // Sequence validation
            if (sequenceNumber == expectedSequenceNumber) {

                System.out.println("New bit accepted.");

                receivedMessage += bit;

                System.out.println(
                        "Message so far: " + receivedMessage);

                // Toggle expected sequence number
                expectedSequenceNumber =
                        1 - expectedSequenceNumber;

            } else {

                System.out.println("Duplicate bit received!");
                System.out.println("Not adding it again.");
            }

            // 70% chance of sending ACK, 30% chance of dropping it
            boolean sendAck = Math.random() > 0.3;

            if (sendAck) {

                String ack = "ACK" + sequenceNumber;

                byte[] ackData =
                        ack.getBytes(StandardCharsets.UTF_8);

                DatagramPacket ackPacket = new DatagramPacket(
                        ackData,
                        ackData.length,
                        receivePacket.getAddress(),
                        receivePacket.getPort());

                socket.send(ackPacket);

                System.out.println("ACK sent: " + ack);

            } else {

                System.out.println(
                        "SIMULATING ACK LOSS: "
                        + "ACK dropped intentionally!");
            }
        }
    }
}
