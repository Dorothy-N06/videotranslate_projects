
document.addEventListener("DOMContentLoaded", function() {

    const startRecordingButton = document.getElementById("startRecordingButton");
    const stopRecordingButton = document.getElementById("stopRecordingButton");
    const statusMessage = document.getElementById("statusMessage");
    const audioContainer = document.getElementById("audio-container");
    const transcript = document.getElementById("transcript");

    let mediaRecorder;
    let recorderChunks = [];
    let isRecording = false;
    let recordedBlob = null;

    async function startRecording() {

        if (isRecording) {
            return;
        }

        try {

            recordedBlob = null;
            transcript.value = "";
            audioContainer.replaceChildren();

            const stream = await navigator.mediaDevices.getUserMedia({
                audio: true
            });

            console.log("Microphone stream:", stream);
            console.log("Audio tracks:", stream.getAudioTracks());

            recorderChunks = [];

            mediaRecorder = new MediaRecorder(stream);

            mediaRecorder.ondataavailable = (event) => {

                if (event.data.size > 0) {
                    recorderChunks.push(event.data);
                }

            };

            mediaRecorder.onstop = async () => {
                recordedBlob = new Blob(recorderChunks, {
                    type: mediaRecorder.mimeType
                });

                const recorderUrl = URL.createObjectURL(recordedBlob);

                const audioPreview = document.createElement("audio");

                audioPreview.controls = true;
                audioPreview.src = recorderUrl;

                audioContainer.replaceChildren(audioPreview);

                mediaRecorder.stream.getTracks().forEach((track) => {
                    track.stop();
                });

                isRecording = false;
				
				try {
					statusMessage.textContent = "Sending audio...";
					const data = await sendAudioToSever(recordedBlob);
					transcript.value = data.transcriptionText;
					statusMessage.textContent = "Transcription complete.";
				}catch (error){
					console.log(error);
					statusMessage.textContent = "Could not send audio";
				}
            };
			
            mediaRecorder.start();
            isRecording = true;
			startRecordingButton.disabled = true;
			stopRecordingButton.disabled = false;

            statusMessage.textContent = "Recording...";

        } catch (error) {

            console.log("Error starting recording:", error);
            statusMessage.textContent = "Cannot access microphone.";
        }
    }
	
	function stopRecording(){
		if (mediaRecorder && mediaRecorder.state === "recording")
			{
				mediaRecorder.stop();
				stopRecordingButton.disabled = true;
				statusMessage.textContent = "Preparing audio"
				startRecordingButton.disabled = false;
			}
	}
	
	async function sendAudioToSever(audioBlob) {
		const formData = new FormData();
		// audio is set by the name= "audio" in the input. 
		formData.append("audio", audioBlob, "recording.webm");
		
		const response = await fetch("/api/v1/transcriptions", {
			method: "POST", 
			body: formData
		});
		if (!response.ok) {
			throw new Error("Server returned " + response.status);
		}
		return await response.json();
	}
	
	startRecordingButton.addEventListener("click", startRecording);
	stopRecordingButton.addEventListener("click", stopRecording);

});
