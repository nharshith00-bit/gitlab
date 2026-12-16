package fleet.exceptions;

public class MaintenanceOverdueException extends Exception {
    public MaintenanceOverdueException(String message) {
        super(message);
    }

    public MaintenanceOverdueException(String message, Throwable cause) {
        super(message, cause);
    }
}
