/*
 * Authors:
 *   Xuan Dan Thuy Nguyen (a2601063) 
 *
 * AI assistance: README.md - section 6
 */
package comp3011;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;

import org.bytedeco.javacv.Frame;
import org.junit.jupiter.api.Assumptions;
import org.junit.jupiter.api.Test;

import comp3011.effects.FrameBlackAndWhiter;
import comp3011.effects.FrameBleeder;
import comp3011.effects.FrameDuster;
import comp3011.effects.FrameFlickerer;
import comp3011.effects.FrameJitterer;
import comp3011.effects.FrameMottler;
import comp3011.effects.FrameNumberer;
import comp3011.effects.FramePepperer;
import comp3011.effects.FrameProcessor;
import comp3011.effects.FrameScratcher;
import comp3011.effects.FrameVignetter;
import comp3011.effects.FrameYellower;
import comp3011.playback.FramePipeline;
import comp3011.playback.InfoFrame;
import comp3011.playback.InfoVideo;

import java.nio.ByteBuffer;
import java.util.List;
import java.util.ArrayList;
import static org.junit.jupiter.api.Assertions.assertTrue;

public class FrameLoadIT {
	
    private static final int WIDTH = 1920;  
    private static final int HEIGHT = 1080;
    private static final int FRAMES = 30;      
    private static final int EFFECT_SETS = 2;   
    private static final double REAL_TIME_FPS = 24.0;
    
    private static Frame newFrame() {
        return new Frame(WIDTH, HEIGHT, Frame.DEPTH_UBYTE, 3);
    }

    // Write a fake pattern pixel data for frames 
    private static void paint (Frame frame, int frameNumber) {
    	 ByteBuffer pixels = (ByteBuffer) frame.image[0];
    	 for (int i = 0; i < pixels.capacity(); i += 67) {
    		 var theByte = frameNumber * 31 + i * 7;
    		 pixels.put(i, (byte) theByte);
    	 }
    }
    
    // Take all the pixel data then create a byte[] independence.
    private static byte[] bytesOf(Frame frame) {
        ByteBuffer pixels = ((ByteBuffer) frame.image[0]).duplicate();
        pixels.clear();
        byte[] copy = new byte[pixels.remaining()];
        pixels.get(copy);
        return copy;
    }

    private static FramePipeline.FrameSource source(){
    	Frame shared = newFrame();
    	((ByteBuffer) shared.image[0]).put(new byte[((ByteBuffer) shared.image[0]).capacity()]);
    	int[] next = { 0 };
    	return () -> {
    		if (next[0] >= FRAMES) {
    			return null;
    		}
    		int n = next[0]++;
    		paint(shared, n);
    		return new FramePipeline.SourceFrame(shared, new InfoFrame(n, n * 41_708L));
    	};
    }
    
    private static List<FrameProcessor> stackedEffects() {
    	List<FrameProcessor> effects = new ArrayList<>();
        for (int set = 0; set < EFFECT_SETS; set++) {
            effects.add(new FrameNumberer());
            effects.add(new FrameScratcher());
            effects.add(new FrameFlickerer());
            effects.add(new FrameBlackAndWhiter());
            effects.add(new FrameYellower());
            effects.add(new FrameVignetter());
            effects.add(new FrameDuster());
            effects.add(new FrameJitterer());
            effects.add(new FrameMottler());
            effects.add(new FrameBleeder());
            effects.add(new FramePepperer());
        }
        return effects;
    	
    }
    @Test
    void stackedEffectInRealTime() throws Exception {
    	InfoVideo info = new InfoVideo("load", FRAMES, WIDTH, HEIGHT, Frame.DEPTH_UBYTE, 3,
                newFrame().imageStride, 23.976, 24, 41_708, 3);
    	List<FrameProcessor> effects = stackedEffects();
    	for (FrameProcessor effect : effects) {
    		effect.initialise(info);
    	}
    	
    	// ---- single thread (what the original player does) ----
    	List<byte[]> reference = new ArrayList<>();
    	FramePipeline.FrameSource single = source();
    	
    	long singleStart = System.nanoTime();
    	FramePipeline.SourceFrame sf;
    	while((sf = single.next()) != null) {
    		Frame work = sf.frame().clone();
    		for (FrameProcessor effect : effects) {
    			effect.process(work, sf.info());
    		}
    		reference.add(bytesOf(work));
    	}
    	double singleFps = FRAMES / ((System.nanoTime() - singleStart)/ 1_000_000_000.0);
    	
    	// ---- multiple thread (what the original player does) ----
    	List<Integer> frameNumbers = new ArrayList<>();
    	long start = System.nanoTime();
    	double elapsedSeconds;
    	try (FramePipeline pipeline = new FramePipeline(source(), effects, 1)) {
    	    pipeline.start(info);
    	    FramePipeline.FrameJob job;
    	    while ((job = pipeline.take()) != null) {
    	        frameNumbers.add(job.info().frameNumber());
    	        assertArrayEquals(reference.get(job.info().frameNumber()), bytesOf(job.frame()),
    	                "pixels differ at frame " + job.info().frameNumber());
    	    }
    	    elapsedSeconds = (System.nanoTime() - start) / 1_000_000_000.0; // đo TRƯỚC khi close
    	}
    	double pipelineFps = FRAMES / elapsedSeconds;
    	
    	System.out.println("Load Test: " + effects.size() + " effects"  + WIDTH + " X " + HEIGHT + "|" + frameNumbers.size() + "frames");
    	System.out.println("Single thread: " + singleFps);
    	System.out.println("PipeLine thread: " + pipelineFps);
    	System.out.println("Difference speed ratio: " + pipelineFps / singleFps);
        assertEquals(FRAMES, frameNumbers.size());
        for (int i = 0; i < frameNumbers.size(); i++) {
        	assertEquals(i, frameNumbers.get(i), "frame order");
        }
        Assumptions.assumeTrue(Runtime.getRuntime().availableProcessors() >= 4);
        assertTrue(pipelineFps >= REAL_TIME_FPS, "pipeline only reached " + pipelineFps + " fps");
        assertTrue(pipelineFps > singleFps * 1.5, "pipeline is not clearly faster than one thread");
        
    }
    
}
