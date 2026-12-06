
import java.util.Scanner;

public class PacketParser {

    static int u8(byte[] b, int i) {
        return b[i] & 0xFF;
    }

    static int u16(byte[] b, int i) {
        return (u8(b, i) << 8) | u8(b, i + 1);
    }

    static long u32(byte[] b, int i) {
        return ((long) u16(b, i) << 16) | u16(b, i + 2);
    }

    static String mac(byte[] b, int i) {
        StringBuilder sb = new StringBuilder();

        for (int k = 0; k < 6; k++) {
            if (k > 0) {
                sb.append(':');
            }
            sb.append(String.format("%02x", u8(b, i + k)));
        }

        return sb.toString();
    }

    static String ip(byte[] b, int i) {
        return u8(b, i) + "." + u8(b, i + 1) + "."
                + u8(b, i + 2) + "." + u8(b, i + 3);
    }

    static byte[] hexToBytes(String s) {
        s = s.replaceAll("[^0-9a-fA-F]", "");

        if (s.length() % 2 != 0) {
            throw new IllegalArgumentException(
                    "Hexadecimal input must contain pairs of digits.");
        }

        byte[] out = new byte[s.length() / 2];

        for (int i = 0; i < out.length; i++) {
            out[i] = (byte) Integer.parseInt(
                    s.substring(2 * i, 2 * i + 2), 16);
        }

        return out;
    }

    public static void main(String[] args) {
        String hex;

        if (args.length > 0) {
            hex = String.join("", args);
        } else {
            Scanner sc = new Scanner(System.in);
            System.out.println("Paste the packet hex stream and press Enter:");
            hex = sc.nextLine();
        }

        byte[] p;

        try {
            p = hexToBytes(hex);
        } catch (IllegalArgumentException e) {
            System.out.println("Invalid input: " + e.getMessage());
            return;
        }

        System.out.println("\nPacket length: " + p.length + " bytes");

        // Null/Loopback header
        if (p.length >= 4
                && u8(p, 0) == 2
                && u8(p, 1) == 0
                && u8(p, 2) == 0
                && u8(p, 3) == 0) {

            System.out.println("\n===== Null/Loopback Header (4 bytes) =====");
            System.out.println("Family : 2 (IPv4)");
            System.out.println("No MAC addresses on loopback.");

            parseIPv4(p, 4);
            return;
        }

        // Ethernet II header
        if (p.length < 14) {
            System.out.println("Too short for an Ethernet frame.");
            return;
        }

        int type = u16(p, 12);

        System.out.println("\n===== ETHERNET II HEADER (14 bytes) =====");
        System.out.println("Destination MAC : " + mac(p, 0));
        System.out.println("Source MAC      : " + mac(p, 6));

        System.out.printf("Type            : 0x%04x (%s)%n",
                type, etherType(type));

        int off = 14;

        if (type == 0x0800) {
            parseIPv4(p, off);
        } else if (type == 0x0806) {
            parseARP(p, off);
        } else if (type == 0x86DD) {
            System.out.println("IPv6 packet detected; IPv6 parsing is not implemented.");
        } else {
            System.out.println("Payload protocol not decoded.");
        }
    }

    static String etherType(int t) {
        switch (t) {
            case 0x0800:
                return "IPv4";
            case 0x0806:
                return "ARP";
            case 0x86DD:
                return "IPv6";
            default:
                return "other";
        }
    }

    // IPv4 header
    static void parseIPv4(byte[] p, int o) {
        if (p.length < o + 20) {
            System.out.println("Too short for an IPv4 header.");
            return;
        }

        int verIhl = u8(p, o);
        int version = verIhl >> 4;
        int ihl = (verIhl & 0x0F) * 4;

        if (version != 4 || ihl < 20 || p.length < o + ihl) {
            System.out.println("Invalid or incomplete IPv4 header.");
            return;
        }

        int tos = u8(p, o + 1);
        int totalLen = u16(p, o + 2);
        int id = u16(p, o + 4);
        int flagsFrag = u16(p, o + 6);

        boolean df = (flagsFrag & 0x4000) != 0;
        boolean mf = (flagsFrag & 0x2000) != 0;
        int fragOff = (flagsFrag & 0x1FFF) * 8;

        int ttl = u8(p, o + 8);
        int proto = u8(p, o + 9);
        int checksum = u16(p, o + 10);

        System.out.println("\n===== IPv4 HEADER (" + ihl + " bytes) =====");
        System.out.println("Version          : " + version);
        System.out.println("Header length    : " + ihl + " bytes");
        System.out.printf("Type of Service  : 0x%02x%n", tos);
        System.out.println("Total length     : " + totalLen + " bytes");

        System.out.printf("Identification   : 0x%04x (%d)%n", id, id);

        System.out.println("Flags            : DF=" + (df ? 1 : 0)
                + ", MF=" + (mf ? 1 : 0));

        System.out.println("Fragment offset  : " + fragOff);
        System.out.println("Time To Live     : " + ttl);

        System.out.println("Protocol         : " + proto
                + " (" + protoName(proto) + ")");

        System.out.printf("Header checksum  : 0x%04x (%s)%n",
                checksum, verifyChecksum(p, o, ihl));

        System.out.println("Source IP        : " + ip(p, o + 12));
        System.out.println("Destination IP   : " + ip(p, o + 16));

        // Do not parse transport headers in non-initial fragments.
        if (fragOff != 0) {
            System.out.println("Non-initial fragment; transport header skipped.");
            return;
        }

        int t = o + ihl;

        if (proto == 6) {
            parseTCP(p, t);
        } else if (proto == 17) {
            parseUDP(p, t);
        } else if (proto == 1) {
            parseICMP(p, t);
        }
    }

