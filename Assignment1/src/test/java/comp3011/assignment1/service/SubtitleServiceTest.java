package comp3011.assignment1.service;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.List;

import org.junit.jupiter.api.Test;

import comp3011.assignment1.client.SubtitleTranscriptionClient;
import comp3011.assignment1.client.WhisperVerboseResponse;
import comp3011.assignment1.client.WhisperVerboseResponse.WhisperSegment;
import comp3011.assignment1.dto.AudioUpload;
import comp3011.assignment1.dto.SubtitleResponse;

public class SubtitleServiceTest {
	@Test
	void mapsWhisperSegmentsToTimedSubtitleCues() {
		WhisperVerboseResponse response = new WhisperVerboseResponse(
				"Testing first sentence. Testing second sentence. ",
				null, 
				4.0,
				List.of(
					new WhisperSegment(2.0, 3.5, " Testing second sentence. ", 0.1, -2.0),
					new WhisperSegment(0.0, 1.5, " Testing first sentence. ", 0.1, -0.2)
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
		AudioUpload audio = new AudioUpload(new byte[] {1,2,3}, "test.webm", "audio/webm");
		SubtitleResponse result = service.createSubtitle(audio);
		
		assertEquals(2, result.cues().size());
		// Service must sort by the startSeconds
		assertEquals(0.0, result.cues().get(0).startSeconds());
		assertEquals(1.5, result.cues().get(0).endSecond());
		assertEquals(" Testing first sentence. ", result.cues().get(0).text());
		
		// Service must sort by the startSeconds
		assertEquals(2.0, result.cues().get(1).startSeconds());
		assertEquals(3.5, result.cues().get(1).endSecond());
		assertEquals(" Testing second sentence. ", result.cues().get(1).text());
	}

}
