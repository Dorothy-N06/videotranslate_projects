package comp3011.assignment1.client;

import org.springframework.web.client.RestClient;
import org.springframework.stereotype.Component;
import comp3011.assignment1.dto.AudioUpload;
import comp3011.assignment1.exception.GlobalExceptionHandler;
import comp3011.assignment1.exception.SttUnavailableException;
import comp3011.assignment1.exception.SttUpstreamException;
import org.springframework.context.annotation.Profile;
import org.springframework.core.io.ByteArrayResource;
import org.springframework.web.client.RestClientResponseException;
import org.springframework.web.client.ResourceAccessException;
import org.springframework.http.HttpEntity;
import org.springframework.util.LinkedMultiValueMap;
import org.springframework.util.MultiValueMap;
import org.springframework.http.HttpHeaders;
import org.springframework.http.InvalidMediaTypeException;
import org.springframework.http.MediaType;
import comp3011.assignment1.service.ServerService;
import comp3011.assignment1.service.SubtitleService;

//Read API key through the configure
//Call HTTP to the OpenAI
//Send the audio
//Receive the transcript 

@Component
public class OpenAISttClient implements SubtitleTranscriptionClient  {
	
	private static final String MODEL = "whisper-1";
	private static final String TRANSCRIPTIONS_URI = "/v1/audio/transcriptions";
	private final RestClient restClient;
	private final ServerService serverService;
	
	
	public OpenAISttClient(
			RestClient openAiRestClient,
			ServerService serverService
			) {
		this.restClient = openAiRestClient;
		this.serverService = serverService;
	}
	
	@Override 
	public WhisperVerboseResponse transcribe(AudioUpload audio)
	{
		ByteArrayResource audioResource = new ByteArrayResource(audio.audioByte()) 
		{	
			@Override
			public String getFilename() {
				return audio.fileName();
				}
		};
		
		HttpHeaders fileHeaders = new HttpHeaders();
		fileHeaders.setContentType(safeContentType(audio.contentType()));
		
		HttpEntity<ByteArrayResource> filePart = new HttpEntity<>(audioResource, fileHeaders);
		
		MultiValueMap<String, Object> multipartBody =
		        new LinkedMultiValueMap<>();
		// 
		multipartBody.add("file", filePart);
		multipartBody.add("model", MODEL);
		multipartBody.add("response_format", "verbose_json");
		multipartBody.add("timestamp_granularities[]", "word");
		multipartBody.add("timestamp_granularities[]", "segment");
		
		//Send the request and parse response
		//URI: Merge with baseURL https://api.openai.com/v1/audio/transcriptions
		
		try {
			WhisperVerboseResponse response = restClient.post()
					.uri(TRANSCRIPTIONS_URI)
					.contentType(MediaType.MULTIPART_FORM_DATA)
					.body(multipartBody)
					.retrieve()
					.body(WhisperVerboseResponse.class);
			if (response.text() == null)
			{
				throw new SttUpstreamException(502);
			}
			
			Double duration = response.duration();

			if (duration != null && duration >= 0) {
			    serverService.addTranscriptionUsageSeconds(duration);
			}
			return response;
			
		} catch (RestClientResponseException exception) {
			System.err.println(
		            "OpenAI transcription upstream HTTP status: "
		            + exception.getStatusCode().value()
		    );
			throw new SttUpstreamException(exception.getStatusCode().value()
					);
		} catch(ResourceAccessException exception) {
			throw new SttUnavailableException("Open Ai is Unavailable", exception
					);
			} 
		}

	private MediaType safeContentType(String contentType) {
	    if (contentType == null || contentType.isBlank()) {
	    	throw new IllegalArgumentException("Content-Type is invalid");
	    }

	    try {
	        return MediaType.parseMediaType(contentType);
	    } catch (InvalidMediaTypeException exception) {
	        throw new IllegalArgumentException(
	        	"Cannot convert Content-Type to MediaType: " + contentType);
	    }
	}
}
