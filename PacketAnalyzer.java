import java.io.*;
import java.nio.*;
import java.nio.file.*;
import java.util.*;

public class PacketAnalyzer {

    static ByteOrder order;
    static int linkType;

    static int u8(byte[] b, int i) {
        return b[i] & 0xFF;
    }

    static int u16(byte[] b, int i) {
        return ((b[i] & 0xFF) << 8) | (b[i + 1] & 0xFF);
    }

    static long u32(byte[] b, int i) {
        return ((long) (b[i] & 0xFF) << 24)
             | ((long) (b[i + 1] & 0xFF) << 16)
             | ((long) (b[i + 2] & 0xFF) << 8)
             | (long) (b[i + 3] & 0xFF);
    }

    static String mac(byte[] b, int off) {
        return String.format("%02X:%02X:%02X:%02X:%02X:%02X",
                u8(b, off), u8(b, off + 1), u8(b, off + 2),
                u8(b, off + 3), u8(b, off + 4), u8(b, off + 5));
    }

    static String ipv4(byte[] b, int off) {
        return u8(b, off) + "." + u8(b, off + 1) + "."
             + u8(b, off + 2) + "." + u8(b, off + 3);
    }

    static int readInt(byte[] b, int off) {
        return ByteBuffer.wrap(b, off, 4).order(order).getInt();
    }

    static long readUnsignedInt(byte[] b, int off) {
        return Integer.toUnsignedLong(readInt(b, off));
    }

    static void analyze(byte[] frame, int number) {
        System.out.println("\n========================================");
        System.out.println("PACKET NUMBER: " + number);
        System.out.println("Captured frame length: " + frame.length + " bytes");

        // Ethernet II header: 14 bytes
        if (linkType != 1 || frame.length < 14) {
            System.out.println(
                    "Unsupported link type or incomplete Ethernet frame.");
            return;
        }

        String dstMac = mac(frame, 0);
        String srcMac = mac(frame, 6);
        int etherType = u16(frame, 12);

        System.out.println("\n--- ETHERNET HEADER ---");
        System.out.println("Destination MAC : " + dstMac);
        System.out.println("Source MAC      : " + srcMac);
        System.out.printf("EtherType       : 0x%04X%n", etherType);

        // Support IPv4 packets only
        if (etherType != 0x0800) {
            System.out.println("Not an IPv4 packet; skipping IP/TCP/UDP.");
            return;
        }

        int ip = 14;

        if (frame.length < ip + 20) {
            System.out.println("Incomplete IPv4 header.");
            return;
        }

        int version = (u8(frame, ip) >> 4) & 0x0F;
        int ihl = (u8(frame, ip) & 0x0F) * 4;

        if (version != 4 || ihl < 20 || frame.length < ip + ihl) {
            System.out.println("Invalid or incomplete IPv4 header.");
            return;
        }

        int totalLength = u16(frame, ip + 2);
        int identification = u16(frame, ip + 4);
        int flagsOffset = u16(frame, ip + 6);
        int ttl = u8(frame, ip + 8);
        int protocol = u8(frame, ip + 9);
        int headerChecksum = u16(frame, ip + 10);
        String srcIP = ipv4(frame, ip + 12);
        String dstIP = ipv4(frame, ip + 16);

        System.out.println("\n--- IP HEADER (IPv4) ---");
        System.out.println("Version         : " + version);
        System.out.println("Header length   : " + ihl + " bytes");
        System.out.println("Total length    : " + totalLength + " bytes");
        System.out.println("Identification  : " + identification);
        System.out.println("TTL             : " + ttl);
        System.out.println("Protocol number : " + protocol);
        System.out.println("Header checksum : 0x"
                + String.format("%04X", headerChecksum));
        System.out.println("Source IP       : " + srcIP);
        System.out.println("Destination IP  : " + dstIP);
        System.out.println("Fragment offset  : " + (flagsOffset & 0x1FFF));
        System.out.println("More fragments   : "
                + ((flagsOffset & 0x2000) != 0));

        int ipEnd = Math.min(frame.length, ip + totalLength);
        int transport = ip + ihl;

        // Non-initial IP fragments do not contain a transport header.
        if ((flagsOffset & 0x1FFF) != 0) {
            System.out.println("Non-initial IP fragment; transport header skipped.");
            return;
        }

        if (transport > ipEnd) {
            System.out.println("No transport header available.");
            return;
        }

        if (protocol == 6) {
            // TCP header
            if (ipEnd - transport < 20) {
                System.out.println("Incomplete TCP header.");
                return;
            }

            int srcPort = u16(frame, transport);
            int dstPort = u16(frame, transport + 2);
            long seq = u32(frame, transport + 4);
            long ack = u32(frame, transport + 8);
            int tcpHeaderLen = ((u8(frame, transport + 12) >> 4) & 0x0F) * 4;
            int flags = u8(frame, transport + 13);

            if (tcpHeaderLen < 20 || transport + tcpHeaderLen > ipEnd) {
                System.out.println("Invalid TCP header length.");
                return;
            }

            System.out.println("\n--- TCP HEADER ---");
            System.out.println("Source port      : " + srcPort);
            System.out.println("Destination port : " + dstPort);
            System.out.println("Sequence number  : " + seq);
            System.out.println("Acknowledgment   : " + ack);
            System.out.println("Header length    : " + tcpHeaderLen + " bytes");
            System.out.println("Window size      : " + u16(frame, transport + 14));
            System.out.printf("Flags             : 0x%02X%n", flags);
            System.out.println("URG=" + bit(flags, 5)
                    + " ACK=" + bit(flags, 4)
                    + " PSH=" + bit(flags, 3)
                    + " RST=" + bit(flags, 2)
                    + " SYN=" + bit(flags, 1)
                    + " FIN=" + bit(flags, 0));
            System.out.println("TCP payload      : "
                    + (ipEnd - transport - tcpHeaderLen) + " bytes");

        } else if (protocol == 17) {
            // UDP header
            if (ipEnd - transport < 8) {
                System.out.println("Incomplete UDP header.");
                return;
            }

            int srcPort = u16(frame, transport);
            int dstPort = u16(frame, transport + 2);
            int udpLength = u16(frame, transport + 4);
            int checksum = u16(frame, transport + 6);

            System.out.println("\n--- UDP HEADER ---");
            System.out.println("Source port      : " + srcPort);
            System.out.println("Destination port : " + dstPort);
            System.out.println("UDP length       : " + udpLength + " bytes");
            System.out.printf("Checksum          : 0x%04X%n", checksum);
            System.out.println("UDP payload      : "
                    + Math.max(0, Math.min(udpLength, ipEnd - transport) - 8)
                    + " bytes");

        } else {
            System.out.println("\nTransport protocol: " + protocol
                    + " (not TCP or UDP)");
        }
    }

