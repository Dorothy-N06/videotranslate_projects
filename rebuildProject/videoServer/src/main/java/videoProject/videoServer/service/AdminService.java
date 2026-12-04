package videoProject.videoServer.service;

import java.time.Duration;
import java.time.Instant;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicLong;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.SpringApplication;
import org.springframework.context.ApplicationContext;
import org.springframework.stereotype.Service;

import videoProject.videoServer.dto.GlobalStatsResponse;
import videoProject.videoServer.dto.UptimeResponse;

@Service
public class AdminService {
	//Save the server time that it runs. 
	private final Instant utcServerStart = Instant.now(); 
	private final AtomicLong inputTokens = new AtomicLong(0);
	private final AtomicLong outputTokens = new AtomicLong(0);
	private final AtomicBoolean shutdownRequested = new AtomicBoolean(false);
	private final Runnable shutdownAction;
	
	@Autowired
	 public AdminService(ApplicationContext applicationContext) {
	        this.shutdownAction = () ->
	            SpringApplication.exit(applicationContext, () -> 0);
	    }
	
	public AdminService(Runnable shutdownAction) {
		this.shutdownAction = shutdownAction;
	}
	
	public boolean requestShutdown() {
		boolean noRace = shutdownRequested.compareAndSet(false, true);
		if (!noRace)
		{
			return false;
		}
		
		Thread shutdownThread = new Thread (() -> {
			try {
				Thread.sleep(500);
			}catch (InterruptedException ignored) {}
			shutdownAction.run();
		});
		shutdownThread.start();
		return true;
	}
	
	
	public Instant getUtcServerStart() {
		return utcServerStart;
	}
	
	public UptimeResponse getUptime() {
		Instant utcNow = Instant.now();
		double severUptimeSeconds = Duration.between(utcServerStart, utcNow).toMillis()/1000.0;
		return new UptimeResponse( utcServerStart, utcNow, severUptimeSeconds);
	}
	
	public long getInputToken() {
		return inputTokens.get();
		}
	
	public long getOutputToken() {
		return outputTokens.get();
		}
	
	public void recordUsage(long inputTokenCount, long outputTokenCount) {
        inputTokens.addAndGet(inputTokenCount);
        outputTokens.addAndGet(outputTokenCount);
    }
	
	public GlobalStatsResponse getStats() {
        return new GlobalStatsResponse(
                inputTokens.get(),
                outputTokens.get()
        );
    }
}
