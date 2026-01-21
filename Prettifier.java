import java.io.*;
import java.time.*;
import java.time.format.*;
import java.util.*;
import java.util.regex.*;

public class Prettifier {

    // -------- Airport data holder --------
    static class AirportData {
        String name;
        String isoCountry;
        String municipality;
        String icao;
        String iata;
        String coordinates;

        AirportData(String name, String isoCountry, String municipality, String icao, String iata, String coordinates) {

            this.name = name;
            this.isoCountry = isoCountry;
            this.municipality = municipality;
            this.icao = icao;
            this.iata = iata;
            this.coordinates = coordinates;
        }
    }

    public static void main(String[] inputArgs) {
    
        String usage = "Itinerary usage:\njava Prettifier.java ./input.txt ./output.txt ./airport-lookup.csv";

        // Input Scanner
        Scanner inputScanner = new Scanner(System.in);
        
        // Help flag
        if (inputArgs.length == 1 && (inputArgs[0].equals("-h") || inputArgs[0].equals("-help"))) {
            System.out.println(usage);
            return;
        }

        // Argument validation
        if (inputArgs.length != 3) {
            System.err.println(usage);
            return;
        }

        String inputFile = inputArgs[0];
        String outputFile = inputArgs[1];
        String lookupFile = inputArgs[2];

        File input = new File(inputFile);
        File lookup = new File(lookupFile);
        File output = new File(outputFile);

        if (!input.exists() || !input.isFile()) {
            System.err.println("Error: Input file does not exist: " + inputFile);
            return;
        }

        if (!lookup.exists() || !lookup.isFile()) {
            System.err.println("Error: Lookup file does not exist: " + lookupFile);
            return;
        }

        if (!lookupFile.toLowerCase().endsWith(".csv")) {
            System.err.println("Error: Lookup file must be a .csv file: " + lookupFile);
            return;
        }

        if (!confirmOverwrite(inputScanner, output)) {
            System.out.println("Operation canceled by user.");
            return;
        }

        try {
            // Load airport lookup data
            Map<String, AirportData> codeToData = loadAirportData(lookupFile);

            // Read and normalize input
            String inputText = readFile(inputFile);
            inputText = normalize(inputText);
            inputText = inputText.replace('−', '-'); // unicode minus '-' -> ASCII

            // Replace airport codes, dates/times
            String processed = replaceCodes(inputText, codeToData);
            processed = replaceDatesAndTimes(processed);

            // Write prettified output
            writeFile(outputFile, processed);

        } catch (Exception e) {
            System.err.println("Error: " + e.getMessage());
            System.exit(1);
        }
    }

    public static boolean confirmOverwrite(Scanner sc, File file) {
        if (!file.exists() || file.length() == 0) return true;

        while (true) {
            System.out.println("Output file already exists. Overwrite? (y/n): ");
            System.out.flush();

            if (!sc.hasNextLine()) continue;
            String ans = sc.nextLine().trim().toLowerCase();

            if (ans.equals("y")) return true;
            if (ans.equals("n")) return false;

            System.out.println("Please enter y or n.");
        }
    }

    // -------- File Helpers --------

    private static String readFile(String filePath) throws IOException {
        StringBuilder sb = new StringBuilder();
        try (BufferedReader br = new BufferedReader(new FileReader(filePath))) {
            String line;
            while ((line = br.readLine()) != null) {
                sb.append(line).append("\n");
            }
        }
        return sb.toString();
    }

    private static void writeFile(String filePath, String content) throws IOException {
        try (BufferedWriter bw = new BufferedWriter(new FileWriter(filePath))) {
            bw.write(content);
        }
    }

    // Normalize \n, swap control chars \r, \f, \v -> \n and trim \n down to 2
    private static String normalize(String text) {
        if (text == null) return null;

        text = text
            .replace("\\n", "\n")
            .replace("\\r", "\n")
            .replace("\\f", "\n")
            .replace("\\v", "\n");

        text = text
            .replace('\r', '\n')
            .replace('\f', '\n')
            .replace("\u000B", "\n"); // vertical tab

        // Collapse runs of 3+ newlines -> exactly 2
        text = text.replaceAll("\n{3,}", "\n\n");

        return text;
    }

    // -------- CSV Loading --------

