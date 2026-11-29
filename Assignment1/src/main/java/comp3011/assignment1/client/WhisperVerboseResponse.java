package comp3011.assignment1.client;

import java.util.List;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonProperty;

// This DTO used to read JSON from OpenAI. 
@JsonIgnoreProperties(ignoreUnknown = true)
public record WhisperVerboseResponse(
		String text, 
		Usage usage, 
		Double duration, 
		List<WhisperSegment> segments, 
		List<WhisperWord> words)
{
	 @JsonIgnoreProperties(ignoreUnknown = true)
	 public record Usage(
			 @JsonProperty("input_tokens") 
			 Long inputTokens,
			 @JsonProperty("output_tokens") 
			 Long outputTokens) {
	 	} 
	 
	 public record WhisperSegment(
			 double start,
			 double end,
			 String text,
			 
			 @JsonProperty("no_speech_prob") 
			 double noSpeechProb,
			 
			 @JsonProperty("avg_logprob") 
			 double avgLogProb) {}
	 
	 public record WhisperWord
		 (
		  double start,
		  double end, 
		  String word
		 ) {
		 
	 }
}

