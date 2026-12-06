
import java.io.*;
import java.net.*;

public class TCP12_Client {

    static final String[] AUDIO_EXT = {
            ".mp3", ".wav", ".aac", ".ogg", ".flac", ".m4a"
    };

    static final String[] VIDEO_EXT = {
            ".mp4", ".mkv", ".avi", ".mov", ".webm", ".flv"
    };

    public static void main(String[] args) throws Exception {

        String host = args.length > 0
                ? args[0] : "localhost";

        int port = args.length > 1
                ? Integer.parseInt(args[1]) : 3333;

        Socket socket = new Socket(host, port);

        System.out.println(
                "Connected to server " + host + ":" + port);

        DataInputStream in = new DataInputStream(
                new BufferedInputStream(socket.getInputStream()));

        DataOutputStream out = new DataOutputStream(
                new BufferedOutputStream(socket.getOutputStream()));

        BufferedReader br = new BufferedReader(
                new InputStreamReader(System.in));

        while (true) {

            System.out.println(
                    "\n========== TCP MENU (Assignment 12) ==========");
            System.out.println("1. Audio File Transfer");
            System.out.println("2. Video File Transfer");
            System.out.println("3. Exit");
            System.out.print("Enter your choice: ");

            String line = br.readLine();
            int choice;

            if (line == null) {
                choice = 3;
            } else {
                try {
                    choice = Integer.parseInt(line.trim());
                } catch (NumberFormatException e) {
                    System.out.println("Please enter a number.");
                    continue;
                }
            }

            out.writeInt(choice);
            out.flush();

            if (choice == 1) {

                sendFile(in, out, br, "Audio", AUDIO_EXT);

            } else if (choice == 2) {

                sendFile(in, out, br, "Video", VIDEO_EXT);

            } else if (choice == 3) {

                System.out.println("Closing connection...");
                break;

            } else {

                System.out.println("Server: " + in.readUTF());
            }
        }

        in.close();
        out.close();
        socket.close();
        br.close();
    }

    static boolean hasExtension(
            String name, String[] exts) {

        String lower = name.toLowerCase();

        for (String e : exts) {
            if (lower.endsWith(e)) {
                return true;
            }
        }

        return false;
    }

    static void sendFile(
            DataInputStream in,
            DataOutputStream out,
            BufferedReader br,
            String type,
            String[] exts) throws IOException {

        System.out.print(
                "Enter " + type.toLowerCase() + " file path: ");

        String path = br.readLine();

        if (path == null || path.trim().isEmpty()) {
            System.out.println("Invalid file path.");
            out.writeUTF("");
            out.flush();
            return;
        }

        File file = new File(path.trim());

        if (!file.isFile()) {
            System.out.println(
                    "File does not exist or is not a file.");

            out.writeUTF("");
            out.flush();
            return;
        }

        if (!hasExtension(file.getName(), exts)) {
            System.out.println(
                    "Invalid " + type.toLowerCase()
                    + " file format.");

            System.out.println(
                    "Please select a supported file extension.");

            out.writeUTF("");
            out.flush();
            return;
        }

        out.writeUTF(file.getName());
        out.writeLong(file.length());

        System.out.println(
                "Sending " + file.getName()
                + " (" + file.length() + " bytes)...");

        try (FileInputStream fi =
                     new FileInputStream(file)) {

            byte[] buf = new byte[8192];
            int n;

            while ((n = fi.read(buf)) != -1) {
                out.write(buf, 0, n);
            }
        }

        out.flush();

        System.out.println("Server: " + in.readUTF());
    }
}
