package comp3011.assignment1.exception;

public class SttUpstreamException extends RuntimeException {
	private static final long serialVersionUID = 1L;
	private final int upstreamStatusCode;
	
	public SttUpstreamException(int upstreamStatusCode) {
		super("OpenAI transcription request failed (upstream HTTP status: " + upstreamStatusCode + ").");
		this.upstreamStatusCode = upstreamStatusCode;
	}
	public int getUpstreamStatusCode(){
		return upstreamStatusCode;
	}
}
