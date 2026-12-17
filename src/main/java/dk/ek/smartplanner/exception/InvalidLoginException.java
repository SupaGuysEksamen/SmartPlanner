package dk.ek.smartplanner.exception;

public class InvalidLoginException extends SmartPlannerException {
    public InvalidLoginException() {
        super("Forkert e-mail eller kodeord");
    }
}
