package videoProject.videoServer.service;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;

import videoProject.videoServer.client.FakeSttClient;
import videoProject.videoServer.dto.AudioData;
import videoProject.videoServer.dto.TranscriptionResult;

public class TranscriptionServiceTest {
	
	@Test
	public void returnsTextFromFakeClient() {
		FakeSttClient fakeSttClient = new FakeSttClient();
		TranscriptionService service = new TranscriptionService(fakeSttClient);
		AudioData audioUpload1 = new AudioData(new byte[] {1,2,3}, "test.webm", "audio/webm");
		TranscriptionResult result = service.transcribe(audioUpload1);
		assertEquals(
                "Convert fakeAudio to String",
                result.transcriptionText()
        );
	}

}
