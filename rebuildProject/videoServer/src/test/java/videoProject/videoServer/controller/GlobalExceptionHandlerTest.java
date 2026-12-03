package videoProject.videoServer.controller;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Import;
import org.springframework.context.annotation.Primary;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.web.servlet.MockMvc;

import videoProject.videoServer.client.SttClient;
import videoProject.videoServer.exception.SttUpstreamException;

@SpringBootTest
@AutoConfigureMockMvc
@Import(GlobalExceptionHandlerTest.FailingSttClientConfig.class)
class GlobalExceptionHandlerTest {

    @Autowired
    private MockMvc mockMvc;

    @Test
    void returnsSafeBadGatewayResponseWhenCloudTranscriptionFails() throws Exception {
        MockMultipartFile audio = new MockMultipartFile(
                "audio", "recording.webm", "audio/webm", new byte[] {1, 2, 3});

        mockMvc.perform(multipart("/api/v1/transcriptions").file(audio))
                .andExpect(status().isBadGateway())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_JSON))
                .andExpect(jsonPath("$.status").value(502))
                .andExpect(jsonPath("$.error").value("Bad Gateway"))
                .andExpect(jsonPath("$.message")
                        .value("Transcription service is temporarily unavailable."))
                .andExpect(jsonPath("$.path").value("/api/v1/transcriptions"))
                .andExpect(jsonPath("$.timestamp").exists());
    }

    @TestConfiguration(proxyBeanMethods = false)
    static class FailingSttClientConfig {

        @Bean
        @Primary
        SttClient failingSttClient() {
            return audio -> {
                throw new SttUpstreamException("OpenAI request failed.", null);
            };
        }
    }
}
