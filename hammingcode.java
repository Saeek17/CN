import java.util.Scanner;

public class hammingcode {

    // Calculate number of parity bits
    static int calculateParityBits(int m) {
        int r = 0;

        while (Math.pow(2, r) < m + r + 1) {
            r++;
        }

        return r;
    }

    // Generate Hamming code
    static String generateHammingCode(String data) {

        int m = data.length();
        int r = calculateParityBits(m);
        int n = m + r;

        int[] code = new int[n + 1];

        int j = 0;

        // Insert data bits
        for (int i = 1; i <= n; i++) {

            if ((i & (i - 1)) != 0) {
                code[i] = data.charAt(j++) - '0';
            }
        }

        // Calculate even parity bits
        for (int p = 0; p < r; p++) {

            int pos = 1 << p;
            int parity = 0;

            for (int i = 1; i <= n; i++) {

                if ((i & pos) != 0 && i != pos) {
                    parity ^= code[i];
                }
            }

            code[pos] = parity;
        }

        StringBuilder result = new StringBuilder();

        for (int i = 1; i <= n; i++) {
            result.append(code[i]);
        }

        return result.toString();
    }

    // Detect and correct error
    static String detectAndCorrect(String received) {

        int n = received.length();
        int[] code = new int[n + 1];

        for (int i = 1; i <= n; i++) {
            code[i] = received.charAt(i - 1) - '0';
        }

        int r = calculateParityBits(n);

        int errorPosition = 0;

        // Calculate syndrome
        for (int p = 0; p < r; p++) {

            int pos = 1 << p;
            int parity = 0;

            for (int i = 1; i <= n; i++) {

                if ((i & pos) != 0) {
                    parity ^= code[i];
                }
            }

            if (parity != 0) {
                errorPosition += pos;
            }
        }

        if (errorPosition == 0) {

            System.out.println("No error detected.");

        } else if (errorPosition <= n) {

            System.out.println(
                "Error detected at bit position: " + errorPosition
            );

            code[errorPosition] ^= 1;

            System.out.println("Error corrected successfully.");

        } else {

            System.out.println("Invalid syndrome.");
            return null;
        }

        StringBuilder corrected = new StringBuilder();

        for (int i = 1; i <= n; i++) {
            corrected.append(code[i]);
        }

        return corrected.toString();
    }

    // Extract original ASCII data bits
    static String extractData(String hammingCode) {

        StringBuilder data = new StringBuilder();

        for (int i = 1; i <= hammingCode.length(); i++) {

            if ((i & (i - 1)) != 0) {
                data.append(hammingCode.charAt(i - 1));
            }
        }

        return data.toString();
    }

    public static void main(String[] args) {

        Scanner sc = new Scanner(System.in);

        System.out.println("===== HAMMING CODE ERROR DETECTION AND CORRECTION =====");

        System.out.print("Enter a character: ");
        char ch = sc.next().charAt(0);

        System.out.print("Choose ASCII size (7 or 8): ");
        int bits = sc.nextInt();

        if (bits != 7 && bits != 8) {
            System.out.println("Invalid ASCII size.");
            sc.close();
            return;
        }

        int ascii = (int) ch;

        if (ascii >= (1 << bits)) {
            System.out.println("Character cannot be represented in " + bits + "-bit ASCII.");
            sc.close();
            return;
        }

        // Convert character to binary
        String data = String.format("%" + bits + "s",
                Integer.toBinaryString(ascii)).replace(' ', '0');

        System.out.println("\nOriginal Character: " + ch);
        System.out.println("ASCII Value: " + ascii);
        System.out.println("ASCII Binary: " + data);

        // Generate Hamming code
        String hammingCode = generateHammingCode(data);

        System.out.println("\nGenerated Hamming Code: " + hammingCode);

        // Introduce error
        System.out.print("\nEnter bit position to introduce error (1-" +
                hammingCode.length() + "): ");

        int error = sc.nextInt();

        if (error < 1 || error > hammingCode.length()) {
            System.out.println("Invalid bit position.");
            sc.close();
            return;
        }

        char[] corrupted = hammingCode.toCharArray();

        corrupted[error - 1] =
                corrupted[error - 1] == '0' ? '1' : '0';

        String received = new String(corrupted);

        System.out.println("\nReceived Hamming Code: " + received);

        // Detect and correct error
        String corrected = detectAndCorrect(received);

        if (corrected != null) {

            System.out.println("Corrected Hamming Code: " + corrected);

            String recoveredData = extractData(corrected);

            int recoveredASCII =
                    Integer.parseInt(recoveredData, 2);

            char recoveredChar = (char) recoveredASCII;

            System.out.println("Recovered ASCII Binary: " + recoveredData);
            System.out.println("Recovered ASCII Value: " + recoveredASCII);
            System.out.println("Recovered Character: " + recoveredChar);
        }

        sc.close();
    }
}