    static int bit(int value, int position) {
        return (value >> position) & 1;
    }

    public static void main(String[] args) {
        Scanner sc = new Scanner(System.in);

        System.out.println("===== WIRESHARK PCAP PACKET ANALYZER =====");
        System.out.print("Enter full path of .pcap file: ");
        String fileName = sc.nextLine().trim();

        try (DataInputStream in = new DataInputStream(
                new BufferedInputStream(new FileInputStream(fileName)))) {

            byte[] global = new byte[24];
            in.readFully(global);

            // Identify classic PCAP byte order from magic bytes
            if ((global[0] & 0xFF) == 0xD4
                    && (global[1] & 0xFF) == 0xC3
                    && (global[2] & 0xFF) == 0xB2
                    && (global[3] & 0xFF) == 0xA1) {
                order = ByteOrder.LITTLE_ENDIAN;
            } else if ((global[0] & 0xFF) == 0xA1
                    && (global[1] & 0xFF) == 0xB2
                    && (global[2] & 0xFF) == 0xC3
                    && (global[3] & 0xFF) == 0xD4) {
                order = ByteOrder.BIG_ENDIAN;
            } else if ((global[0] & 0xFF) == 0x4D
                    && (global[1] & 0xFF) == 0x3C
                    && (global[2] & 0xFF) == 0xB2
                    && (global[3] & 0xFF) == 0xA1) {
                order = ByteOrder.LITTLE_ENDIAN; // nanosecond PCAP
            } else if ((global[0] & 0xFF) == 0xA1
                    && (global[1] & 0xFF) == 0xB2
                    && (global[2] & 0xFF) == 0x3C
                    && (global[3] & 0xFF) == 0x4D) {
                order = ByteOrder.BIG_ENDIAN; // nanosecond PCAP
            } else {
                System.out.println(
                        "Unsupported file. Use a classic .pcap file, not .pcapng.");
                return;
            }

            linkType = readInt(global, 20);

            if (linkType != 1) {
                System.out.println(
                        "This capture is not Ethernet (link type " + linkType + ").");
                return;
            }

            System.out.println("\nAnalyzing: " + fileName);
            System.out.println("Link type: Ethernet");
            int count = 0;

            while (true) {
                byte[] record = new byte[16];
                int first = in.read();

                if (first == -1) {
                    break;
                }

                record[0] = (byte) first;
                try {
                    in.readFully(record, 1, 15);
                } catch (EOFException e) {
                    System.out.println("Incomplete packet record header.");
                    break;
                }

                long capturedLength = readUnsignedInt(record, 8);

                if (capturedLength > 100_000_000L) {
                    System.out.println("Invalid packet length; stopping.");
                    break;
                }

                byte[] frame = new byte[(int) capturedLength];

                try {
                    in.readFully(frame);
                } catch (EOFException e) {
                    System.out.println("Incomplete packet data; stopping.");
                    break;
                }

                analyze(frame, ++count);
            }

            System.out.println("\nTotal packets analyzed: " + count);

        } catch (IOException e) {
            System.out.println("Error reading capture: " + e.getMessage());
        } finally {
            sc.close();
        }
    }
}