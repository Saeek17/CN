
import java.net.*;
import java.io.*;

public class ClientARQ {

    public static void main(String[] args) throws Exception {

        DatagramSocket socket = new DatagramSocket();

        BufferedReader br = new BufferedReader(
                new InputStreamReader(System.in));

        InetAddress serverAddress =
                InetAddress.getByName("localhost");

        int serverPort = 3333;

        // Timeout = 6 seconds
        socket.setSoTimeout(6000);

        // 1-bit sequence number
        int sequenceNumber = 0;

        System.out.print("Enter binary message: ");
        String message = br.readLine();

        // Validate input
        if (message == null || !message.matches("[01]+")) {
            System.out.println("Please enter only 0 and 1.");
            socket.close();
            return;
        }

        System.out.println("\nSending message bit by bit...\n");

        // Send ONE BIT AT A TIME
        for (int i = 0; i < message.length(); i++) {

            char bit = message.charAt(i);
            boolean acknowledged = false;

            while (!acknowledged) {

                // Frame contains sequence number + data bit
                String frame = sequenceNumber + ":" + bit;
                byte[] sendData = frame.getBytes();

                DatagramPacket sendPacket = new DatagramPacket(
                        sendData,
                        sendData.length,
                        serverAddress,
                        serverPort);

                // Send one bit
                socket.send(sendPacket);

                System.out.println(
                        "Sent bit: " + bit
                        + " | Sequence No: " + sequenceNumber);

                try {
                    byte[] receiveData = new byte[1024];

                    DatagramPacket receivePacket =
                            new DatagramPacket(
                                    receiveData,
                                    receiveData.length);

                    System.out.println("Waiting for ACK...");

                    socket.receive(receivePacket);

                    String ack = new String(
                            receivePacket.getData(),
                            0,
                            receivePacket.getLength());

                    // Check ACK
                    if (ack.equals("ACK" + sequenceNumber)) {

                        System.out.println(
                                "ACK received: " + ack);

                        acknowledged = true;

                        // Toggle sequence number: 0 <-> 1
                        sequenceNumber = 1 - sequenceNumber;

                    } else {
                        System.out.println(
                                "Unexpected ACK received: " + ack);
                    }

                } catch (SocketTimeoutException e) {

                    System.out.println(
                            "Timeout! ACK not received.");

                    System.out.println(
                            "Retransmitting bit " + bit);
                }
            }
        }

        System.out.println(
                "\nComplete message transmitted successfully!");

        socket.close();
        br.close();
    }
}
