package comp3011.assignment1.service;

import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.assertEquals;
import comp3011.assignment1.dto.TranscriptionResult;
import comp3011.assignment1.service.*;
import comp3011.assignment1.dto.AudioUpload;
import comp3011.assignment1.client.FakeSttClient;
import comp3011.assignment1.client.WhisperVerboseResponse;

public class TranscriptionServiceTest {
	@Test
	public void testSttClientAndReturnTranscript() {
		FakeSttClient fakeSttClient = new FakeSttClient();
		TranscriptionService service = new TranscriptionService(fakeSttClient);
		AudioUpload audioUpload1 = new AudioUpload(new byte[] {1,2,3}, "test.webm", "audio/webm");
		TranscriptionResult result1 = service.transcribe(audioUpload1);
	//WhisperVerboseResponse result1 = fakeSttClient.transcribe(audioUpload1);
	assertEquals("Convert fakeAudio to String", result1.transcriptionText());
	}
}
