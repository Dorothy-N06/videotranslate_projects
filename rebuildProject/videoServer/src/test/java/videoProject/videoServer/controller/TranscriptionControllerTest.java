package videoProject.videoServer.controller;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.beans.factory.annotation.Autowired;
import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;
@SpringBootTest
@AutoConfigureMockMvc
public class TranscriptionControllerTest {
	
	@Autowired
	private MockMvc mockMvc;
	
	
	@Test
    void rejectsRequestWithoutAudio() throws Exception {
        mockMvc.perform(multipart("/api/v1/transcriptions"))
                .andExpect(status().isBadRequest());
    }
	
	@Test
	void returnsTemporaryTranscriptForAudio() throws Exception{
		MockMultipartFile audio = new MockMultipartFile(
				"audio", "recording.webm", "audio/webm", new byte[] {1,2,3}
				);
	mockMvc.perform(multipart("/api/v1/transcriptions").file(audio))
	.andExpect(status().isOk())
	.andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_JSON));
	}

}
