import java.net.*;
import java.nio.charset.StandardCharsets;
import java.util.*;

/**
 * SELECTIVE REPEAT RECEIVER
 * --------------------------
 *
 * Sequence bits are calculated using:
 *
 *      2^m >= 2 * WindowSize
 *
 * Sequence Space = 2^m
 *
 * Receiver buffers out-of-order packets inside
 * the receive window and individually ACKs them.
 */
public class SRReceiver {

    static int WINDOW_SIZE;

    static int SEQ_BITS;

    static int SEQ_SPACE;

    static final int TOTAL_PACKETS = 10;


    static DatagramSocket socket;


    static Map<Integer, String> buffer =
            new HashMap<>();


    static boolean[] received =
            new boolean[TOTAL_PACKETS];


    static int rcvBase = 0;


    // =========================================================
    // MAIN
    // =========================================================

    public static void main(String[] args)
            throws Exception {


        if (args.length < 1) {

            System.out.println(
                    "Usage: java SRReceiver <myListenPort>"
            );

            return;
        }


        int listenPort =
                Integer.parseInt(args[0]);


        socket =
                new DatagramSocket(listenPort);


        // =====================================================
        // ENTER WINDOW SIZE
        // =====================================================

        Scanner sc =
                new Scanner(System.in);


        System.out.print(
                "Enter Window Size: "
        );


        WINDOW_SIZE =
                sc.nextInt();


        if (WINDOW_SIZE <= 0) {

            System.out.println(
                    "ERROR: Window size must be greater than 0."
            );

            socket.close();

            return;
        }


        // =====================================================
        // CALCULATE SEQUENCE BITS
        // =====================================================

        SEQ_BITS =
                calculateSequenceBits(
                        WINDOW_SIZE
                );


        // =====================================================
        // CALCULATE SEQUENCE SPACE
        // =====================================================

        SEQ_SPACE =
                1 << SEQ_BITS;


        // =====================================================
        // DISPLAY CALCULATION
        // =====================================================

        System.out.println(
                "\nSequence Number Calculation:"
        );


        System.out.println(
                "2 × Window Size = "
                        + (2 * WINDOW_SIZE)
        );


        System.out.println(
                "Sequence Bits   = "
                        + SEQ_BITS
        );


        System.out.println(
                "Sequence Space  = 2^"
                        + SEQ_BITS
                        + " = "
                        + SEQ_SPACE
        );


        // =====================================================
        // DISPLAY CONFIGURATION
        // =====================================================

        System.out.println(
                "\n=================================================="
        );


        System.out.println(
                " SELECTIVE REPEAT RECEIVER"
        );


        System.out.println(
                " Listening Port   : "
                        + listenPort
        );


        System.out.println(
                " Window Size      : "
                        + WINDOW_SIZE
        );


        System.out.println(
                " Sequence Bits    : "
                        + SEQ_BITS
        );


        System.out.println(
                " Sequence Space   : "
                        + SEQ_SPACE
        );


        System.out.println(
                " Total Packets    : "
                        + TOTAL_PACKETS
        );


        System.out.println(
                "=================================================="
        );


        byte[] buf =
                new byte[2048];


        // =====================================================
        // RECEIVE LOOP
        // =====================================================

        while (
                rcvBase < TOTAL_PACKETS
        ) {


            DatagramPacket p =
                    new DatagramPacket(
                            buf,
                            buf.length
                    );


            socket.receive(p);


            InetAddress addr =
                    p.getAddress();


            int port =
                    p.getPort();


            String msg =
                    new String(
                            p.getData(),
                            0,
                            p.getLength(),
                            StandardCharsets.UTF_8
                    );


            String[] parts =
                    msg.split("\\|");


            if (
                    !parts[0].equals("DATA")
            ) {

                continue;
            }


            int seq =
                    Integer.parseInt(
                            parts[1]
                    );


            String payload =
                    parts[2];


            int recvChecksum =
                    Integer.parseInt(
                            parts[3]
                    );


            System.out.println(
                    "\n[RECEIVED] "
                            + msg
            );


            // =================================================
            // CHECK CHECKSUM
            // =================================================

            if (
                    checksum(payload)
                            !=
                    recvChecksum
            ) {

                System.out.println(
                        "[CORRUPT] discarding seq="
                                + seq
                                + " (no ACK sent)"
                );

                continue;
            }


            int windowEnd =
                    rcvBase
                            + WINDOW_SIZE
                            - 1;


            // =================================================
            // PACKET INSIDE WINDOW
            // =================================================

            if (
                    seq >= rcvBase
                            &&
                    seq <= windowEnd
            ) {


                if (
                        !received[seq]
                ) {


                    buffer.put(
                            seq,
                            payload
                    );


                    received[seq] =
                            true;


                    if (
                            seq == rcvBase
                    ) {

                        System.out.println(
                                "[BUFFERED] seq="
                                        + seq
                                        + " (next expected, will deliver)"
                        );

                    }
                    else {

                        System.out.println(
                                "[BUFFERED] seq="
                                        + seq
                                        + " out-of-order, "
                                        + "held until earlier packets arrive"
                        );
                    }


                }
                else {

                    System.out.println(
                            "[DUPLICATE] seq="
                                    + seq
                                    + " already buffered, ACK-only"
                    );
                }


                // ACK every packet individually

                sendAck(
                        seq,
                        addr,
                        port
                );


                // =================================================
                // DELIVER IN ORDER
                // =================================================

                while (
                        rcvBase < TOTAL_PACKETS
                                &&
                        received[rcvBase]
                ) {


                    System.out.println(
                            "[DELIVERED] seq="
                                    + rcvBase
                                    + " payload=\""
                                    + buffer.get(rcvBase)
                                    + "\" -> app layer"
                    );


                    rcvBase++;
                }
            }


            // =================================================
            // OLD DUPLICATE
            // =================================================

            else if (
                    seq < rcvBase
            ) {


                System.out.println(
                        "[DUPLICATE-OLD] seq="
                                + seq
                                + " already delivered earlier, "
                                + "re-ACKing"
                );


                sendAck(
                        seq,
                        addr,
                        port
                );
            }


            // =================================================
            // OUTSIDE WINDOW
            // =================================================

            else {

                System.out.println(
                        "[DISCARDED] seq="
                                + seq
                                + " outside receive window ["
                                + rcvBase
                                + ","
                                + windowEnd
                                + "]"
                );
            }
        }


        System.out.println(
                "\nAll "
                        + TOTAL_PACKETS
                        + " packets delivered in order."
        );


        System.out.println(
                "Receiver done."
        );


        socket.close();
    }


