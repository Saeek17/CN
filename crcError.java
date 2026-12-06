
import java.util.Scanner;

public class crcError {

    static String divideCRC(String data, String divisor) {
        int n = divisor.length();
        char[] bits = data.toCharArray();

        for (int i = 0; i <= bits.length - n; i++) {
            if (bits[i] == '1') {
                for (int j = 0; j < n; j++) {
                    if (bits[i + j] == divisor.charAt(j)) {
                        bits[i + j] = '0';
                    } else {
                        bits[i + j] = '1';
                    }
                }
            }
        }

        return new String(bits, bits.length - n + 1, n - 1);
    }

    static boolean isBinary(String s) {
        for (int i = 0; i < s.length(); i++) {
            if (s.charAt(i) != '0' && s.charAt(i) != '1') {
                return false;
            }
        }
        return !s.isEmpty();
    }

    static boolean isValidDivisor(String divisor) {
        return divisor.length() >= 2
                && divisor.charAt(0) == '1'
                && divisor.charAt(divisor.length() - 1) == '1'
                && isBinary(divisor);
    }

    public static void main(String[] args) {
        Scanner sc = new Scanner(System.in);

        int choice = 0;
        String message;
        String divisor;
        String transmitted;
        String remainder;

        do {
            System.out.println("\n============================");
            System.out.println("       CRC ERROR DETECTION");
            System.out.println("============================");
            System.out.println("1. Sender");
            System.out.println("2. Receiver");
            System.out.println("3. Exit");
            System.out.print("Enter choice: ");

            if (!sc.hasNextInt()) {
                System.out.println("Invalid choice!");
                sc.close();
                return;
            }

            choice = sc.nextInt();

            switch (choice) {
                case 1:
                    System.out.print("\nEnter message bits: ");
                    message = sc.next();

                    if (!isBinary(message)) {
                        System.out.println(
                            "Invalid message! Enter only 0 and 1."
                        );
                        break;
                    }

                    System.out.print(
                        "Enter binary generator/divisor: "
                    );
                    divisor = sc.next();

                    if (!isValidDivisor(divisor)) {
                        System.out.println(
                            "Invalid divisor! It must start and end "
                            + "with 1 and contain only binary bits."
                        );
                        break;
                    }

                    // Append zeros to the message
                    String temp = message
                            + "0".repeat(divisor.length() - 1);

                    // Calculate CRC remainder
                    remainder = divideCRC(temp, divisor);

                    // Append CRC to the original message
                    transmitted = message + remainder;

                    System.out.println("\nCRC Remainder: " + remainder);
                    System.out.println(
                        "Transmitted Data: " + transmitted
                    );

                    break;

                case 2:
                    System.out.print("\nEnter received data: ");
                    transmitted = sc.next();

                    if (!isBinary(transmitted)) {
                        System.out.println(
                            "Invalid data! Enter only 0 and 1."
                        );
                        break;
                    }

                    System.out.print(
                        "Enter binary generator/divisor: "
                    );
                    divisor = sc.next();

                    if (!isValidDivisor(divisor)) {
                        System.out.println(
                            "Invalid divisor! It must start and end "
                            + "with 1 and contain only binary bits."
                        );
                        break;
                    }

                    if (transmitted.length() < divisor.length()) {
                        System.out.println(
                            "Received data must be at least as long "
                            + "as the divisor."
                        );
                        break;
                    }

                    // Divide received data by the generator
                    remainder = divideCRC(transmitted, divisor);

                    System.out.println("\nRemainder: " + remainder);

                    boolean error = false;

                    for (int i = 0; i < remainder.length(); i++) {
                        if (remainder.charAt(i) == '1') {
                            error = true;
                            break;
                        }
                    }

                    if (error) {
                        System.out.println("Error Detected!");
                    } else {
                        System.out.println("No Error Detected.");
                    }

                    break;

                case 3:
                    System.out.println("\nExiting...");
                    break;

                default:
                    System.out.println("\nInvalid Choice!");
            }

        } while (choice != 3);

        sc.close();
    }
}
