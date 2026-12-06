import java.net.*;
import java.nio.charset.StandardCharsets;
import java.util.*;

/**
 * SELECTIVE REPEAT SENDER
 * ------------------------
 * Sequence bits are calculated automatically using:
 *
 *      2^m >= 2 * WindowSize
 *
 * Therefore:
 *      m = ceil(log2(2 * WindowSize))
 *
 * Sequence Space = 2^m
 *
 * Packet format:
 * DATA|<seq>|<payload>|<checksum>
 *
 * ACK format:
 * ACK|<seq>|<checksum>
 */
public class SRSender {

    // ================= CONFIGURATION =================

    static int WINDOW_SIZE;

    static int SEQ_BITS;

    static int SEQ_SPACE;

    static final int TIMEOUT_MS = 2000;

    static final int TOTAL_PACKETS = 10;

    // Simulate loss of packet 3 on first transmission
    static final Set<Integer> DROP_ONCE =
            new HashSet<>(Arrays.asList(3));

    static final double RANDOM_LOSS_P = 0.0;


    // ================= NETWORK =================

    static DatagramSocket socket;

    static InetAddress receiverAddr;

    static int receiverPort;


    // ================= SENDER STATE =================

    static final Object lock = new Object();

    static int base = 0;

    static String[] payloads =
            new String[TOTAL_PACKETS];

    static boolean[] acked =
            new boolean[TOTAL_PACKETS];

    static boolean[] inFlight =
            new boolean[TOTAL_PACKETS];

    static long[] sentTime =
            new long[TOTAL_PACKETS];

    static Set<Integer> firstAttemptDone =
            new HashSet<>();

    static Random rnd =
            new Random();

    static volatile boolean done = false;


    // =========================================================
    // MAIN
    // =========================================================

