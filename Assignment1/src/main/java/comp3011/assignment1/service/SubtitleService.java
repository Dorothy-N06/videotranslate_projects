package comp3011.assignment1.service;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

import org.springframework.stereotype.Service;
import comp3011.assignment1.client.OpenAISttClient;
import comp3011.assignment1.client.SubtitleTranscriptionClient;
import comp3011.assignment1.client.WhisperVerboseResponse;
import comp3011.assignment1.client.WhisperVerboseResponse.WhisperSegment;
import comp3011.assignment1.dto.AudioUpload;
import comp3011.assignment1.dto.SubtitleCue;
import comp3011.assignment1.dto.SubtitleResponse;


@Service
public class SubtitleService {
	private final  SubtitleTranscriptionClient client;
	private final double NO_SPEECH_PROBABILITY_LIMIT = 0.6;
	private final double LOW_CONFIDENCE_LOG_PROBABILITY = -1.0;
	
	public SubtitleService(SubtitleTranscriptionClient client) {
		this.client = client; 
	} 
	
	public SubtitleResponse createSubtitle(AudioUpload audio)
	{
		WhisperVerboseResponse response = client.transcribe(audio);
		
		SubtitleCueBuilder cueBuilder = new SubtitleCueBuilder();

		List<SubtitleCue> cues = cueBuilder.build(response.words());
		if (cues.isEmpty()) {
		for (WhisperSegment segment : response.segments())
		{
			boolean shouldHideSubtitle = segment.noSpeechProb() > NO_SPEECH_PROBABILITY_LIMIT
					&& segment.avgLogProb() < LOW_CONFIDENCE_LOG_PROBABILITY;
			if (shouldHideSubtitle) {
				continue;
			}
			
			SubtitleCue cue = new SubtitleCue(
					segment.start(),
					segment.end(),
					segment.text()
					
					);
			cues.add(cue);
		}
	}
		cues.sort((Comparator.comparingDouble(SubtitleCue :: startSeconds)));
		return new SubtitleResponse(cues);
	}
}