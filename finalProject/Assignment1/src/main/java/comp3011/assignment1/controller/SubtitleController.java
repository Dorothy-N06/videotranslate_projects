package comp3011.assignment1.controller;

import comp3011.assignment1.dto.*;
import comp3011.assignment1.service.*;
import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.bind.annotation.RestController;
import comp3011.assignment1.service.SubtitleService;
import java.io.IOException;

import org.springframework.http.ResponseEntity;
import org.springframework.web.multipart.MultipartFile;

@RestController
public class SubtitleController {
	private final SubtitleService subtitleService;
	public SubtitleController(SubtitleService subtitleService) {
		this.subtitleService = subtitleService;
	}
	//Create POST /api/v1/subtitles receive the multipart part name audio
	@PostMapping(
			value = "/api/v1/subtitles", 
			consumes = MediaType.MULTIPART_FORM_DATA_VALUE
	)
	
	public ResponseEntity<SubtitleResponse> createSubtitle(
			
			@RequestPart(value = "audio", required = false)
			
			MultipartFile audioFile) 
	
	throws IOException{
		
		if (audioFile == null || audioFile.isEmpty()) {
			// return bad request 400; 
			return ResponseEntity.badRequest().body(null);
		}
		
		AudioUpload audio = new AudioUpload(
				audioFile.getBytes(),
				audioFile.getOriginalFilename(),
				audioFile.getContentType()				
				);
		return ResponseEntity.ok(subtitleService.createSubtitle(audio));
	}
	
}
