// Name: Menura Panditharathna | RGU ID: 2522800
package wildliferescue.exception;

// File cannot be read or written
public class FileOperationException extends RescueSystemException {
    public FileOperationException(String message) {
        super(message);
    }

    public FileOperationException(String message, Throwable cause) {
        super(message, cause);
    }
}
