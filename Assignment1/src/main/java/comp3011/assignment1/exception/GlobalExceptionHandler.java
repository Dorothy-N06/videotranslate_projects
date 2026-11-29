package comp3011.assignment1.exception;

import comp3011.assignment1.dto.ErrorResponse;
import jakarta.servlet.http.HttpServletRequest;
import java.time.Instant;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.multipart.MaxUploadSizeExceededException;

@RestControllerAdvice
public class GlobalExceptionHandler {

	@ExceptionHandler(SttUpstreamException.class)
	public ResponseEntity<ErrorResponse> handleUpstream(SttUpstreamException ex, HttpServletRequest request) {
        return buildError(HttpStatus.BAD_GATEWAY,
                "The speech-to-text service is currently unavailable.", request);
	}

    @ExceptionHandler(SttUnavailableException.class)
    public ResponseEntity<ErrorResponse> handleUnavailable(SttUnavailableException ex, HttpServletRequest request) {
        return buildError(HttpStatus.SERVICE_UNAVAILABLE,
                "The speech-to-text service could not be reached.", request);
    }

	@ExceptionHandler(IllegalArgumentException.class)
	public ResponseEntity<ErrorResponse> handleBadRequest(IllegalArgumentException ex, HttpServletRequest request) {
        return buildError(HttpStatus.BAD_REQUEST, "The request is invalid.", request);
    }
	
	@ExceptionHandler(MaxUploadSizeExceededException.class)
	public ResponseEntity<ErrorResponse> handleTooLarge(MaxUploadSizeExceededException ex, HttpServletRequest request) {
        return buildError(HttpStatus.CONTENT_TOO_LARGE, "The uploaded audio is too large", request);
    }
	@ExceptionHandler(Exception.class)
	public ResponseEntity<ErrorResponse> handleUnexpected(
	        Exception ex,
	        HttpServletRequest request
	) {
	    System.err.println(
	            "Unexpected subtitle server error: "
	            + ex.getClass().getName()
	    );
	    ex.printStackTrace();

	    return buildError(
	            HttpStatus.INTERNAL_SERVER_ERROR,
	            "An unexpected server error occurred.",
	            request
	    );
	}
	
	private ResponseEntity<ErrorResponse> buildError(HttpStatus status, String message, HttpServletRequest request){
		ErrorResponse body = new ErrorResponse(
				Instant.now().toString(),
				status.value(),
				status.getReasonPhrase(),
				message,
				request.getRequestURI());
		return ResponseEntity.status(status).body(body);
	}
}
