import java.io.*;
import java.net.*;
import java.util.Scanner;

public class TCPtrigosender {

    public static void main(String[] args) throws Exception {

        Scanner sc = new Scanner(System.in);

        Socket socket = new Socket("127.0.0.1", 5000);

        BufferedReader in = new BufferedReader(
                new InputStreamReader(socket.getInputStream()));

        PrintWriter out = new PrintWriter(
                socket.getOutputStream(), true);

        System.out.println("Connected to Receiver!");

        while (true) {

            System.out.println("\n===== TCP CALCULATOR =====");
            System.out.println("1. Arithmetic");
            System.out.println("2. Trigonometry");
            System.out.println("3. Exit");
            System.out.print("Enter choice: ");

            int choice = sc.nextInt();
            sc.nextLine();

            if (choice == 3) {
                out.println("EXIT");
                break;
            }

            if (choice == 1) {

                System.out.print("Enter expression (example: 10 + 5): ");
                String expression = sc.nextLine();

                out.println("ARITHMETIC|" + expression);

            } else if (choice == 2) {

                System.out.println("Available functions:");
                System.out.println("sin");
                System.out.println("cos");
                System.out.println("tan");

                System.out.print("Enter function: ");
                String function = sc.nextLine();

                System.out.print("Enter angle in degrees: ");
                double angle = sc.nextDouble();
                sc.nextLine();

                out.println("TRIG|" + function + "|" + angle);

            } else {

                System.out.println("Invalid choice!");
                continue;
            }

            String result = in.readLine();

            System.out.println("Receiver: " + result);
        }

        socket.close();
        sc.close();
    }
}
