
import java.io.*;
import java.net.*;
import java.util.Scanner;

public class TCPChatClient {

    static final int PORT = 5000;

    public static void main(String[] args) {

        Scanner sc = new Scanner(System.in);

        try {
            // Enter server IP address
            System.out.print("Enter server IP address: ");
            String ip = sc.nextLine();

            // Connect to server
            Socket socket = new Socket(ip, PORT);

            System.out.println("Connected to server!");

            // Input stream to receive messages
            BufferedReader in = new BufferedReader(
                    new InputStreamReader(
                            socket.getInputStream()));

            // Output stream to send messages
            PrintWriter out = new PrintWriter(
                    socket.getOutputStream(), true);

            // Thread for receiving messages
            Thread receiveThread = new Thread(() -> {

                try {
                    String message;

                    while ((message = in.readLine()) != null) {
                        System.out.println(
                                "\nServer: " + message);
                    }

                    System.out.println(
                            "\nServer disconnected.");

                } catch (IOException e) {
                    System.out.println("Connection closed.");
                }
            });

            receiveThread.start();

            // Main thread sends messages
            System.out.println(
                    "Type messages. Enter 'exit' to quit.");

            while (true) {

                String message = sc.nextLine();

                if (message.equalsIgnoreCase("exit")) {
                    break;
                }

                out.println(message);
            }

            socket.close();
            sc.close();

            System.out.println("Chat ended.");

        } catch (IOException e) {
            System.out.println("Error: " + e.getMessage());
        }
    }
}
