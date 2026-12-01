package comp3011.subtitle;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.Executor;
import java.net.http.HttpResponse;

import comp3011.subtitle.AudioUploadPreparer;
//Read the file media/audio
//POST mutipart field name audio
// Parse JSOn into SubtitleTimline

public class SubtitleClient {
	private static final URI SUBTITLE_URI = URI.create("http://localhost:8080/api/v1/subtitles");
	private final HttpClient httpClient;
	private final ObjectMapper objectMapper;
	private final Executor executor;
	private final AudioUploadPreparer audioUploadPreparer;
	
    public SubtitleClient(
            HttpClient httpClient,
            ObjectMapper objectMapper,
            Executor executor
    ) {
        this.httpClient = httpClient;
        this.objectMapper = objectMapper;
        this.executor = executor;
        this.audioUploadPreparer = new AudioUploadPreparer();
    }
    
    public CompletableFuture<SubtitleTimeline> requestTimeline(Path mediaPath) 
    {
    	return CompletableFuture
                .supplyAsync(
                        () -> {
	                            try {
	                                return audioUploadPreparer.prepare(mediaPath);
	                            } catch (Exception exception) {
	                                throw new IllegalStateException(
	                                        "Audio preparation failed.",
	                                        exception
	                                );
	                            }
                        	}, executor
                		)
                .thenCompose(audio ->
                        httpClient.sendAsync (
                                createRequest(audio),
                                HttpResponse.BodyHandlers.ofString()
                                )
                        		.whenComplete((response, error) ->
                        					{
												try {
													 deleteTemporaryAudio(audio);
													} catch (IOException e) {
														e.printStackTrace();
													}
											 }
                        				)
                				)
                .thenApplyAsync(this::toTimeline, executor);
    }
    
    private void deleteTemporaryAudio(AudioUploadPreparer.PreparedAudio audio) throws IOException {
    	if (!audio.temporary()) {
    		return;
    	}
    		Files.deleteIfExists(audio.path());
    	
    }
    
    private HttpRequest createRequest(AudioUploadPreparer.PreparedAudio audio) {
    	try {
    		String boundary = "subtitle-" + UUID.randomUUID();
    		
    		
    		// Start the multiple part by the boundary 
    		String openingPart = "--" + boundary + "\r\n"
    				+ "Content-Disposition: form-data; name=\"audio\"; "
    				+ "filename=\"" + audio.filename() + "\"\r\n"
    				+ "Content-Type: " + audio.contentType() + "\r\n\r\n";
    		// Create the closing part, notice the serve that the multipart request is over, no data left
    		byte[] closingPart = ("\r\n--" + boundary + "--\r\n").getBytes(StandardCharsets.UTF_8);
    		
    		HttpRequest.BodyPublisher body =
                    HttpRequest.BodyPublishers.concat(
                            HttpRequest.BodyPublishers.ofByteArray(
                                    openingPart.getBytes(
                                            StandardCharsets.UTF_8
                                    )
                            ),
                            HttpRequest.BodyPublishers.ofFile(
                                    audio.path()
                            ),
                            HttpRequest.BodyPublishers.ofByteArray(
                                    closingPart
                            )
                    );
    	return HttpRequest.newBuilder(SUBTITLE_URI)
    			.header("Accept", "application/json")
    			.header(
    					"Content-Type",
    					"multipart/form-data; boundary=" + boundary
    					).POST(body).build();
    			
    	} catch (IOException exception) {
    		throw new IllegalStateException("Could not prepare subtitle request");
    	}
    }
    
    private SubtitleTimeline toTimeline(HttpResponse<String> response) {
    	
    	if (response.statusCode() < 200 || response.statusCode() >= 300) {
    	    System.err.println(
    	            "Subtitle server HTTP status: " + response.statusCode()
    	    );

    	    throw new IllegalStateException(
    	            "Subtitle service returned an unsuccessful response."
    	    );
    	}
    	try {
    		SubtitleResponsePayload payload = objectMapper.readValue(
    				response.body(), 
    				SubtitleResponsePayload.class);
    		List<SubtitleCue> cues = payload.cues().stream()
    				.map(cue -> new SubtitleCue(
    						Math.round(cue.startSeconds() * 1_000_000),
    						Math.round(cue.endSecond() * 1_000_000),
    						cue.text()
    				)).toList();
    		return new SubtitleTimeline(cues);
    	} catch (IOException exception) {
    		throw new IllegalStateException(
    				"Subtitle response could not be read"
    				);
    	}
    }

}
