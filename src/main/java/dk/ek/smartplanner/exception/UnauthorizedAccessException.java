package dk.ek.smartplanner.exception;

public class UnauthorizedAccessException extends SmartPlannerException {
    public UnauthorizedAccessException() {
        super("Du har ikke adgang til denne handling");
    }
}
