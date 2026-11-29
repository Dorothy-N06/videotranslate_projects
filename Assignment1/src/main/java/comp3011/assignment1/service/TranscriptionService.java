package comp3011.assignment1.service;

import comp3011.assignment1.client.*;

import comp3011.assignment1.dto.TranscriptionResult;
import org.springframework.stereotype.Service;
import comp3011.assignment1.dto.AudioUpload;

@Service
public class TranscriptionService {
	public final SttClient sttClient;
	
	public TranscriptionService (SttClient sttClient)
	{
		this.sttClient = sttClient;
	}
	
	public TranscriptionResult transcribe(AudioUpload audio) {
		return sttClient.transcribe(audio);
	}
}