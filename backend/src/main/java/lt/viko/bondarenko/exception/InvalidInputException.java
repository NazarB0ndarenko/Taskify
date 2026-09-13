package lt.viko.bondarenko.exception;

public class InvalidInputException extends RuntimeException {
    public InvalidInputException(String inputName, Object value) {
        super("Invalid " + inputName + "'s value of " + value);
    }

    public InvalidInputException(String message) {
        super(message);
    }
}
