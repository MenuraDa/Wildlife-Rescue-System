package wildliferescue.exception;

// Incident ID already exists
public class DuplicateIncidentException extends RescueSystemException {
    public DuplicateIncidentException(String message) {
        super(message);
    }
}
