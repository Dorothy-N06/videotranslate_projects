package comp3011.assignment1.service;
import org.springframework.stereotype.Service;
import java.time.Instant;
import comp3011.assignment1.dto.UptimeResponse;
import comp3011.assignment1.dto.GlobalStatsResponse;
import java.time.Duration;
import java.util.concurrent.atomic.AtomicLong;
import java.util.concurrent.atomic.AtomicBoolean;
import org.springframework.boot.SpringApplication;
import org.springframework.context.ApplicationContext;
import org.springframework.beans.factory.annotation.Autowired;
import comp3011.assignment1.dto.GlobalUsageResponse;



@Service
public class ServerService {
	//Save the server time that it runs. 
	private final Instant utcServerStart = Instant.now(); 
	//Mark has any thread request close the server.
	private final AtomicBoolean shutdownRequested = new AtomicBoolean(false);
	//Real action to close the server.
	private final Runnable shutdownAction;
	//3 global variables. 
	private final AtomicLong transcriptionUsageMilliseconds = new AtomicLong(0);
	private final AtomicLong inputTokens = new AtomicLong(0);
	private final AtomicLong outputTokens = new AtomicLong(0);
	
	// 2 construction. 
	// Create the shutdownAction when running, Spring will exit code 0.
	@Autowired
	public ServerService(ApplicationContext applicationContext) {
		this(() -> SpringApplication.exit(applicationContext, () -> 0));
    }
	
	public ServerService(Runnable shutdownAction) {
		this.shutdownAction = shutdownAction;
	}
	
	public Instant getUtcServerStart() {
		return utcServerStart;
	}
	//Request to close the server. 
	public boolean requestShutdown(){
		boolean noRace = shutdownRequested.compareAndSet(false, true);
		if (!noRace)
		{
			return false;
		}
		// Create a new new thread, waiting 500ms then shutdown action. 
		Thread shutdownThread = new Thread(() -> {
			try {
				Thread.sleep(500);
			} catch (InterruptedException ignored) {}
			shutdownAction.run();
		});
		shutdownThread.start();
		return true;
		}
	
	public long getInputToken() {
		return inputTokens.get();
		}
	
	public long getOutputToken() {
		return outputTokens.get();
		}
	
	public void addTokens(long input, long output)
		{
		if (input < 0 || output < 0 ) {
			throw new IllegalArgumentException("Token counts cannot be negative.");
		}
			inputTokens.addAndGet(input);
			outputTokens.addAndGet(output);	
		}
	
	
	//Calculate how long the server run.
	public UptimeResponse getUptime() {
		Instant utcNow = Instant.now();
		double severUptimeSeconds = Duration.between(utcServerStart, utcNow).toMillis()/1000.0;
		return new UptimeResponse( utcServerStart, utcNow, severUptimeSeconds);
	}
	
	//Encapsulate the current total token count into a DTO.
	public GlobalStatsResponse getGlobalStats() {
		return new GlobalStatsResponse (inputTokens.get(), outputTokens.get());
	}
	
	public long getTranscriptionUsageSeconds() {
		return transcriptionUsageMilliseconds.get();
	}
	
	//Adding the timing transcription, convert double to long milliseconds. 
	public void addTranscriptionUsageSeconds (double seconds) {
		if (seconds < 0) {
			throw new IllegalArgumentException(
					"Transcription usgae must greater than 0");
		}
		long milliseconds = Math.round(seconds * 1_000);
		transcriptionUsageMilliseconds.addAndGet(milliseconds);
	}
	//When the result return, it convert from millisecond to seconds 
	
	public GlobalUsageResponse getGlobalUsage() {
		double seconds = transcriptionUsageMilliseconds.get() / 1_000.0;
		return new GlobalUsageResponse(seconds);
	}
}
