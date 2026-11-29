package comp3011.assignment1.controller;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.beans.factory.annotation.Autowired;
import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.TestConfiguration;
import comp3011.assignment1.client.FakeSttClient;
import comp3011.assignment1.client.SttClient;
import comp3011.assignment1.client.SubtitleTranscriptionClient;
import comp3011.assignment1.service.TranscriptionService;
import org.springframework.context.annotation.Bean;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.context.annotation.Import;
@WebMvcTest(controllers = TranscriptionController.class)
@ActiveProfiles("test")
@Import({
        TranscriptionService.class,
        TranscriptionControllerTest.FakeClientConfig.class
})
public class TranscriptionControllerTest {
	@Autowired
    private MockMvc mockMvc;
	
	@Test
	void uploadAudioandReturnFakeTranscript() throws Exception{
		MockMultipartFile audio = new MockMultipartFile(
				"audio",
				"test.webm",
				"audio/webm",
				new byte[] {1,2,3}
				
				);
	    mockMvc.perform(multipart("/getAudio").file(audio))
	    .andExpect(status().isOk())
	    .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_JSON))
	    .andExpect(jsonPath("$.transcriptionText")
	            .value("Convert fakeAudio to String"));
    }

		 @Test
		 void rejectsRequestWithoutAudio() throws Exception {
		     mockMvc.perform(multipart("/getAudio"))
		             .andExpect(status().isBadRequest());
		 }
	
		@TestConfiguration(proxyBeanMethods = false)
		static class FakeClientConfig {
		
			@Bean
			SttClient sttClient() {
			    return new FakeSttClient();
			}
		}

}