    public static void main(String[] args)
            throws Exception {

        if (args.length < 3) {

            System.out.println(
                    "Usage: java SRSender <receiverIP> <receiverPort> <mySendPort>"
            );

            return;
        }


        receiverAddr =
                InetAddress.getByName(args[0]);


        receiverPort =
                Integer.parseInt(args[1]);


        socket =
                new DatagramSocket(
                        Integer.parseInt(args[2])
                );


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
                calculateSequenceBits(WINDOW_SIZE);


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
        // CREATE PAYLOADS
        // =====================================================

        for (int i = 0;
             i < TOTAL_PACKETS;
             i++) {

            payloads[i] =
                    "Message-" + i;
        }


        // =====================================================
        // DISPLAY CONFIGURATION
        // =====================================================

        System.out.println(
                "\n=================================================="
        );

        System.out.println(
                " SELECTIVE REPEAT SENDER"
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
                " Timeout           : "
                        + TIMEOUT_MS
                        + " ms"
        );

        System.out.println(
                " Total Packets     : "
                        + TOTAL_PACKETS
        );

        System.out.println(
                " Simulated Loss    : "
                        + DROP_ONCE
        );

        System.out.println(
                "=================================================="
        );


        // =====================================================
        // ACK LISTENER
        // =====================================================

        Thread ackListener =
                new Thread(
                        SRSender::listenForAcks
                );

        ackListener.setDaemon(true);

        ackListener.start();


        // =====================================================
        // TIMEOUT CHECKER
        // =====================================================

        Thread timeoutChecker =
                new Thread(
                        SRSender::checkTimeouts
                );

        timeoutChecker.setDaemon(true);

        timeoutChecker.start();


        // =====================================================
        // SEND PACKETS
        // =====================================================

        int nextSeqNum = 0;


        while (!done) {

            synchronized (lock) {

                while (
                        nextSeqNum
                                < base + WINDOW_SIZE
                        &&
                        nextSeqNum
                                < TOTAL_PACKETS
                ) {

                    sendData(
                            nextSeqNum,
                            false
                    );

                    nextSeqNum++;
                }


                if (base >= TOTAL_PACKETS) {

                    done = true;
                }
            }


            Thread.sleep(100);
        }


        Thread.sleep(500);


        System.out.println(
                "\nAll "
                        + TOTAL_PACKETS
                        + " packets individually acknowledged."
        );

        System.out.println(
                "Sender done."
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
    // SEND DATA
    // =========================================================

    static void sendData(
            int seq,
            boolean retransmission
    ) throws Exception {


        String payload =
                payloads[seq];


        String packet =
                "DATA|"
                        + seq
                        + "|"
                        + payload
                        + "|"
                        + checksum(payload);


        boolean drop = false;


        // Simulate first transmission loss
        if (
                !retransmission
                        &&
                DROP_ONCE.contains(seq)
                        &&
                !firstAttemptDone.contains(seq)
        ) {

            drop = true;

            firstAttemptDone.add(seq);

        }
        else if (
                rnd.nextDouble()
                        < RANDOM_LOSS_P
        ) {

            drop = true;
        }


        sentTime[seq] =
                System.currentTimeMillis();


        inFlight[seq] = true;


        if (drop) {

            System.out.println(
                    "[LOSS-SIM] Dropping DATA seq="
                            + seq
                            + " (never reaches receiver)"
            );

            return;
        }


        byte[] d =
                packet.getBytes(
                        StandardCharsets.UTF_8
                );


        socket.send(
                new DatagramPacket(
                        d,
                        d.length,
                        receiverAddr,
                        receiverPort
                )
        );


        System.out.println(
                "[SENT] "
                        + packet
                        +
                        (
                                retransmission
                                        ?
                                " <-- RETRANSMISSION (single packet only)"
                                        :
                                ""
                        )
        );
    }


    // =========================================================
    // TIMEOUT CHECKER
    // =========================================================

    static void checkTimeouts() {

        while (!done) {

            try {

                synchronized (lock) {

                    long now =
                            System.currentTimeMillis();


                    int windowEnd =
                            Math.min(
                                    base
                                            + WINDOW_SIZE,
                                    TOTAL_PACKETS
                            );


                    for (
                            int seq = base;
                            seq < windowEnd;
                            seq++
                    ) {

                        if (
                                inFlight[seq]
                                        &&
                                !acked[seq]
                                        &&
                                (
                                        now
                                                - sentTime[seq]
                                                > TIMEOUT_MS
                                )
                        ) {

                            System.out.println(
                                    "\n[TIMEOUT] No ACK for seq="
                                            + seq
                            );


                            System.out.println(
                                    "-> SELECTIVE REPEAT: "
                                            + "retransmitting ONLY seq="
                                            + seq
                            );


                            sendData(
                                    seq,
                                    true
                            );
                        }
                    }
                }


                Thread.sleep(200);

            }
            catch (Exception ignored) {
            }
        }
    }


    // =========================================================
    // ACK LISTENER
    // =========================================================

    static void listenForAcks() {

        byte[] buf =
                new byte[2048];


        while (true) {

            try {

                DatagramPacket p =
                        new DatagramPacket(
                                buf,
                                buf.length
                        );


                socket.receive(p);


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
                        !parts[0].equals("ACK")
                ) {

                    continue;
                }


                int seq =
                        Integer.parseInt(
                                parts[1]
                        );


                System.out.println(
                        "\n[RECEIVED] "
                                + msg
                );


                synchronized (lock) {

                    if (
                            seq >= base
                                    &&
                            seq < base + WINDOW_SIZE
                                    &&
                            !acked[seq]
                    ) {

                        acked[seq] = true;

                        inFlight[seq] = false;


                        System.out.println(
                                "[ACK-OK] seq="
                                        + seq
                                        + " individually acknowledged"
                        );


                        // Slide window
                        while (
                                base < TOTAL_PACKETS
                                        &&
                                acked[base]
                        ) {

                            System.out.println(
                                    "[WINDOW-SLIDE] "
                                            + "base advances past seq="
                                            + base
                            );


                            base++;
                        }
                    }
                }

            }
            catch (Exception e) {

                if (socket.isClosed()) {

                    break;
                }
            }
        }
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