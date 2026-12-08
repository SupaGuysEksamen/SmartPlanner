package dk.ek.smartplanner.exception;

public class UnauthorizedAccessException extends SmartPlannerException {
    public UnauthorizedAccessException() {
        super("You do not have permission to perform this action");
    }
}
