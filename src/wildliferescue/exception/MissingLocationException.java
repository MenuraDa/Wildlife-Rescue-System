package wildliferescue.exception;

// Incident has no location
public class MissingLocationException extends RescueSystemException {
    public MissingLocationException(String message) {
        super(message);
    }
}
