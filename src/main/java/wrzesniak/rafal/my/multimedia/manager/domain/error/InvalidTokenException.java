package wrzesniak.rafal.my.multimedia.manager.domain.error;

public class InvalidTokenException extends RuntimeException {

    public InvalidTokenException(String message) {
        super(message);
    }
}
