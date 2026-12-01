package comp3011.assignment1.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import java.util.List;
import java.util.concurrent.atomic.AtomicInteger;

import org.junit.jupiter.api.Test;

import comp3011.assignment1.client.SubtitleTranscriptionClient;
import comp3011.assignment1.client.WhisperVerboseResponse;
import comp3011.assignment1.client.WhisperVerboseResponse.WhisperSegment;
import comp3011.assignment1.dto.AudioUpload;
import comp3011.assignment1.dto.SubtitleResponse;

public class SubtitleCacheTest {

    private WhisperVerboseResponse successfulResponse() {
        return new WhisperVerboseResponse(
                "Testing first sentence. Hello.",
                null,
                3.5,
                List.of(
                        new WhisperSegment(
                                0.0, 1.5,
                                "Testing first sentence.",
                                0.1, -0.2),
                        new WhisperSegment(
                                2.0, 3.5,
                                "Hello",
                                0.1, -0.2)),
                List.of()
        );
    }

    @Test
    void reusesCacheForSameBytesEvenWhenFilenameChanges() {
        SubtitleCache subtitleCache = new SubtitleCache();
        AtomicInteger transcriptionCalls = new AtomicInteger();

        SubtitleTranscriptionClient fakeClient = audio -> {
            transcriptionCalls.incrementAndGet();
            return successfulResponse();
        };

        SubtitleService service = new SubtitleService(fakeClient, subtitleCache);

        AudioUpload firstAudio = new AudioUpload(
                new byte[] { 1, 2, 3 },
                "original-video.webm",
                "audio/webm"
        );
        
        AudioUpload renamedAudio = new AudioUpload(
                new byte[] { 1, 2, 3 }, // same bytes
                "renamed-video.webm",   // different filename
                "audio/webm"
        );

        SubtitleResponse firstResponse =
                service.createSubtitle(firstAudio);
        assertEquals(1, transcriptionCalls.get());

        SubtitleResponse cachedResponse =
                service.createSubtitle(renamedAudio);
        assertEquals(2, transcriptionCalls.get());
        assertEquals(firstResponse, cachedResponse);
        assertEquals(2, cachedResponse.cues().size());
        assertEquals(
                "Testing first sentence.",
                cachedResponse.cues().get(0).text()
        );
    }

    @Test
    void callsWhisperAgainWhenAudioBytesAreDifferent() {
        SubtitleCache subtitleCache = new SubtitleCache();
        AtomicInteger transcriptionCalls = new AtomicInteger();

        SubtitleTranscriptionClient fakeClient = audio -> {
            transcriptionCalls.incrementAndGet();
            return successfulResponse();
        };

        SubtitleService service =
                new SubtitleService(fakeClient, subtitleCache);

        service.createSubtitle(new AudioUpload(
                new byte[] { 1, 2, 3 },
                "video-one.webm",
                "audio/webm"
        ));

        service.createSubtitle(new AudioUpload(
                new byte[] { 1, 2, 4 }, // different final byte
                "video-two.webm",
                "audio/webm"
        ));

        assertEquals(2, transcriptionCalls.get());
    }

    @Test
    void doesNotCacheAFailedTranscription() {
    	
        SubtitleCache subtitleCache = new SubtitleCache();
        AtomicInteger transcriptionCalls = new AtomicInteger();

        SubtitleTranscriptionClient fakeClient = audio -> {
            int attempt = transcriptionCalls.incrementAndGet();
            if (attempt == 1) {
                throw new IllegalStateException("OpenAI is unavailable");
            }
            return successfulResponse();
        };

        SubtitleService service = new SubtitleService(fakeClient, subtitleCache);
        AudioUpload audio = new AudioUpload(
                new byte[] { 9, 9, 9 },
                "failure-test.webm",
                "audio/webm"
        );
        assertThrows(
                IllegalStateException.class,
                () -> service.createSubtitle(audio)
        );
        String key = service.cacheKey(audio.audioByte());
        assertNull(subtitleCache.get(key));

        var attemp1 = service.createSubtitle(audio); // must call client
        String key2 = service.cacheKey(audio.audioByte());
        assertNotNull(subtitleCache.get(key2));
        var attemp2 = service.createSubtitle(audio); // this one should use cache
        
        assertEquals(3, transcriptionCalls.get());
    }
}