
import java.io.*;
import java.net.*;

public class TCP10_Server {

    public static void main(String[] args) throws Exception {

        int port = args.length > 0
                ? Integer.parseInt(args[0]) : 3333;

        ServerSocket serverSocket = new ServerSocket(port);

        System.out.println(
                "Server started on port " + port
                + ". Waiting for client...");

        while (true) {

            Socket socket = serverSocket.accept();

            System.out.println(
                    "\nClient connected: "
                    + socket.getInetAddress().getHostAddress());

            try (
                DataInputStream in = new DataInputStream(
                        new BufferedInputStream(
                                socket.getInputStream()));

                DataOutputStream out = new DataOutputStream(
                        new BufferedOutputStream(
                                socket.getOutputStream()))
            ) {
                serve(in, out);

            } catch (EOFException e) {
                System.out.println(
                        "Client disconnected unexpectedly.");
            }

            socket.close();

            System.out.println("Waiting for next client...");
        }
    }

    static void serve(
            DataInputStream in,
            DataOutputStream out) throws IOException {

        while (true) {

            int choice = in.readInt();

            if (choice == 1) {

                // Say Hello
                String msg = in.readUTF();

                System.out.println("Client: " + msg);

                out.writeUTF("Hello Client! Nice to connect.");
                out.flush();

            } else if (choice == 2) {

                // Receive file
                receiveFile(in, out, "received_files");

            } else if (choice == 3) {

                System.out.println("Client disconnected.");
                return;

            } else {

                out.writeUTF("Invalid choice.");
                out.flush();
            }
        }
    }

    static void receiveFile(
            DataInputStream in,
            DataOutputStream out,
            String folder) throws IOException {

        String fileName = in.readUTF();

        if (fileName.isEmpty()) {
            System.out.println(
                    "Client cancelled the file transfer.");
            return;
        }

        long size = in.readLong();

        // Strip any path from the filename
        fileName = new File(fileName).getName();

        File directory = new File(folder);
        directory.mkdirs();

        File target = new File(
                directory, "received_" + fileName);

        try (FileOutputStream fos =
                     new FileOutputStream(target)) {

            byte[] buf = new byte[4096];
            long remaining = size;

            while (remaining > 0) {

                int bytesToRead =
                        (int) Math.min(buf.length, remaining);

                int n = in.read(buf, 0, bytesToRead);

                if (n == -1) {
                    throw new EOFException(
                            "File transfer ended unexpectedly.");
                }

                fos.write(buf, 0, n);
                remaining -= n;
            }
        }

        System.out.println("File received: " + target.getPath());
        System.out.println("File size: " + size + " bytes");

        out.writeUTF("File received successfully!");
        out.flush();
    }
}
