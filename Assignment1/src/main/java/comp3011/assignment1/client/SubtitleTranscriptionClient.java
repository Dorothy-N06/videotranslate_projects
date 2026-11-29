package comp3011.assignment1.client;

import comp3011.assignment1.dto.AudioUpload;

public interface SubtitleTranscriptionClient {
	WhisperVerboseResponse transcribe(AudioUpload audio);
}
