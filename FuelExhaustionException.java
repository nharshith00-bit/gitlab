package fleet.exceptions;

public class FuelExhaustionException extends Exception {
    public FuelExhaustionException(String message) {
        super(message);
    }

    public FuelExhaustionException(String message, Throwable cause) {
        super(message, cause);
    }
}
