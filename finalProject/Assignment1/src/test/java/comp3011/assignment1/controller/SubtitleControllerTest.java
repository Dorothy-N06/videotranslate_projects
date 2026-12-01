//package comp3011.assignment1.controller;
//
//import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
//import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;
//
//import org.junit.jupiter.api.Test;
//import org.springframework.beans.factory.annotation.Autowired;
//import org.springframework.boot.test.context.TestConfiguration;
//import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
//import org.springframework.context.annotation.Bean;
//import org.springframework.context.annotation.Import;
//import org.springframework.test.web.servlet.MockMvc;
//
//import comp3011.assignment1.client.SubtitleTranscriptionClient;
//import comp3011.assignment1.client.WhisperVerboseResponse;
//import comp3011.assignment1.dto.AudioUpload;
//import comp3011.assignment1.service.SubtitleService;
//@WebMvcTest(SubtitleController.class)
//@Import(SubtitleService.class)
//
//class SubtitleControllerTest {
//	@Autowired
//	private MockMvc mockMvc;
//	// Test if there is the bad request. 
//	@Test
//	void rejectsRequestWithoutAudio() throws Exception {
//		mockMvc.perform(multipart("/api/v1/subtitles"))
//		.andExpect(status().isBadRequest());
//	}
//	
//	@TestConfiguration(proxyBeanMethods = false)
//	static class FakeSubtitleClientConfig {
//		@Bean
//		SubtitleTranscriptionClient subtitleTranscriptionClient() {
//			return new SubtitleTranscriptionClient() {
//				//Prevent the FakeClient call the transcribe. 
//				@Override
//				public WhisperVerboseResponse transcribe(AudioUpload audio) {
//					throw new AssertionError(
//							"Client must not be called when audio is missing"
//					);
//				}
//			};
//		}
//	}
//
//}
