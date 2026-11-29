package comp3011.assignment1.service;
import comp3011.assignment1.service.*;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.assertEquals;

public class ServerServiceTest {
	
	@Test
	public void accumulatesTranscriptUsageInSeconds() {
		// Create a plain runnable into the constructor to eligble the 
		ServerService service = new ServerService( () -> {});
		
		service.addTranscriptionUsageSeconds(2.5);
		service.addTranscriptionUsageSeconds(1.25);
		System.out.println("-The result: -----" + service.getGlobalUsage().usage());
		assertEquals(3.75, service.getGlobalUsage().usage(), 0.0001);
		
	}

}
