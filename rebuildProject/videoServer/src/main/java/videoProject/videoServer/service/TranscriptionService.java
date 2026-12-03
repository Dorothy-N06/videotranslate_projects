package videoProject.videoServer.service;

import org.springframework.stereotype.Service;

import videoProject.videoServer.client.SttClient;
import videoProject.videoServer.dto.AudioData;
import videoProject.videoServer.dto.TranscriptionResult;

@Service
public class TranscriptionService {
	public final SttClient sttClient;
	
	public TranscriptionService (SttClient sttClient) {
		this.sttClient = sttClient;
	}
	
	public TranscriptionResult transcribe(AudioData audio) {
		return sttClient.transcribe(audio);
	}
}
