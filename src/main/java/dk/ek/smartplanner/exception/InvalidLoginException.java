package dk.ek.smartplanner.exception;

public class InvalidLoginException extends SmartPlannerException {
    public InvalidLoginException(String message) {
        super("Wrong email or password");
    }
}
