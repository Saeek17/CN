
import java.net.*;
import java.util.Scanner;

public class DNS_16 {

    public static void main(String[] args) {

        Scanner sc = new Scanner(System.in);

        while (true) {

            System.out.println("\n======= DNS LOOKUP =======");
            System.out.println("1. IP Address to Hostname");
            System.out.println("2. Hostname to IP Address");
            System.out.println("3. Exit");

            System.out.print("Enter your choice: ");
            int choice = sc.nextInt();
            sc.nextLine();

            try {

                if (choice == 1) {

                    System.out.print("Enter IP Address: ");
                    String ip = sc.nextLine();

                    InetAddress address =
                            InetAddress.getByName(ip);

                    System.out.println("Hostname: "
                            + address.getCanonicalHostName());

                } else if (choice == 2) {

                    System.out.print("Enter Hostname: ");
                    String hostname = sc.nextLine();

                    InetAddress[] addresses =
                            InetAddress.getAllByName(hostname);

                    System.out.println("IP Addresses:");

                    for (InetAddress addr : addresses) {
                        System.out.println(
                                addr.getHostAddress());
                    }

                } else if (choice == 3) {

                    System.out.println("Exiting DNS Lookup...");
                    break;

                } else {

                    System.out.println("Invalid choice!");
                }

            } catch (UnknownHostException e) {

                System.out.println(
                        "DNS lookup failed. Host not found.");

            }
        }

        sc.close();
    }
}
