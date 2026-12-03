package videoProject.videoServer.dto;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonProperty;

public record OpenAiResponse(String text, Usage usage) {
	@JsonIgnoreProperties(ignoreUnknown = true)
	 public record Usage(
		@JsonProperty("input_tokens") 
		Long inputTokens,
		@JsonProperty("output_tokens") 
		Long outputTokens) {
	 	} 

}
