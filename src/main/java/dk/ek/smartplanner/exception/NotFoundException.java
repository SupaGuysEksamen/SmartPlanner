package dk.ek.smartplanner.exception;

public class NotFoundException extends SmartPlannerException {
    public NotFoundException(String type, int id) {
        super(type + " with id " + id + " was not found");
    }
}
