
import java.util.*;

public class LineCoding {

    static class SignalLevel {
        int v1;
        int v2;

        SignalLevel(int v1, int v2) {
            this.v1 = v1;
            this.v2 = v2;
        }
    }

    static class EncodingResult {
        String name;
        ArrayList<SignalLevel> levels;

        EncodingResult(String name, ArrayList<SignalLevel> levels) {
            this.name = name;
            this.levels = levels;
        }
    }

    static ArrayList<SignalLevel> encodeUnipolarNRZ(String data) {
        ArrayList<SignalLevel> levels = new ArrayList<>();

        for (char bit : data.toCharArray()) {
            int v = (bit == '1') ? 5 : 0;
            levels.add(new SignalLevel(v, v));
        }

        return levels;
    }

    static ArrayList<SignalLevel> encodePolarNRZL(String data) {
        ArrayList<SignalLevel> levels = new ArrayList<>();

        for (char bit : data.toCharArray()) {
            int v = (bit == '1') ? 5 : -5;
            levels.add(new SignalLevel(v, v));
        }

        return levels;
    }

    static ArrayList<SignalLevel> encodeNRZI(String data) {
        ArrayList<SignalLevel> levels = new ArrayList<>();
        int signal = -5;

        for (char bit : data.toCharArray()) {
            if (bit == '1') {
                signal = -signal;
            }

            levels.add(new SignalLevel(signal, signal));
        }

        return levels;
    }

    static ArrayList<SignalLevel> encodeAMI(String data) {
        ArrayList<SignalLevel> levels = new ArrayList<>();
        int signal = -5;

        for (char bit : data.toCharArray()) {
            if (bit == '1') {
                signal = -signal;
                levels.add(new SignalLevel(signal, signal));
            } else {
                levels.add(new SignalLevel(0, 0));
            }
        }

        return levels;
    }

    static ArrayList<SignalLevel> encodeManchester(String data) {
        ArrayList<SignalLevel> levels = new ArrayList<>();

        for (char bit : data.toCharArray()) {
            if (bit == '0') {
                levels.add(new SignalLevel(5, -5));
            } else {
                levels.add(new SignalLevel(-5, 5));
            }
        }

        return levels;
    }

    static ArrayList<SignalLevel> encodeDiffManchester(String data) {
        ArrayList<SignalLevel> levels = new ArrayList<>();
        int signal = -5;

        for (char bit : data.toCharArray()) {
            if (bit == '0') {
                signal = -signal;
            }

            levels.add(new SignalLevel(signal, -signal));
            signal = -signal;
        }

        return levels;
    }

    static void drawAllWaveforms(
            String data, ArrayList<EncodingResult> results) {

        int labelWidth = 24;

        // Print binary data header
        System.out.print("\n" + " ".repeat(labelWidth + 2));

        for (char bit : data.toCharArray()) {
            System.out.print(" " + bit + " ");
        }

        System.out.println();

        System.out.print(" ".repeat(labelWidth + 2));

        for (int i = 0; i < data.length(); i++) {
            System.out.print("+-----+");
        }

        System.out.println();
        System.out.println("-".repeat(75));

        // Draw each encoding waveform
        for (EncodingResult res : results) {

            StringBuilder topRow = new StringBuilder();
            StringBuilder midRow = new StringBuilder();
            StringBuilder botRow = new StringBuilder();

            int prevEndVoltage = 0;

            for (int i = 0; i < res.levels.size(); i++) {

                int v1 = res.levels.get(i).v1;
                int v2 = res.levels.get(i).v2;

                // Boundary transition
                boolean boundaryTransition =
                        (i > 0 && v1 != prevEndVoltage);

                if (boundaryTransition) {
                    topRow.append("|");
                    midRow.append("|");
                    botRow.append("|");
                } else {
                    topRow.append(" ");
                    midRow.append(" ");
                    botRow.append(" ");
                }

                // First half of the bit
                topRow.append(v1 == 5 ? "---" : "   ");
                midRow.append(v1 == 0 ? "---" : "   ");
                botRow.append(v1 == -5 ? "---" : "   ");

                // Mid-bit transition
                if (v1 != v2) {
                    topRow.append("|");
                    midRow.append("|");
                    botRow.append("|");
                } else {
                    topRow.append(" ");
                    midRow.append(" ");
                    botRow.append(" ");
                }

                // Second half of the bit
                topRow.append(v2 == 5 ? "---" : "   ");
                midRow.append(v2 == 0 ? "---" : "   ");
                botRow.append(v2 == -5 ? "---" : "   ");

                prevEndVoltage = v2;
            }

            System.out.printf("%-" + labelWidth + "s| %s%n",
                    res.name + " (+5V)", topRow);

            System.out.printf("%-" + labelWidth + "s| %s%n",
                    " (0V)", midRow);

            System.out.printf("%-" + labelWidth + "s| %s%n",
                    " (-5V)", botRow);

            System.out.println("-".repeat(75));
        }
    }

    public static void main(String[] args) {

        Scanner sc = new Scanner(System.in);

        while (true) {

            System.out.print(
                    "\nEnter binary sequence (or type 'exit' to quit): ");

            String data = sc.next().trim();

            if (data.equalsIgnoreCase("exit")) {
                System.out.println("Exiting program. Goodbye!");
                break;
            }

            // Validate binary input
            if (!data.matches("[01]+")) {
                System.out.println(
                        "Invalid input! Enter binary digits (0 and 1) only.");
                continue;
            }

            // Generate all six encoding schemes
            ArrayList<EncodingResult> results = new ArrayList<>();

            results.add(new EncodingResult(
                    "1. Unipolar NRZ", encodeUnipolarNRZ(data)));

            results.add(new EncodingResult(
                    "2. Polar NRZ-L", encodePolarNRZL(data)));

            results.add(new EncodingResult(
                    "3. NRZI", encodeNRZI(data)));

            results.add(new EncodingResult(
                    "4. Bipolar (AMI)", encodeAMI(data)));

            results.add(new EncodingResult(
                    "5. Manchester", encodeManchester(data)));

            results.add(new EncodingResult(
                    "6. Diff Manchester", encodeDiffManchester(data)));

            drawAllWaveforms(data, results);
        }

        sc.close();
    }
}
