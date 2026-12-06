import java.net.DatagramPacket;
import java.net.DatagramSocket;
import java.net.InetAddress;

public class GoBackNSender {

    static final String HOST = "127.0.0.1";
    static final int PORT = 5000;

    static final int WINDOW_SIZE = 4;
    static final int TOTAL_PACKETS = 10;

    static final int TIMEOUT = 2000;

    public static void main(String[] args) {

        try {

            DatagramSocket socket =
                    new DatagramSocket();

            socket.setSoTimeout(TIMEOUT);

            InetAddress receiverAddress =
                    InetAddress.getByName(HOST);

            int base = 1;
            int nextPacket = 1;

            System.out.println("================================");
            System.out.println("       GO-BACK-N SENDER");
            System.out.println("================================");

            System.out.println(
                    "Window Size: " + WINDOW_SIZE
            );

            System.out.println(
                    "Total Packets: " + TOTAL_PACKETS
            );

            System.out.println();

            while (base <= TOTAL_PACKETS) {

                /*
                 * Send packets inside window.
                 */
                while (
                        nextPacket <= TOTAL_PACKETS
                                &&
                        nextPacket < base + WINDOW_SIZE
                ) {

                    sendPacket(
                            socket,
                            receiverAddress,
                            nextPacket
                    );

                    nextPacket++;
                }

                try {

                    byte[] buffer =
                            new byte[1024];

                    DatagramPacket ackPacket =
                            new DatagramPacket(
                                    buffer,
                                    buffer.length
                            );

                    socket.receive(ackPacket);

                    String message =
                            new String(
                                    ackPacket.getData(),
                                    0,
                                    ackPacket.getLength()
                            );

                    int ack =
                            Integer.parseInt(message);

                    System.out.println(
                            "Sender: ACK "
                                    + ack
                                    + " received"
                    );

                    /*
                     * Cumulative ACK.
                     */
                    if (ack >= base) {

                        base = ack + 1;
                    }

                } catch (java.net.SocketTimeoutException e) {

                    System.out.println();

                    System.out.println(
                            "*** TIMEOUT for Packet "
                                    + base
                                    + " ***"
                    );

                    System.out.println(
                            "Go-Back-N: Retransmitting "
                                    + "from Packet "
                                    + base
                    );

                    System.out.println();

                    /*
                     * Go back to the first
                     * unacknowledged packet.
                     */
                    nextPacket = base;
                }
            }

            System.out.println();
            System.out.println(
                    "Sender: All packets delivered."
            );

            socket.close();

            System.out.println(
                    "Sender: Finished."
            );

        } catch (Exception e) {

            e.printStackTrace();
        }
    }

    static void sendPacket(
            DatagramSocket socket,
            InetAddress address,
            int packetNumber
    ) throws Exception {

        String message =
                String.valueOf(packetNumber);

        byte[] data = message.getBytes();

        DatagramPacket packet =
                new DatagramPacket(
                        data,
                        data.length,
                        address,
                        PORT
                );

        socket.send(packet);

        System.out.println(
                "Sender: Sending Packet "
                        + packetNumber
        );
    }
}