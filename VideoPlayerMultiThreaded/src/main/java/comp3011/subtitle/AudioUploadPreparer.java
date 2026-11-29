package comp3011.subtitle;

import java.nio.file.Path;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

import org.bytedeco.ffmpeg.global.avcodec;
import org.bytedeco.javacv.FFmpegFrameGrabber;
import org.bytedeco.javacv.FFmpegFrameRecorder;
import org.bytedeco.javacv.Frame;

public class AudioUploadPreparer {
	//Add the limit for the upload and method prepare. 
	private static final long MAX_UPLOAD_BYTES = 18L * 1024 * 1024;
    public record PreparedAudio(
            Path path,
            String filename,
            String contentType,
            boolean temporary)
    {}
    
    
    
    public PreparedAudio prepare(Path mediaPath) throws Exception{
    	if (mediaPath == null) {
    		throw new IllegalArgumentException("Media file does not exist");
    	}
    	String contentType = contentTypeFor(mediaPath);
    	long size = java.nio.file.Files.size(mediaPath);
    	// If the input is audio, small, upload directly
    	if (contentType.startsWith("audio/") && size <= MAX_UPLOAD_BYTES) {
    		
    		return new PreparedAudio(
    				mediaPath,
    				mediaPath.getFileName().toString(),
    				contentType,
    				false
    		);
    	}
    	//Video/audio too large: extract into m4a.
    	Path temporaryAudio = java.nio.file.Files.createTempFile(
    			"comp3011-subtitle-", ".m4a");
    	
        try {
            extractAudioToM4a(mediaPath, temporaryAudio);

            if (Files.size(temporaryAudio) > MAX_UPLOAD_BYTES) {
                throw new IllegalStateException(
                        "Audio is too large for subtitle upload"
                );
            }
            return new PreparedAudio(temporaryAudio, baseName(mediaPath) + ".m4a", "audio/mp4", true);
    	} catch (Exception exception) {
    		java.nio.file.Files.deleteIfExists(temporaryAudio);
            throw exception;
    	}
    	
    	
    }
    
    private void extractAudioToM4a(
    		Path inputMedia,
    		Path outputAudio
    		) throws Exception {
    	// FFmpegFrameGrabber reads the orignal media
    	 try (FFmpegFrameGrabber grabber =
    	            new FFmpegFrameGrabber(inputMedia.toFile())) {
    		 grabber.start();
    		 
    		 if(!grabber.hasAudio() || grabber.getAudioChannels() <= 0) {
    			 throw new IllegalStateException("This media file does not contain an audio track");
    		 }
    		 // Only get the audio samples
    		 int sampleRate = grabber.getSampleRate();
    		 if (sampleRate <= 0) {
    			    sampleRate = 44_100;
    			}
    			int audioChannels = grabber.getAudioChannels();
    			try (
    					// Write audio into M4A/AAC bitrate 96 kbps, much smaller. 
    					FFmpegFrameRecorder recorder = new FFmpegFrameRecorder(outputAudio.toFile(), audioChannels))
    					{
		    	            recorder.setFormat("ipod");
		    	            recorder.setAudioCodec(avcodec.AV_CODEC_ID_AAC);
		    	            recorder.setSampleRate(sampleRate);
		    	            recorder.setAudioChannels(audioChannels);
		    	            recorder.setAudioBitrate(96_000);
		    	            recorder.start();
		    	            try {
		    	            	Frame audioFrame;
		    	            	while ((audioFrame = grabber.grabSamples()) != null){
		    	            		if (audioFrame.samples == null) {
		    	            			continue;
		    	            		}
		    	            		recorder.setTimestamp(grabber.getTimestamp());
		    	            		recorder.recordSamples(
		    	            				sampleRate,
		    	            				audioChannels,
		    	            				audioFrame.samples
		    	            				);
		    	            	}
		    	            }finally {recorder.stop();}
    					};
    		 
    	 }
    	
    	
    }
    
    private String contentTypeFor(Path file) throws IOException {
    	String type = Files.probeContentType(file);
    	if (type!= null) {
    		return type;
    	}
   
    	String name = file.getFileName()
    			.toString()
    			.toLowerCase();
    	
    	if (name.endsWith("mp3")) {
    		return "audio/mpeg";
    	}
    	
    	if (name.endsWith(".m4a")) {
    		return "audio/mp4";
    	}
    	
        if (name.endsWith(".webm")) {
            return "audio/webm";
        }
        return "application/octet-stream";
    	
    }
    
    private String baseName (Path file) {
    	String name = file.getFileName().toString();
    	int dot = name.lastIndexOf(".");
    	if (dot > 0) {
    	    return name.substring(0, dot);
    	} else {
    	    return name;
    	}
    }
    
}