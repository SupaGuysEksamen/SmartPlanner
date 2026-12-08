package dk.ek.smartplanner.exception;

public class SmartPlannerException extends RuntimeException {
    public SmartPlannerException(String message) {
        super(message);
    }

    public SmartPlannerException(String message, Throwable cause) {
        super(message, cause);
    }
}
