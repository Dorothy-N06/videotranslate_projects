/* 
 * Authors:
 *   1. Xuan Dan Thuy Nguyen (a2601063) in collaboration with Claude (Anthropic)
 *   AI assistance: README.md - section 6
 *
 */
package comp3011.playback;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.ArrayBlockingQueue;
import java.util.concurrent.BlockingQueue;
import org.bytedeco.javacv.Frame;

import comp3011.effects.FrameProcessor;

public final class FramePipeline implements AutoCloseable {
	
	public record SourceFrame(Frame frame, InfoFrame info) {
    }
	
	public interface FrameSource {
		SourceFrame next() throws Exception;
	}
	
	public record FrameJob(Frame frame, InfoFrame info) {
    }
	
	// To compare tell that there is no more frame. 
	private static final FrameJob END = new FrameJob(null, null);
	private final List<Thread> threadList = new ArrayList<>();
	private final FrameSource source;
	private final List<FrameProcessor> frameProcessors;
	private final int queueCapacity;
	private boolean started;
	private final List<BlockingQueue<FrameJob>> queues = new ArrayList<>();
	private volatile Throwable failure;
	private volatile boolean finished;
	
	
	
	public FramePipeline(FrameSource source, List<FrameProcessor> frameProcessors, int queueCapacity) {
		if (queueCapacity < 1) {
			throw new IllegalArgumentException("queueCapacity must be at least 1");
		}
		this.source = source;
		this.frameProcessors = frameProcessors;
		this.queueCapacity = queueCapacity;
	}
	
	// All effects are initialise on JavaFX thread 
	public void start(InfoVideo videoInfo) throws Exception {
		if (started) { 
			throw new IllegalStateException("already started");
			}
		started = true; 
		for (FrameProcessor processor : frameProcessors) {
			processor.initialise(videoInfo);
		}
		
		for(int i = 0; i<=frameProcessors.size(); i++) {
			 queues.add(new ArrayBlockingQueue<>(queueCapacity));
		}
		
		Thread decoderThread = new Thread(() -> {
			decodeLoop();
		}, "decoder");
		
		threadList.add(decoderThread);
		
        for (int i = 0; i < frameProcessors.size(); i++) {
            BlockingQueue<FrameJob> in = queues.get(i);
            BlockingQueue<FrameJob> out = queues.get(i + 1);
            FrameProcessor processor = frameProcessors.get(i);
            threadList.add(new Thread(() -> stageLoop(processor, in, out), "effect-" + i));
        }
        
        for(Thread thread : threadList) {
    	   thread.start();
       }
		
	}
	
	private void decodeLoop() {
		BlockingQueue<FrameJob> out = queues.get(0);
		try {
			SourceFrame decoded;
			while((decoded = source.next()) != null) {
				Frame mine = decoded.frame().clone();
				out.put(new FrameJob(mine, decoded.info()));
			}
			sendEnd(out);
		} catch(InterruptedException e) {
			Thread.currentThread().interrupt();
			return;
		} catch (Throwable t) {
			failure = t;
		}
	}
	
	private void stageLoop(FrameProcessor processor, BlockingQueue<FrameJob> in, BlockingQueue<FrameJob> out) {
		try {
			FrameJob frameJob;
			while((frameJob = in.take()) != END ) {
				processor.process(frameJob.frame(), frameJob.info());
				out.put(frameJob);
			}
			sendEnd(out);
			
	    } catch (InterruptedException e) {
	        Thread.currentThread().interrupt();
	        return;
	    } catch (Throwable t) {
	        failure = t;
	    }
	}
	
	private static void sendEnd(BlockingQueue<FrameJob> out ) {
		try {
			out.put(END);
		} catch (InterruptedException e) {
			Thread.currentThread().interrupt();
		}
	}
	
	public FrameJob take() throws InterruptedException{
		BlockingQueue<FrameJob> output = queues.get(queues.size() - 1);
		FrameJob job = output.take();
		if (job == END) {
			output.offer(END);
			if(failure != null) {
				throw new IllegalStateException("pipeline failed", failure);
			}
			return null;
		}
		return job;
	}
	
	@Override
	public void close() throws InterruptedException{
		threadList.forEach(Thread::interrupt);
		for(Thread thread : threadList) {
			thread.join(2000);
		}
	}
	
	// Process three different states output 
    public FrameJob poll() {
        BlockingQueue<FrameJob> output = queues.get(queues.size() - 1);
        FrameJob job = output.poll();
        // When frame is null
        if (job == null) {
            return null;
        }
        //When frame is End 
        if (job == END) {
            output.offer(END);
            finished = true;
            if (failure != null) {
                throw new IllegalStateException("pipeline failed", failure);
            }
            return null;
        }
        // Return FrameJob
        return job;
    }
    
    public boolean isFinished() {
        return finished;
    }
	
}
