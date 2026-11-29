document.addEventListener("DOMContentLoaded", function(){
	const startRecordingButton = document.getElementById("startRecordingButton");
	const stopRecordingButton = document.getElementById("stopRecordingButton");
	const audioContainer = document.getElementById("audio-container");
	const statusMessage = document.getElementById("statusMessage");
	const transcript = document.getElementById("transcript");
	
	let mediaRecorder;
	let recorderChunks = [];
	let isRecording = false;
	let recordedBlob = null;
	
	async function startRecording(){
		if (isRecording) {
			return;
		}
		try {
			recordedBlob = null;
			transcript.textContent = "";
			audioContainer.replaceChildren();
			const stream = await navigator.mediaDevices.getUserMedia({
				audio: true 
			});
			
			console.log("Microphone stream:", stream);
			console.log("Audio tracks:", stream.getAudioTracks());
				
			recorderChunks = [];
			mediaRecorder = new MediaRecorder(stream);
			

			mediaRecorder.ondataavailable = (event) => {
				console.log("Data available:", event.data.size);
				
				if (event.data.size > 0){
					recorderChunks.push(event.data);
				}
			};
			
			
			mediaRecorder.onstop = async () => {
				
			recordedBlob = new Blob(recorderChunks, {
				type: mediaRecorder.mimeType,
			});
			
			const recorderUrl = URL.createObjectURL(recordedBlob);
			
			const audioPreview = document.createElement("audio");
			audioPreview.controls = true;
			audioPreview.src = recorderUrl;
			audioContainer.replaceChildren(audioPreview);
			
			mediaRecorder.stream.getTracks().forEach((track) =>{
				track.stop();
			});
			
			try {
				statusMessage.textContent = "Uploading audio";
				const formData = new FormData();
				formData.append("audio",recordedBlob , "recording.webm");
				
				const response = await fetch("/getAudio", {
					method: "POST",
					body: formData
				});
				if (!response.ok) {
				   if (response.status === 413) {
				       throw new Error("The audio file is too large.");
				    }throw new Error("Transcription could not be completed.");
				}
				const result = await response.json();
				const transcriptionText = result.transcriptionText;
				if (!transcriptionText) {
				    throw new Error("The server response did not contain a transcript.");
				 }
				 document.getElementById("transcript").textContent = transcriptionText;
				 statusMessage.textContent = "Transcription completed.";
			} catch (error){
				console.error("Transcription error:", error);
				document.getElementById("transcript").textContent = "";
				statusMessage.textContent = "Unable to transcribe this recording. Please try again.";
			} finally {
				isRecording = false;
				startRecordingButton.disabled = false;
			}
			};
			
			mediaRecorder.start();
			
			isRecording = true;
			startRecordingButton.disabled = true;
			stopRecordingButton.disabled = false;
			
			statusMessage.textContent = "Recording...";
			
			
			
			} catch(error){
				
			console.log("Error starting recording: ", error);
			statusMessage.textContent = "Cannot access microphone.";
			}
		}

	function stopRecording(){
		if (mediaRecorder && mediaRecorder.state === "recording"){
			mediaRecorder.stop();
			
			stopRecordingButton.disabled = true;
			statusMessage.textContent = "Preparing audio...";
			startRecordingButton.disabled = false;
			
			}
		}
		
		startRecordingButton.addEventListener("click", startRecording);
		stopRecordingButton.addEventListener("click", stopRecording);
	
})