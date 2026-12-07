
import java.net.*;

public class ClientARQ {

    public static void main(String[] args) throws Exception {

        DatagramSocket socket = new DatagramSocket();

        InetAddress serverAddress =
                InetAddress.getByName("localhost");

        int serverPort = 3333;

        // Wait up to 5 seconds for an ACK
        socket.setSoTimeout(5000);

        String message = "1010";

        int sequenceNumber = 0;

        System.out.println("================================");
        System.out.println("       STOP-AND-WAIT ARQ");
        System.out.println("          CLIENT");
        System.out.println("================================");
        System.out.println("Message: " + message);
        System.out.println("Timeout: 5 seconds\n");

        for (int i = 0; i < message.length(); i++) {

            char bit = message.charAt(i);
            boolean acknowledged = false;

            while (!acknowledged) {

                String frame = sequenceNumber + ":" + bit;
                byte[] sendData = frame.getBytes();

                DatagramPacket sendPacket =
                        new DatagramPacket(
                                sendData,
                                sendData.length,
                                serverAddress,
                                serverPort);

                socket.send(sendPacket);

                System.out.println(
                        "Sent Bit: " + bit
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

                    if (ack.equals("ACK" + sequenceNumber)) {

                        System.out.println("ACK Received: " + ack);

                        acknowledged = true;

                        // Clear old ACKs before sending the next bit
                        socket.setSoTimeout(200);

                        try {
                            while (true) {

                                byte[] oldData = new byte[1024];

                                DatagramPacket oldPacket =
                                        new DatagramPacket(
                                                oldData,
                                                oldData.length);

                                socket.receive(oldPacket);

                                String oldAck = new String(
                                        oldPacket.getData(),
                                        0,
                                        oldPacket.getLength());

                                System.out.println(
                                        "Ignoring queued old ACK: "
                                        + oldAck);
                            }

                        } catch (SocketTimeoutException e) {
                            // No more ACKs arrived during the short wait
                        }

                        // Restore the normal 5-second timeout
                        socket.setSoTimeout(5000);

                        // Alternate sequence number: 0 -> 1 -> 0
                        sequenceNumber = 1 - sequenceNumber;

                        System.out.println();

                    } else {

                        System.out.println(
                                "Incorrect ACK received: " + ack);

                        System.out.println(
                                "Waiting for the correct ACK.\n");
                    }

                } catch (SocketTimeoutException e) {

                    System.out.println(
                            "\nTIMEOUT! ACK not received within 5 seconds.");

                    System.out.println(
                            "Retransmitting the same bit: " + bit);

                    System.out.println(
                            "Sequence Number remains: "
                            + sequenceNumber + "\n");
                }
            }
        }

        // Tell the server that transmission is complete
        byte[] endData = "END".getBytes();

        DatagramPacket endPacket =
                new DatagramPacket(
                        endData,
                        endData.length,
                        serverAddress,
                        serverPort);

        socket.send(endPacket);

        System.out.println("================================");
        System.out.println("MESSAGE TRANSMITTED SUCCESSFULLY");
        System.out.println("Complete Message: " + message);
        System.out.println("================================");

        socket.close();
    }
}