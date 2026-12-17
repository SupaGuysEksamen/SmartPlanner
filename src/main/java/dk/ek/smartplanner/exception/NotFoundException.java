package dk.ek.smartplanner.exception;

public class NotFoundException extends SmartPlannerException {
    public NotFoundException(String type, int id) {
        super(type + " med id " + id + " blev ikke fundet");
    }
}
