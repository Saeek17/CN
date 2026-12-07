
import java.net.*;
import java.io.*;
import java.util.Scanner;
import java.nio.charset.StandardCharsets;

public class UDPChatClient {

    public static void main(String[] args) {

        Scanner sc = new Scanner(System.in);
        DatagramSocket socket = null;

        try {
            System.out.print("Enter client port: ");
            int clientPort = sc.nextInt();
            sc.nextLine();

            System.out.print("Enter server IP address: ");
            String serverIP = sc.nextLine();

            System.out.print("Enter server port: ");
            int serverPort = sc.nextInt();
            sc.nextLine();

            InetAddress serverAddress =
                    InetAddress.getByName(serverIP);

            // Create UDP socket
            socket = new DatagramSocket(clientPort);

            System.out.println("\nUDP Chat Client Started!");
            System.out.println("Client Port: " + clientPort);
            System.out.println("Server: " + serverIP + ":" + serverPort);
            System.out.println("Type 'exit' to quit.");

            DatagramSocket chatSocket = socket;

            // Thread for receiving messages
            Thread receiveThread = new Thread(() -> {

                byte[] buffer = new byte[1024];

                while (!chatSocket.isClosed()) {
                    try {
                        DatagramPacket receivePacket =
                                new DatagramPacket(
                                        buffer, buffer.length);

                        chatSocket.receive(receivePacket);

                        String message = new String(
                                receivePacket.getData(),
                                receivePacket.getOffset(),
                                receivePacket.getLength(),
                                StandardCharsets.UTF_8);

                        System.out.println("\nServer: " + message);

                    } catch (SocketException e) {
                        break;
                    } catch (IOException e) {
                        System.out.println(
                                "Error receiving message: " + e.getMessage());
                    }
                }
            });

            receiveThread.start();

            // Main thread sends messages
            while (true) {

                String message = sc.nextLine();

                byte[] data =
                        message.getBytes(StandardCharsets.UTF_8);

                DatagramPacket sendPacket =
                        new DatagramPacket(
                                data,
                                data.length,
                                serverAddress,
                                serverPort);

                socket.send(sendPacket);

                if (message.equalsIgnoreCase("exit")) {
                    break;
                }
            }

            socket.close();
            System.out.println("Client chat ended.");

        } catch (Exception e) {
            System.out.println("Error: " + e.getMessage());

        } finally {
            if (socket != null && !socket.isClosed()) {
                socket.close();
            }
            sc.close();
        }
    }
}