    private static Map<String, AirportData> loadAirportData(String lookupFile) throws IOException {
        Map<String, AirportData> map = new HashMap<>();

        try (BufferedReader br = new BufferedReader(new FileReader(lookupFile))) {

            String header = br.readLine();
            if (header == null) throw new IOException("Malformed Lookup file: Headers are missing");

            String[] columns = header.split(",", -1); // keep empty column
            if (columns.length < 6) throw new IOException("Malformed Lookup file: Header row requires 6 columns");

            if (!columns[0].trim().equals("name") ||
                !columns[1].trim().equals("iso_country") ||
                !columns[2].trim().equals("municipality") ||
                !columns[3].trim().equals("icao_code") ||
                !columns[4].trim().equals("iata_code") ||
                !columns[5].trim().equals("coordinates")) {

                throw new IOException("Malformed Lookup file: Header columns missing or in wrong order");
            }

            String line;
            int lineNumber = 1; // skip header
            while ((line = br.readLine()) != null) {
                lineNumber++;
                String[] fields = line.split(",(?=(?:[^\"]*\"[^\"]*\")*[^\"]*$)", -1); // split everything outside "", keep empty fields
                if (fields.length != 6) {
                    throw new IOException("Malformed Lookup file: row " + lineNumber + " does not have 6 columns");
                }
                for (int i = 0; i < 6; i++) {
                    if (fields[i].trim().isEmpty()) {
                        throw new IOException("Malformed Lookup file: blank field at row " + lineNumber + ", column " + (i+1));
                    }
                }

                String name = fields[0].trim();
                String isoCountry = fields[1].trim();
                String municipality = fields[2].trim();
                String icao = fields[3].trim();
                String iata = fields[4].trim();
                String coordinates = fields[5].trim();

                AirportData a = new AirportData(name, isoCountry, municipality, icao, iata, coordinates);

                map.put(icao.toUpperCase(), a);
                map.put(iata.toUpperCase(), a);
            }
        }
        return map;
    }

    // -------- Airport Code Replacement (*) --------

    private static String replaceCodes(String text, Map<String, AirportData> map) {
        if (text == null || text.isEmpty()) return text;

        Pattern icaoPattern = Pattern.compile("\\*?##([A-Z]{4})");
        Matcher icaoMatcher = icaoPattern.matcher(text);
        StringBuffer sb = new StringBuffer();

        while (icaoMatcher.find()) {
            String match = icaoMatcher.group(0);
            String code = icaoMatcher.group(1).toUpperCase();
            boolean translate2City = match.startsWith("*");

            AirportData a = map.get(code);
            String replacement = (a == null) ? "##" + code : (translate2City ? a.municipality : a.name);            

            icaoMatcher.appendReplacement(sb, Matcher.quoteReplacement(replacement));
        }
        icaoMatcher.appendTail(sb);

        String temp = sb.toString();

        Pattern iataPattern = Pattern.compile("\\*?#([A-Z]{3})");
        Matcher iataMatcher = iataPattern.matcher(temp);
        sb = new StringBuffer();

        while (iataMatcher.find()) {
            String match = iataMatcher.group(0);
            String code = iataMatcher.group(1).toUpperCase();
            boolean translate2City = match.startsWith("*");

            AirportData a = map.get(code);
            String replacement = (a == null) ? "#" + code : (translate2City ? a.municipality : a.name);

            iataMatcher.appendReplacement(sb, Matcher.quoteReplacement(replacement));
        }
        iataMatcher.appendTail(sb);
   
        return sb.toString();
    }

    // -------- Date/Time Replacement --------

    private static String replaceDatesAndTimes(String text) {
        
        if (text == null || text.isEmpty()) return text;

        Pattern pattern = Pattern.compile("(D|T12|T24)\\(([^)]+)\\)");
        Matcher matcher = pattern.matcher(text);
        StringBuffer sb = new StringBuffer();

        while (matcher.find()) {
            String type = matcher.group(1);
            String datetimeStr = matcher.group(2);
            String replacement;

            try {
                OffsetDateTime odt = OffsetDateTime.parse(datetimeStr);

                replacement = switch (type) { 
                    case "D" -> {
                        DateTimeFormatter fmt = DateTimeFormatter.ofPattern("dd MMM yyyy", Locale.ENGLISH);
                        yield odt.format(fmt);
                    }
                    case "T12" -> {
                        DateTimeFormatter fmt = DateTimeFormatter.ofPattern("hh:mma", Locale.ENGLISH);
                        yield odt.format(fmt) + " (" + formatOffset(odt.getOffset()) + ")";
                    }
                    case "T24" -> {
                        DateTimeFormatter fmt = DateTimeFormatter.ofPattern("HH:mm", Locale.ENGLISH);
                        yield odt.format(fmt) + " (" + formatOffset(odt.getOffset()) + ")";
                    }
                    default -> matcher.group(0); // leave unchanged if type unknown
                };
            } catch (DateTimeParseException e) {
                replacement = matcher.group(0); // leave unchanged if parsing fails
            }

            matcher.appendReplacement(sb, Matcher.quoteReplacement(replacement));
        }

        matcher.appendTail(sb);
        return sb.toString();
    }

    private static String formatOffset(ZoneOffset offset) {
        // If offset is Z (Zulu time), display as (+00:00)
        return offset.equals(ZoneOffset.UTC) ? "+00:00" : offset.toString();
    }
}