    // =========================================================
    // CALCULATE SEQUENCE BITS
    // =========================================================

    static int calculateSequenceBits(
            int windowSize) {


        int requiredSequenceNumbers =
                2 * windowSize;


        int bits = 0;


        int sequenceSpace = 1;


        while (
                sequenceSpace
                        < requiredSequenceNumbers
        ) {


            bits++;


            sequenceSpace =
                    1 << bits;
        }


        return bits;
    }


    // =========================================================
    // SEND ACK
    // =========================================================

    static void sendAck(
            int seq,
            InetAddress addr,
            int port
    ) throws Exception {


        String ack =
                "ACK|"
                        + seq
                        + "|"
                        + checksum("" + seq);


        byte[] d =
                ack.getBytes(
                        StandardCharsets.UTF_8
                );


        socket.send(
                new DatagramPacket(
                        d,
                        d.length,
                        addr,
                        port
                )
        );


        System.out.println(
                "[SENT] "
                        + ack
        );
    }


    // =========================================================
    // CHECKSUM
    // =========================================================

    static int checksum(String s) {

        int sum = 0;


        for (
                byte b :
                s.getBytes(
                        StandardCharsets.UTF_8
                )
        ) {

            sum +=
                    (b & 0xFF);
        }


        return sum % 256;
    }
}