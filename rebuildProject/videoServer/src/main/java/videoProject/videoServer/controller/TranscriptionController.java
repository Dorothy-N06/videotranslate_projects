package videoProject.videoServer.controller;

import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

import videoProject.videoServer.dto.AudioData;
import videoProject.videoServer.dto.TranscriptionResult;
import videoProject.videoServer.service.TranscriptionService;

import java.io.IOException;

import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;

@RestController
public class TranscriptionController {
	private final TranscriptionService transcriptionService; 
	
	public TranscriptionController(
			TranscriptionService transcriptionService) {
		this.transcriptionService = transcriptionService;
	}
	
	@PostMapping (path="/api/v1/transcriptions", 
			consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
	
	public TranscriptionResult transcribe(
			@RequestParam("audio") MultipartFile audio
			) throws IOException 
	{   
		AudioData audioData = new AudioData(
				audio.getBytes(),
				audio.getOriginalFilename(),
				audio.getContentType()
		);
		return transcriptionService.transcribe(audioData);
	}
}
