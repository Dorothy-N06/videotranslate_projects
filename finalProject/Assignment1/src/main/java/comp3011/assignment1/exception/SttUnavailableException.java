package comp3011.assignment1.exception;

public class SttUnavailableException extends RuntimeException {
	 private static final long serialVersionUID = 1L;
	public SttUnavailableException(String message, Throwable cause) {
		super(message, cause);
	}

}
