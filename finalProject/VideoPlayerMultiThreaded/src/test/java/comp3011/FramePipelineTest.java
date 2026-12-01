/*
 * Authors:
 *   Xuan Dan Thuy Nguyen (a2601063) in collaboration with Claude (Anthropic).
 *   AI assistance: README.md - section 6
 */
package comp3011;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assertions.assertTimeoutPreemptively;

import java.time.Duration;
import org.bytedeco.javacv.Frame;
import org.junit.jupiter.api.Test;

import comp3011.effects.FrameBleeder;
import comp3011.effects.FrameNumberer;
import comp3011.effects.FrameProcessor;
import comp3011.playback.FramePipeline;
import comp3011.playback.InfoFrame;
import comp3011.playback.InfoVideo;

import java.nio.ByteBuffer;
import java.util.List;
import java.util.ArrayList;

public class FramePipelineTest {
	
    private static final int WIDTH = 64;
    private static final int HEIGHT = 48;
    private static final int EFFECT_SETS = 2; 
    private static Frame newFrame() {
        return new Frame(WIDTH, HEIGHT, Frame.DEPTH_UBYTE, 3);
    }

    private static InfoVideo videoInfo(int totalFrames) {
        return new InfoVideo("test.mp4", totalFrames, WIDTH, HEIGHT, Frame.DEPTH_UBYTE, 3, newFrame().imageStride,
                24.0, 24, 41_667, 3);
    }
    
    private static void paint (Frame frame, int frameNumber) {
    	 ByteBuffer pixels = (ByteBuffer) frame.image[0];
    	 for (int i = 0; i < pixels.capacity(); i ++) {
    		 pixels.put(i, (byte) (frameNumber * 31 + i * 7));
    	 }
    }
    private static byte[] bytesOf(Frame frame) {
        ByteBuffer pixels = ((ByteBuffer) frame.image[0]).duplicate();
        pixels.clear();
        byte[] copy = new byte[pixels.remaining()];
        pixels.get(copy);
        return copy;
    }
    private static List<FrameProcessor> stackedEffects() {
    	List<FrameProcessor> effects = new ArrayList<>();
        for (int set = 0; set < EFFECT_SETS; set++) {
            effects.add(new FrameNumberer());
            effects.add(new FrameBleeder());
        }
        return effects;
    }
    
    private static FramePipeline.FrameSource creatingSource (int total){
    	Frame shared = newFrame();
    	int[] next = {0};
    	return new FramePipeline.FrameSource() {
    		@Override
    		public FramePipeline.SourceFrame next() {
    			if (next[0] >= total) {
    				return null;
    			}
    			int n = next[0];
    			next[0] ++;
    			paint(shared, n);
    			InfoFrame info = new InfoFrame(n, n*41_667L);
    			return new FramePipeline.SourceFrame(shared, info);
    		}
    	};
    }
    
    private static List<FramePipeline.FrameJob> putToArray(FramePipeline pipeline) throws InterruptedException {
        List<FramePipeline.FrameJob> jobs = new ArrayList<>();
        FramePipeline.FrameJob job;
        while ((job = pipeline.take()) != null) {
            jobs.add(job);
        }
        return jobs;
    }
    
    @Test
    void decoderCopiesFramesBecauseTheSourceReusesItsBuffer() throws Exception {
    	List<FrameProcessor> effects = stackedEffects();
        FramePipeline pipeline = new FramePipeline(creatingSource(50), List.of(), 8);
        pipeline.start(videoInfo(50));
        
        //putToArray need to complete within 10 seconds, this test uses timeout to check if there is deadlock or race condition. 
        List<FramePipeline.FrameJob> jobs = assertTimeoutPreemptively(Duration.ofSeconds(10), () -> putToArray(pipeline));
        assertEquals(50, jobs.size());
        
        for (FramePipeline.FrameJob job : jobs) {
            Frame expected = newFrame();
            paint(expected, job.info().frameNumber());
            assertArrayEquals(bytesOf(expected), bytesOf(job.frame()),
               "pixels of frame " + job.info().frameNumber() + " were overwritten");
          }
    }
    
    @Test
    void pipelineGivesTheSamePixels() throws Exception {
        int total = 40;
        InfoVideo info = videoInfo(total);
        List<FrameProcessor> effects = stackedEffects();
        // Reference: one thread, take each effect process through frame by frame.
        for (FrameProcessor effect : effects) {
            effect.initialise(info);
        }
        // Record the effect apply to a frame in order. 
        List<byte[]> reference = new ArrayList<>();
        Frame work = newFrame();
        for (int n = 0; n < total; n++) {
            paint(work, n);
            for (FrameProcessor effect : effects) {
                effect.process(work, new InfoFrame(n, n * 41_667L));
            }
            reference.add(bytesOf(work));
        }
        // pipeline one thread per effect 
        try (FramePipeline pipeline = new FramePipeline(creatingSource(total), effects, 4)) {
            pipeline.start(info);

            List<FramePipeline.FrameJob> jobs = assertTimeoutPreemptively(Duration.ofSeconds(30), () -> putToArray(pipeline));

            assertEquals(total, jobs.size());
            for (int i = 0; i < total; i++) {
                assertEquals(i, jobs.get(i).info().frameNumber(), "frame order at position " + i);
                assertArrayEquals(reference.get(i), bytesOf(jobs.get(i).frame()), "pixels differ at frame " + i);
            }
        }
    }
    
    @Test
    void closeStopsAllThreadsWhenTheyAreBlocked() throws Exception {
    	List<FrameProcessor> effects = stackedEffects();
        FramePipeline pipeline = new FramePipeline(creatingSource(10_000), effects, 1);
        pipeline.start(videoInfo(10_000));
        Thread.sleep(200); // nobody takes frames output, so every thread is now blocked on a full queue
        assertTimeoutPreemptively(Duration.ofSeconds(5), () -> pipeline.close());
        for (Thread t : Thread.getAllStackTraces().keySet()) {
            boolean ours = t.getName().equals("decoder") || t.getName().startsWith("effect-");
            assertFalse(ours && t.isAlive(),"thread still alive: " + t.getName());
        }
    }
}
