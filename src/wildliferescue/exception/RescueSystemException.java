// Name: Menura Panditharathna | RGU ID: 2522800
package wildliferescue.exception;

// Parent of all custom exceptions
public class RescueSystemException extends Exception {
    public RescueSystemException(String message) {
        super(message);
    }

    public RescueSystemException(String message, Throwable cause) {
        super(message, cause);
    }
}
