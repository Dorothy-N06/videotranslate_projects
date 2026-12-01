package comp3011.assignment1.controller;

import comp3011.assignment1.service.ServerService;
import comp3011.assignment1.service.SubtitleCache;
import comp3011.assignment1.service.SubtitleService;

import org.junit.jupiter.api.Test;
import org.springframework.http.ResponseEntity;

import comp3011.assignment1.client.SubtitleTranscriptionClient;
import comp3011.assignment1.client.WhisperVerboseResponse;
import comp3011.assignment1.client.WhisperVerboseResponse.WhisperSegment;
import comp3011.assignment1.dto.AudioUpload;
import comp3011.assignment1.dto.GlobalStatsResponse;
import comp3011.assignment1.dto.SubtitleResponse;

import org.springframework.http.HttpStatus;
import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.List;


public class GlobalStatsEndpointTest {
	
	@Test
	void returnsCurrentGlobalTokenTotals() throws Exception{
		ServerService serverService = new ServerService(() -> {});
		serverService.addTokens(15,9);
		
		AdminController controller = new AdminController(serverService);
		ResponseEntity<GlobalStatsResponse> response = controller.globalStats();
		assertEquals(HttpStatus.OK, response.getStatusCode());
		
		GlobalStatsResponse stats = response.getBody();
		System.out.println(stats.inputTokens());
		assertEquals(15,stats.inputTokens());
		assertEquals(9, stats.outputTokens());
	}
	
	@Test
	void hidesSegmentOnlyWhenBothConfidenceConditionsAreTrue() {
		WhisperVerboseResponse response = new WhisperVerboseResponse(null, null, 4.0, 
				List.of
				(
				 new WhisperSegment(0.0, 1.0, "Keep A", 0.7, -0.5),
				 new WhisperSegment(1.0, 2.0, "Keep B", 0.2, -1.2),
				 new WhisperSegment(2.0, 3.0, "Hide me", 0.7, -1.2),
				 new WhisperSegment(3.0, 4.0, "Keep C", 0.6, -1.0)
				),
				List.of()
		);
		SubtitleCache subtitleCache = new SubtitleCache();
		SubtitleTranscriptionClient fakeClient = new SubtitleTranscriptionClient() {
			@Override
			public WhisperVerboseResponse transcribe(AudioUpload audio) {
				return response;
			}
		};
		SubtitleService service = new SubtitleService(fakeClient, subtitleCache);
		AudioUpload audio = new AudioUpload(new byte[] {1}, "test.webm", "audio/webm");
		SubtitleResponse result = service.createSubtitle(audio);
		assertEquals(3, result.cues().size());
		assertEquals("Keep A", result.cues().get(0).text());
		assertEquals("Keep B", result.cues().get(1).text());
		assertEquals("Keep C", result.cues().get(2).text());
	}

}