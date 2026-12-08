package dk.ek.smartplanner.exception;

public class UnauthorizedAccesException extends SmartPlannerException {
    public UnauthorizedAccesException() {
        super("You do not have permission to perform this action");
    }
}
