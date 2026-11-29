package comp3011.assignment1.client;
// As the TranscriptionService needs SttClient
// Spring find the SimpleSttClient to test the ApplicationcoNTEXT = Assignment1ApplicationTests pass
import org.springframework.stereotype.Component;

import comp3011.assignment1.dto.AudioUpload;
import comp3011.assignment1.dto.TranscriptionResult;

@Component
public class SimpleSttClient implements SttClient {

    @Override
    public TranscriptionResult transcribe(AudioUpload audio) {
        return new TranscriptionResult("Simple transcription result");
    }
}