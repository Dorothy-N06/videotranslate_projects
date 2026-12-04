package videoProject.videoServer.client;

import org.jspecify.annotations.Nullable;
import org.springframework.context.annotation.Profile;
import org.springframework.core.io.ByteArrayResource;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.http.InvalidMediaTypeException;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.util.LinkedMultiValueMap;
import org.springframework.util.MultiValueMap;
import org.springframework.web.client.ResourceAccessException;
import org.springframework.web.client.RestClient;

import videoProject.videoServer.dto.AudioData;
import videoProject.videoServer.dto.OpenAiResponse;
import videoProject.videoServer.dto.TranscriptionResult;
import videoProject.videoServer.exception.SttUpstreamException;
import videoProject.videoServer.service.AdminService;

@Component
@Profile("cloud")
public class OpenAiSttClient implements SttClient {
	
	private static final String MODEL = "gpt-4o-mini-transcribe";
	private static final String TRANSCRIPTIONS_URI = "/v1/audio/transcriptions";
	private final RestClient restClient;
	private final AdminService adminService;
	
	
	public OpenAiSttClient (RestClient restClient, AdminService adminService) {
		this.restClient = restClient;
		this.adminService = adminService;
	}
	
	
	@Override
    public TranscriptionResult transcribe(AudioData audio) {
		
		ByteArrayResource audioResource = new ByteArrayResource(audio.audioByte());
		String apiKey = System.getenv("OPENAI_API_KEY");
		if (apiKey == null || apiKey.isBlank()) {
            throw new IllegalStateException(
                    "Transcription service is not configured."
            );
        }
		HttpHeaders fileHeaders = new HttpHeaders();
		fileHeaders.setContentType(safeContentType(audio.contentType()));
		HttpEntity<ByteArrayResource> filePart = new HttpEntity<>(audioResource, fileHeaders);
		MultiValueMap<String, Object> multipartBody =
		        new LinkedMultiValueMap<>();
		
		multipartBody.add("file", filePart);
		multipartBody.add("model", MODEL);
		
		try {
			OpenAiResponse response = restClient.post()
					.uri(TRANSCRIPTIONS_URI)
					.contentType(MediaType.MULTIPART_FORM_DATA)
					.body(multipartBody)
					.retrieve()
					.body(OpenAiResponse.class);
			if (response.text() == null)
			{
			throw new SttUpstreamException(
			            "Cloud transcription returned no text.",
			            null
			    );
			}
			
			adminService.recordUsage(
					response.usage().inputTokens(), 
					response.usage().outputTokens()
			);
			return new TranscriptionResult(response.text());
			
		}catch(ResourceAccessException exception) {
			throw new SttUpstreamException("Open Ai is Unavailable", exception
					);
			} 
    }

	private MediaType safeContentType(String contentType) {
		if (contentType == null || contentType.isBlank()) {
	    	throw new IllegalArgumentException("Content-Type is invalid");
	    }
		try {
			return MediaType.parseMediaType(contentType);
		}catch (InvalidMediaTypeException exception) {
	        throw new IllegalArgumentException(
		        	"Cannot convert Content-Type to MediaType: " + contentType);
		    }
	}

}
