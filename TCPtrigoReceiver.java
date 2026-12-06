import java.io.*;
import java.net.*;

public class TCPtrigoReceiver {

    public static void main(String[] args) throws Exception {

        ServerSocket serverSocket = new ServerSocket(5000);

        System.out.println("Receiver started...");
        System.out.println("Waiting for Sender...");

        Socket socket = serverSocket.accept();

        System.out.println("Sender connected!");

        BufferedReader in = new BufferedReader(
                new InputStreamReader(socket.getInputStream()));

        PrintWriter out = new PrintWriter(
                socket.getOutputStream(), true);

        while (true) {

            String message = in.readLine();

            if (message == null || message.equals("EXIT")) {
                break;
            }

            String[] parts = message.split("\\|");

            if (parts[0].equals("ARITHMETIC")) {

                String expression = parts[1];

                double result = calculateArithmetic(expression);

                out.println("Arithmetic Result = " + result);

            } else if (parts[0].equals("TRIG")) {

                String function = parts[1];
                double angle = Double.parseDouble(parts[2]);

                double radians = Math.toRadians(angle);
                double result = 0;

                if (function.equalsIgnoreCase("sin")) {
                    result = Math.sin(radians);

                } else if (function.equalsIgnoreCase("cos")) {
                    result = Math.cos(radians);

                } else if (function.equalsIgnoreCase("tan")) {
                    result = Math.tan(radians);

                } else {
                    out.println("Invalid trigonometric function!");
                    continue;
                }

                out.println("Trigonometry Result = " + result);
            }
        }

        socket.close();
        serverSocket.close();

        System.out.println("Connection closed.");
    }


    // Arithmetic calculation
    static double calculateArithmetic(String expression) {

        String[] parts = expression.split(" ");

        double num1 = Double.parseDouble(parts[0]);
        String operator = parts[1];
        double num2 = Double.parseDouble(parts[2]);

        switch (operator) {

            case "+":
                return num1 + num2;

            case "-":
                return num1 - num2;

            case "*":
                return num1 * num2;

            case "/":
                if (num2 == 0) {
                    return Double.NaN;
                }
                return num1 / num2;

            default:
                return Double.NaN;
        }
    }
}
