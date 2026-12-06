
import java.util.Scanner;

public class hammingcode {

    static int parityBits(int dataBits) {
        int r = 0;

        while ((1 << r) < dataBits + r + 1) {
            r++;
        }

        return r;
    }

    static void generateHammingCode(String data) {
        int m = data.length();
        int r = parityBits(m);
        int totalBits = m + r;

        // 1-based indexing
        int[] code = new int[20];

        int dataIndex = 0;

        // Place data bits in non-power-of-2 positions
        for (int i = 1; i <= totalBits; i++) {

            // Check if i is NOT a power of 2
            if ((i & (i - 1)) != 0) {
                code[i] = data.charAt(dataIndex) - '0';
                dataIndex++;
            }
        }

        // Calculate parity bits using even parity
        for (int p = 0; p < r; p++) {
            int parityPosition = 1 << p;
            int parity = 0;

            for (int i = 1; i <= totalBits; i++) {
                if ((i & parityPosition) != 0 &&
                    i != parityPosition) {

                    parity ^= code[i];
                }
            }

            code[parityPosition] = parity;
        }

        System.out.println("\nNumber of data bits  : " + m);
        System.out.println("Number of parity bits: " + r);
        System.out.println("Total bits           : " + totalBits);

        System.out.print("\nHamming Code: ");

        for (int i = 1; i <= totalBits; i++) {
            System.out.print(code[i]);
        }

        System.out.println();
    }

    public static void main(String[] args) {
        Scanner sc = new Scanner(System.in);

        System.out.println("===== HAMMING CODE IMPLEMENTATION =====");
        System.out.println("1. 4-bit Data (Hamming 7,4)");
        System.out.println("2. 7-bit Data (Hamming 11,7)");

        System.out.print("\nEnter your choice: ");
        int choice = sc.nextInt();

        int dataBits;

        if (choice == 1) {
            dataBits = 4;
        } else if (choice == 2) {
            dataBits = 7;
        } else {
            System.out.println("Invalid choice!");
            sc.close();
            return;
        }

        System.out.print("Enter " + dataBits + "-bit data: ");
        String data = sc.next();

        // Validate input length
        if (data.length() != dataBits) {
            System.out.println(
                "Invalid input! Please enter exactly "
                + dataBits + " bits."
            );
            sc.close();
            return;
        }

        // Validate binary input
        for (int i = 0; i < data.length(); i++) {
            char c = data.charAt(i);

            if (c != '0' && c != '1') {
                System.out.println(
                    "Invalid input! Please enter only 0 and 1."
                );
                sc.close();
                return;
            }
        }

        generateHammingCode(data);

        sc.close();
    }
}
