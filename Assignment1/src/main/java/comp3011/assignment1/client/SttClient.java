package comp3011.assignment1.client;

import comp3011.assignment1.dto.TranscriptionResult;
import comp3011.assignment1.dto.AudioUpload;


public interface SttClient {
	TranscriptionResult transcribe(AudioUpload audio);
}