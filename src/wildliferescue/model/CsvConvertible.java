// Name: Menura Panditharathna | RGU ID: 2522800
package wildliferescue.model;

// Objects that can be saved as a CSV line
public interface CsvConvertible {
    String CSV_SEPARATOR = ",";
    String LIST_SEPARATOR = ";";

    String toCsv();
}
