package comp3011.assignment1.service;

import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HexFormat;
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
	private final SubtitleCache subtitleCache;
	private final double NO_SPEECH_PROBABILITY_LIMIT = 0.6;
	private final double LOW_CONFIDENCE_LOG_PROBABILITY = -1.0;
	
	public SubtitleService(SubtitleTranscriptionClient client, SubtitleCache subtitleCache) {
		this.client = client; 
		this.subtitleCache = subtitleCache;
	} 
	
	public SubtitleResponse createSubtitle(AudioUpload audio)
	{
		
		WhisperVerboseResponse response = client.transcribe(audio);
		
		SubtitleCueBuilder cueBuilder = new SubtitleCueBuilder();
		
		String key = cacheKey(audio.audioByte());
		
		SubtitleResponse cachedResponse = subtitleCache.get(key);
		if (cachedResponse != null) {
		    return cachedResponse;
		}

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
		SubtitleResponse responseToCache = new SubtitleResponse(cues);
		subtitleCache.put(key, responseToCache);
		
		return new SubtitleResponse(cues);
	}
	
	public String cacheKey(byte[] audioBytes) {
		try {
			byte[] hash = MessageDigest.getInstance("SHA-256").digest(audioBytes);
			return HexFormat.of().formatHex(hash);
		}catch (NoSuchAlgorithmException exception) {
		throw new IllegalStateException("SHA-256 is unavailable", exception);
			}
		}
	}