package wildliferescue.exception;

// Team is unavailable or at maximum workload
public class TeamUnavailableException extends RescueSystemException {
    public TeamUnavailableException(String message) {
        super(message);
    }
}
