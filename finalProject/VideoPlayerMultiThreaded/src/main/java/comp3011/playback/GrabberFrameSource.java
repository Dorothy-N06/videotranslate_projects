/* 
 * Authors:
 *   1. Xuan Dan Thuy Nguyen (a2601063) in collaboration with Claude (Anthropic)
 *   AI assistance: README.md - section 6
 *
 */
package comp3011.playback;

import java.util.Queue;
import java.util.function.BooleanSupplier;

import org.bytedeco.javacv.FFmpegFrameGrabber;
import org.bytedeco.javacv.Frame;

import comp3011.audio.AudioPlayer;
import comp3011.audio.*;

final class GrabberFrameSource implements FramePipeline.FrameSource {
	private final FFmpegFrameGrabber grabber;
	private final AudioPlayer audioPlayer;
	private final Queue<PendingAudio> audioQueue;
    private final BooleanSupplier audioEnabled; 
    private FramePipeline.SourceFrame primed;
    
   GrabberFrameSource(FFmpegFrameGrabber grabber, AudioPlayer audioPlayer, Queue<PendingAudio> audioQueue,
            BooleanSupplier audioEnabled) {
        this.grabber = grabber;
        this.audioPlayer = audioPlayer;
        this.audioQueue = audioQueue;
        this.audioEnabled = audioEnabled;
   }
   boolean prime() throws Exception {
       primed = read();
       return primed != null;
   }
   
   InfoVideo videoInfo(String mediaName, int totalFrames, double frameRate, int intFrameRate, int frameDurationUs) {
	   Frame f = primed.frame();
	   InfoVideo iv = new InfoVideo(mediaName, totalFrames, f.imageWidth, f.imageHeight,
			   f.imageDepth, f.imageChannels, f.imageStride, frameRate, intFrameRate, frameDurationUs, grabber.getPixelFormat());
   	return iv;
   }
   
   
    
    @Override
    public FramePipeline.SourceFrame next() throws Exception{
    	if (primed != null) {
    		FramePipeline.SourceFrame first = primed;
    		primed = null;
    		return first;
    	}
    	return read();
    }
    
    private Frame grabNextFrame() throws Exception {
    	if (audioPlayer != null) {
    		return grabber.grab();
    	}
    	return grabber.grabImage();
    }
    
    private FramePipeline.SourceFrame read() throws Exception {
    	for (Frame frame = grabNextFrame();
    			frame != null;
    			frame = grabNextFrame()) {
    		long timestampUs = grabber.getTimestamp();
    		
    		if (audioPlayer != null
                    && frame.samples != null
                    && audioEnabled.getAsBoolean()) {
    			byte[] samples = audioPlayer.copySamples(frame);
    			if (samples.length > 0) {
                    audioQueue.add(new PendingAudio(timestampUs, samples));
                }
    		}
    		
    		if (frame.image != null) {
    			return new FramePipeline.SourceFrame(frame, new InfoFrame(grabber.getFrameNumber(), timestampUs));
    		}
    		
    	}
    	 return null;
    	
    }

}
