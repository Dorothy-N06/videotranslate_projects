package comp3011.assignment1.client;
import comp3011.assignment1.dto.*;


public class FakeSttClient implements SttClient {

    @Override
    public TranscriptionResult transcribe(AudioUpload audio) {
        return new TranscriptionResult("Convert fakeAudio to String");
    }
}
