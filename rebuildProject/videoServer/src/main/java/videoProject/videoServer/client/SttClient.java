package videoProject.videoServer.client;

import videoProject.videoServer.dto.AudioData;
import videoProject.videoServer.dto.TranscriptionResult;

public interface SttClient {
	TranscriptionResult transcribe (AudioData audio);
}
