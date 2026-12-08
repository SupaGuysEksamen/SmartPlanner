package dk.ek.smartplanner.exception;

public class UnauthorizedAccesException extends SmartPlannerException {
    public UnauthorizedAccesException(String message) {
        super("You do not have permission to perform this action");
    }
}
