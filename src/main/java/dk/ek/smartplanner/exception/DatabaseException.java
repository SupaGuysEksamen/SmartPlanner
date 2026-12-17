package dk.ek.smartplanner.exception;

public class DatabaseException extends SmartPlannerException {
    public DatabaseException(String message) {
        super(message);
    }

    public DatabaseException(String message, Throwable cause) {super(message, cause);
    }
}
