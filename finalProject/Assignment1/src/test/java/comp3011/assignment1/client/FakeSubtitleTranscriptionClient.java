package comp3011.assignment1.client;
import comp3011.assignment1.dto.AudioUpload;
import java.util.List;

class FakeSubtitleTranscriptionClient implements SubtitleTranscriptionClient {
	public WhisperVerboseResponse transcribe(AudioUpload audio) {
		return new WhisperVerboseResponse(
				"Convert fakeAudio to String",
				null,
				0.0,
				List.of(),
				List.of()
				);
	}
}