package comp3011.assignment1.controller;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;

import comp3011.assignment1.dto.GlobalUsageResponse;
import comp3011.assignment1.service.ServerService;

public class GlobalUsageTest {
	
	@Test
	void returnCorrectUsageSeconds() {
		ServerService serverService = new ServerService(() -> {});
		AdminController controller = new AdminController(serverService);
		
		serverService.addTranscriptionUsageSeconds(2.31);
		serverService.addTranscriptionUsageSeconds(1.2);
		long secondToMillisec = serverService.getTranscriptionUsageSeconds();
		assertEquals(3510, secondToMillisec);
		
		GlobalUsageResponse globalUsage = serverService.getGlobalUsage();
		assertEquals(3.51,globalUsage.usage());		
	}
	

}
