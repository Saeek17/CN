
import java.io.*;
import java.net.*;

public class TCP12_Server {

    public static void main(String[] args) throws Exception {

        int port = args.length > 0
                ? Integer.parseInt(args[0]) : 3333;

        ServerSocket serverSocket = new ServerSocket(port);

        System.out.println(
                "Media server started on port " + port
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
                receiveFile(in, out, "received_audio", "Audio");

            } else if (choice == 2) {
                receiveFile(in, out, "received_video", "Video");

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
            String folder,
            String type) throws IOException {

        String fileName = in.readUTF();

        if (fileName.isEmpty()) {
            System.out.println(
                    "Client cancelled the "
                    + type.toLowerCase() + " transfer.");
            return;
        }

        long size = in.readLong();

        // Remove any directory path from the filename
        fileName = new File(fileName).getName();

        File directory = new File(folder);
        directory.mkdirs();

        File target = new File(
                directory, "received_" + fileName);

        System.out.println(
                "Receiving " + type + " file: "
                + fileName + " (" + size + " bytes)");

        long start = System.currentTimeMillis();

        try (FileOutputStream fo =
                     new FileOutputStream(target)) {

            byte[] buf = new byte[8192];
            long remaining = size;

            while (remaining > 0) {

                int n = in.read(
                        buf, 0,
                        (int) Math.min(buf.length, remaining));

                if (n == -1) {
                    throw new EOFException(
                            "Connection closed during transfer");
                }

                fo.write(buf, 0, n);
                remaining -= n;
            }
        }

        long ms = System.currentTimeMillis() - start;

        System.out.println(
                type + " file saved as " + target.getPath()
                + " in " + ms + " ms");

        out.writeUTF(
                type + " file received successfully ("
                + size + " bytes in " + ms + " ms).");

        out.flush();
    }
}
