package dk.ek.smartplanner.exception;

public class InvalidLoginException extends SmartPlannerException {
    public InvalidLoginException() {
        super("Wrong email or password");
    }
}
