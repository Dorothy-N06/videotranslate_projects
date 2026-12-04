package comp3011.assignment1.controller;

import comp3011.assignment1.dto.*;
import comp3011.assignment1.service.*;

import org.springframework.web.bind.annotation.*;
import org.springframework.web.bind.annotation.RestController;

import java.io.IOException;

import org.springframework.http.ResponseEntity;
import org.springframework.web.multipart.MultipartFile;

@RestController
public class TranscriptionController {
	
	private final TranscriptionService transcriptionService;
	public TranscriptionController(TranscriptionService transcriptionService) {
		
		this.transcriptionService = transcriptionService;
	}
	
	@PostMapping(value="/getAudio", consumes="multipart/form-data")
	public ResponseEntity<TranscriptionResult> createAudio(@RequestPart(value = "audio", required = false) MultipartFile audioFile) throws IOException{
		
		if (audioFile == null || audioFile.isEmpty()) {
		    return ResponseEntity.badRequest().build();
		}

		
		byte[] byteFile = audioFile.getBytes();
		String nameFile = audioFile.getOriginalFilename();
		var contentFile = audioFile.getContentType();
		
		AudioUpload audioUpload = new AudioUpload(byteFile, nameFile, contentFile);
		TranscriptionResult result = transcriptionService.transcribe(audioUpload);		
		return ResponseEntity.status(200).body(result);
	}
}