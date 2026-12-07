import java.net.DatagramPacket;
import java.net.DatagramSocket;
import java.net.InetAddress;
import java.net.SocketTimeoutException;
import java.nio.charset.StandardCharsets;
import java.util.Scanner;

public class SelectiveRepeat_Client {
    private static final String HOST = "localhost";
    private static final int PORT = 3334;
    private static final int TIMEOUT_MS = 20_000;

    public static void main(String[] args) {
        try (Scanner input = new Scanner(System.in)) {
            System.out.print("Enter number of sequence-number bits: ");
            int bits = Integer.parseInt(input.nextLine().trim());
            if (bits < 1 || bits > 10) {
                System.out.println("Enter a value from 1 to 10.");
                return;
            }
            System.out.print("Enter total number of frames: ");
            int totalFrames = Integer.parseInt(input.nextLine().trim());
            if (totalFrames < 1) {
                System.out.println("Total frames must be at least 1.");
                return;
            }

            int sequenceSpace = 1 << bits;
            int windowSize = sequenceSpace - 1;
            System.out.println("\nSequence space: " + sequenceSpace);
            System.out.println("Window size: " + windowSize);
            System.out.println("Total frames: " + totalFrames + "\n");

            InetAddress receiver = InetAddress.getByName(HOST);
            try (DatagramSocket socket = new DatagramSocket()) {
                socket.setSoTimeout(TIMEOUT_MS);
                send(socket, "START:" + bits + ":" + totalFrames, receiver);
                if (!"READY".equals(receive(socket, receiver))) {
                    System.out.println("Receiver did not become ready.");
                    return;
                }

                int ackNumber = 1;
                int initialEnd = Math.min(windowSize, totalFrames);
                System.out.println("\nSending initial window: frames 1-" + initialEnd);
                sendBatch(socket, receiver, 1, initialEnd, sequenceSpace);

                boolean firstAckHandled = false;
                boolean retransmittedAfterFailure = false;
                while (ackNumber <= totalFrames) {
                    String response;
                    try {
                        response = receive(socket, receiver);
                    } catch (SocketTimeoutException e) {
                        response = "NACK:" + ackNumber;
                        System.out.println("ACK timeout for frame " + ackNumber + ".");
                    }

                    if (response.equals("NACK:" + ackNumber)) {
                        System.out.println("\nACK " + ackNumber + " failed. Retransmitting only frame "
                                + ackNumber + ".\n");
                        sendBatch(socket, receiver, ackNumber, ackNumber, sequenceSpace);
                        retransmittedAfterFailure = true;
                        continue;
                    }

                    if (!response.startsWith("ACK:")) {
                        continue;
                    }
                    int ack;
                    try {
                        ack = Integer.parseInt(response.substring(4).trim());
                    } catch (NumberFormatException e) {
                        continue;
                    }
                    if (ack != ackNumber) {
                        continue;
                    }

                    System.out.println("Sender received ACK " + ack + ".");
                    ackNumber++;
                    boolean sentNextBatch = false;

                    if (ack == 1 && !firstAckHandled) {
                        firstAckHandled = true;
                        if (initialEnd < totalFrames) {
                            System.out.println("Sending remaining frames " + (initialEnd + 1) + "-"
                                    + totalFrames + " together as one batch.");
                            sendBatch(socket, receiver, initialEnd + 1, totalFrames, sequenceSpace);
                            sentNextBatch = true;
                        }
                    } else if (ack == 2 && retransmittedAfterFailure && totalFrames >= 9) {
                        int start = Math.max(9, initialEnd + 1);
                        if (start <= totalFrames) {
                            System.out.println("Sending frames " + start + "-" + totalFrames + " together.");
                            sendBatch(socket, receiver, start, totalFrames, sequenceSpace);
                            sentNextBatch = true;
                        }
                        retransmittedAfterFailure = false;
                    }
                    if (!sentNextBatch && ackNumber <= totalFrames) {
                        send(socket, "BATCH_END", receiver);
                    }
                }

                send(socket, "END", receiver);
                System.out.println("\nAll " + totalFrames + " frames have been acknowledged.");
                System.out.println("========== SENDER DONE ==========");
            }
        } catch (NumberFormatException e) {
            System.out.println("Please enter valid whole numbers.");
        } catch (Exception e) {
            System.out.println("Client error: " + e.getMessage());
            e.printStackTrace();
        }
    }

    private static void sendBatch(DatagramSocket socket, InetAddress receiver, int start, int end,
                                  int sequenceSpace) throws Exception {
        for (int frame = start; frame <= end; frame++) {
            int sequenceNumber = (frame - 1) % sequenceSpace;
            int dataBit = (frame % 2 == 1) ? 1 : 0;
            send(socket, "DATA:" + frame + ":" + sequenceNumber + ":" + dataBit, receiver);
            System.out.println("Sent frame " + frame + " | Sequence No: " + sequenceNumber
                    + " | Data Bit: " + dataBit);
        }
        send(socket, "BATCH_END", receiver);
        System.out.println("Batch sent.\n");
    }

    private static void send(DatagramSocket socket, String message, InetAddress address) throws Exception {
        byte[] data = message.getBytes(StandardCharsets.UTF_8);
        socket.send(new DatagramPacket(data, data.length, address, PORT));
    }

    private static String receive(DatagramSocket socket, InetAddress expectedAddress) throws Exception {
        byte[] buffer = new byte[2048];
        DatagramPacket packet = new DatagramPacket(buffer, buffer.length);
        socket.receive(packet);
        if (!packet.getAddress().equals(expectedAddress) || packet.getPort() != PORT) return "";
        return new String(packet.getData(), packet.getOffset(), packet.getLength(), StandardCharsets.UTF_8).trim();
    }
}