// Name: Menura Panditharathna | RGU ID: 2522800
package wildliferescue.exception;

// CSV line has missing or wrong data
public class InvalidCsvDataException extends RescueSystemException {
    public InvalidCsvDataException(String message) {
        super(message);
    }
}
