
import java.io.*;
import java.net.*;
import java.util.Scanner;

public class TCPChatServer {

    static final int PORT = 5000;

    public static void main(String[] args) {

        Scanner sc = new Scanner(System.in);

        try {
            // Create server socket
            ServerSocket serverSocket =
                    new ServerSocket(PORT);

            System.out.println("Server started.");
            System.out.println("Waiting for client...");

            // Accept client connection
            Socket socket = serverSocket.accept();

            System.out.println("Client connected!");

            serverSocket.close();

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
                                "\nClient: " + message);
                    }

                    System.out.println(
                            "\nClient disconnected.");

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