    static String protoName(int p) {
        switch (p) {
            case 1:
                return "ICMP";
            case 6:
                return "TCP";
            case 17:
                return "UDP";
            default:
                return "other";
        }
    }

    static String verifyChecksum(byte[] p, int o, int len) {
        long sum = 0;

        for (int i = 0; i + 1 < len; i += 2) {
            sum += u16(p, o + i);
        }

        if ((len & 1) != 0) {
            sum += u8(p, o + len - 1) << 8;
        }

        while ((sum >> 16) != 0) {
            sum = (sum & 0xFFFF) + (sum >> 16);
        }

        return sum == 0xFFFF ? "valid" : "does not verify";
    }

    // TCP header
    static void parseTCP(byte[] p, int o) {
        if (p.length < o + 20) {
            System.out.println("Too short for a TCP header.");
            return;
        }

        int dataOff = (u8(p, o + 12) >> 4) * 4;

        if (dataOff < 20 || p.length < o + dataOff) {
            System.out.println("Invalid or incomplete TCP header.");
            return;
        }

        int fl = u8(p, o + 13);

        System.out.println("\n===== TCP HEADER (" + dataOff + " bytes) =====");
        System.out.println("Source port       : " + u16(p, o));
        System.out.println("Destination port  : " + u16(p, o + 2));
        System.out.println("Sequence number   : " + u32(p, o + 4));
        System.out.println("Ack number        : " + u32(p, o + 8));
        System.out.println("Flags             : " + tcpFlags(fl));
        System.out.println("Window size       : " + u16(p, o + 14));

        System.out.printf("Checksum          : 0x%04x%n",
                u16(p, o + 16));
    }

    static String tcpFlags(int f) {
        String[] n = {"FIN", "SYN", "RST", "PSH", "ACK", "URG"};
        StringBuilder sb = new StringBuilder();

        for (int i = 0; i < n.length; i++) {
            if ((f & (1 << i)) != 0) {
                sb.append(sb.length() > 0 ? ", " : "").append(n[i]);
            }
        }

        return sb.length() > 0 ? sb.toString() : "none";
    }

    // UDP header
    static void parseUDP(byte[] p, int o) {
        if (p.length < o + 8) {
            System.out.println("Too short for a UDP header.");
            return;
        }

        System.out.println("\n===== UDP HEADER (8 bytes) =====");
        System.out.println("Source port       : " + u16(p, o));
        System.out.println("Destination port  : " + u16(p, o + 2));
        System.out.println("Length            : " + u16(p, o + 4) + " bytes");

        System.out.printf("Checksum          : 0x%04x%n",
                u16(p, o + 6));
    }

    // ICMP header
    static void parseICMP(byte[] p, int o) {
        if (p.length < o + 4) {
            System.out.println("Too short for an ICMP header.");
            return;
        }

        int type = u8(p, o);
        String name = type == 8 ? "Echo (ping) request"
                : type == 0 ? "Echo (ping) reply" : "other";

        System.out.println("\n===== ICMP HEADER =====");
        System.out.println("Type              : " + type + " (" + name + ")");
        System.out.println("Code              : " + u8(p, o + 1));

        System.out.printf("Checksum          : 0x%04x%n",
                u16(p, o + 2));
    }

    // ARP packet
    static void parseARP(byte[] p, int o) {
        if (p.length < o + 28) {
            System.out.println("Too short for an Ethernet/IPv4 ARP packet.");
            return;
        }

        int op = u16(p, o + 6);

        System.out.println("\n===== ARP HEADER =====");
        System.out.println("Hardware type     : " + u16(p, o));
        System.out.println("Protocol type     : 0x"
                + String.format("%04x", u16(p, o + 2)));
        System.out.println("Hardware length   : " + u8(p, o + 4));
        System.out.println("Protocol length   : " + u8(p, o + 5));

        System.out.println("Operation         : " + op
                + (op == 1 ? " (request)"
                : op == 2 ? " (reply)" : ""));

        System.out.println("Sender MAC / IP   : "
                + mac(p, o + 8) + " / " + ip(p, o + 14));

        System.out.println("Target MAC / IP   : "
                + mac(p, o + 18) + " / " + ip(p, o + 24));
    }
}
