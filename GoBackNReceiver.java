import java.net.DatagramPacket;
import java.net.DatagramSocket;

public class GoBackNReceiver {

    static final int PORT = 5000;
    static final int TOTAL_PACKETS = 10;

    // Packet that will be intentionally lost once
    static final int LOST_PACKET = 3;

    static boolean lostOnce = false;

    public static void main(String[] args) {

        try {

            DatagramSocket socket = new DatagramSocket(PORT);

            System.out.println("================================");
            System.out.println("     GO-BACK-N RECEIVER");
            System.out.println("================================");
            System.out.println("Listening on port: " + PORT);
            System.out.println();

            int expectedPacket = 1;

            while (expectedPacket <= TOTAL_PACKETS) {

                byte[] buffer = new byte[1024];

                DatagramPacket packet =
                        new DatagramPacket(
                                buffer,
                                buffer.length
                        );

                socket.receive(packet);

                String message =
                        new String(
                                packet.getData(),
                                0,
                                packet.getLength()
                        );

                int packetNumber = Integer.parseInt(message);

                System.out.println(
                        "Receiver: Packet "
                                + packetNumber
                                + " received"
                );

                /*
                 * Simulate packet loss.
                 */
                if (packetNumber == LOST_PACKET && !lostOnce) {

                    lostOnce = true;

                    System.out.println(
                            "*** Packet "
                                    + packetNumber
                                    + " LOST ***"
                    );

                    continue;
                }

                /*
                 * Correct packet received.
                 */
                if (packetNumber == expectedPacket) {

                    System.out.println(
                            "Receiver: Packet "
                                    + packetNumber
                                    + " accepted"
                    );

                    sendACK(
                            socket,
                            packet.getAddress(),
                            packet.getPort(),
                            packetNumber
                    );

                    expectedPacket++;

                } else {

                    /*
                     * Out-of-order packet.
                     */
                    System.out.println(
                            "Receiver: Expected "
                                    + expectedPacket
                                    + " but received "
                                    + packetNumber
                    );

                    System.out.println(
                            "Receiver: Discarding Packet "
                                    + packetNumber
                    );

                    /*
                     * Cumulative ACK.
                     */
                    int ack = expectedPacket - 1;

                    if (ack > 0) {

                        sendACK(
                                socket,
                                packet.getAddress(),
                                packet.getPort(),
                                ack
                        );
                    }
                }
            }

            System.out.println();
            System.out.println(
                    "Receiver: All packets received."
            );

            socket.close();

            System.out.println(
                    "Receiver: Connection closed."
            );

        } catch (Exception e) {

            e.printStackTrace();
        }
    }

    static void sendACK(
            DatagramSocket socket,
            java.net.InetAddress address,
            int port,
            int ack
    ) throws Exception {

        String message = String.valueOf(ack);

        byte[] data = message.getBytes();

        DatagramPacket ackPacket =
                new DatagramPacket(
                        data,
                        data.length,
                        address,
                        port
                );

        socket.send(ackPacket);

        System.out.println(
                "Receiver: Sending ACK "
                        + ack
        );
    }
}