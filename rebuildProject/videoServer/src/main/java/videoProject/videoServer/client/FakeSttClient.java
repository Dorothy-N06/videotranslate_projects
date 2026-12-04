package videoProject.videoServer.client;

import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Component;

import videoProject.videoServer.dto.AudioData;
import videoProject.videoServer.dto.TranscriptionResult;

@Component
@Profile("local")
public class FakeSttClient implements SttClient {

    @Override
    public TranscriptionResult transcribe(AudioData audio) {
        return new TranscriptionResult("Convert fakeAudio to String");
    }
}