import java.io.*;
import java.time.LocalDateTime;
import java.util.*;

/**
 * This class uses two threads to read the file and then process the operation.
 */
public class LibraryBookTracker {
    // Shared list for all threads, used synchronized to be safe
    private static List<Book> catalog = Collections.synchronizedList(new ArrayList<>());
    
    private static int validRecordsProcessed = 0;
    private static int searchResultsCount = 0;
    private static int booksAddedCount = 0;
    private static int errorsEncounteredCount = 0;

    public static void main(String[] args) {
        try {
            
            if (args.length < 2) {
                throw new InsufficientArgumentsException("Please provide both file name and search/add command.");
            }

            String fileName = args[0];
            String operation = args[1];

            if (!fileName.endsWith(".txt")) {
                throw new InvalidFileNameException("File must have a .txt extension.");
            }

            // Define our two threads 
            Thread fileThread = new Thread(new FileReaderTask(fileName));
            Thread opThread = new Thread(new OperationAnalyzerTask(operation, fileName));

            // Run Thread 1: Reader starts first
            fileThread.start();
            fileThread.join(); // Wait until Thread 1 is totally finished

            // Run Thread 2: Analyzer starts only after Reader finishes
            opThread.start();
            opThread.join(); // Wait for Thread 2 to finish

        } catch (Exception e) {
            System.err.println("Main Error: " + e.getMessage());
        } finally {
            // No matter what, always show stats and the closing message
            printStatistics();
            System.out.println("Thank you for using the Library Book Tracker.");
        }
    }

    // Task: FileReader (Reads catalog file args[0])
    static class FileReaderTask implements Runnable {
        private String fileName;
        public FileReaderTask(String fileName) { this.fileName = fileName; }

        @Override
        public void run() {
            File file = new File(fileName);
            try {
                // If file is missing, we create a new one
                if (!file.exists()) file.createNewFile();
                
                try (Scanner sc = new Scanner(file)) {
                    while (sc.hasNextLine()) {
                        String line = sc.nextLine();
                        if (line.trim().isEmpty()) continue;
                        try {
                            // Parse each line and add to catalog
                            catalog.add(parseAndValidate(line));
                            validRecordsProcessed++;
                        } catch (BookCatalogException e) {
                            // Log error for bad lines in file
                            logError(fileName, line, e);
                            errorsEncounteredCount++;
                        }
                    }
                }
                // Always sort the list alphabetically
                Collections.sort(catalog);
            } catch (IOException e) { 
                System.err.println("File error: " + e.getMessage()); 
            }
        }
    }

    // Task: OperationAnalyzer (Processes args[1])
    static class OperationAnalyzerTask implements Runnable {
        private String op, fileName;
        public OperationAnalyzerTask(String op, String fileName) { 
            this.op = op; 
            this.fileName = fileName; 
        }

        @Override
        public void run() {
            try {
                // If the input has colons, it's an 'Add Book' operation
                if (op.contains(":") && op.split(":").length == 4) {
                    Book newBook = parseAndValidate(op);
                    catalog.add(newBook);
                    Collections.sort(catalog); // Sort again after adding
                    saveCatalog(new File(fileName));
                    booksAddedCount = 1;
                    printHeader();
                    printBookRow(newBook);
                } 
                // Otherwise, search for title keyword or ISBN
                else {
                    printHeader();
                    for (Book b : catalog) {
                        if (b.getTitle().toLowerCase().contains(op.toLowerCase()) || b.getIsbn().equals(op)) {
                            printBookRow(b);
                            searchResultsCount++;
                        }
                    }
                }
            } catch (Exception e) {
                // Log if operation input is invalid
                logError(fileName, op, e);
                errorsEncounteredCount++;
            }
        }
    }

    // Parsing method to split and check fields
    private static Book parseAndValidate(String line) throws BookCatalogException {
        String[] parts = line.split(":", -1);
        if (parts.length != 4) throw new MalformedBookEntryException("Line format must be 4 fields.");
        
        // Basic empty checks
        if (parts[0].trim().isEmpty() || parts[1].trim().isEmpty()) 
            throw new MalformedBookEntryException("Title or Author cannot be empty.");
        
        // Check ISBN digits
        if (!parts[2].trim().matches("\\d{13}")) 
            throw new InvalidISBNException("ISBN must be exactly 13 numeric digits.");
            
        return new Book(parts[0].trim(), parts[1].trim(), parts[2].trim(), Integer.parseInt(parts[3].trim()));
    }

    // Save our sorted catalog back to the file
    private static void saveCatalog(File file) throws IOException {
        try (PrintWriter pw = new PrintWriter(new FileWriter(file))) {
            for (Book b : catalog) pw.println(b.toString());
        }
    }

    
    private static void logError(String path, String offendingText, Exception e) {
        File logFile = new File(new File(path).getAbsoluteFile().getParent(), "errors.log");
        try (PrintWriter pw = new PrintWriter(new FileWriter(logFile, true))) {
            String ts = LocalDateTime.now().toString();
            pw.printf("[%s] INVALID LINE: \"%s\" - %s: %s%n", ts, offendingText, e.getClass().getSimpleName(), e.getMessage());
        } catch (IOException ignored) {}
    }

    private static void printHeader() {
        System.out.printf("%-30s %-20s %-15s %5s%n", "Title", "Author", "ISBN", "Copies");
        System.out.println("-".repeat(75));
    }

    private static void printBookRow(Book b) {
        System.out.printf("%-30.30s %-20.20s %-15s %5d%n", b.getTitle(), b.getAuthor(), b.getIsbn(), b.getCopies());
    }

    private static void printStatistics() {
        System.out.println("\n--- Statistics ---");
        System.out.println("Valid records processed: " + validRecordsProcessed);
        System.out.println("Search results: " + searchResultsCount);
        System.out.println("Books added: " + booksAddedCount);
        System.out.println("Errors encountered: " + errorsEncounteredCount);
    }
}
