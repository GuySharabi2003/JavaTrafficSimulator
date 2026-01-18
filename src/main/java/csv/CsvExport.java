package csv;

import java.io.FileWriter;
import java.io.IOException;

public class CsvExport {

    /**
     * Exports a 2D string array to a semicolon-separated CSV file.
     *
     * @param data     table data (rows x columns)
     * @param filename output file path
     */
    public void exportToCsv(String[][] data, String filename) {
        try (FileWriter writer = new FileWriter(filename)) {
            for (String[] row : data) {
                for (int i = 0; i < row.length; i++) {
                    writer.append(row[i]);
                    if (i < row.length - 1) {
                        writer.append("; ");
                    }
                }
                writer.append("\n");
            }
        } catch (IOException e) {
            e.printStackTrace();
        }
    }
}