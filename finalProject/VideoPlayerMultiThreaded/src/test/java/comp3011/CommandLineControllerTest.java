/*
 * Authors:
 *   1. Xuan Dan Thuy Nguyen (a2601063), in collaboration with Claude (Anthropic)
 *  AI assistance: README.md - section 6
 */

package comp3011;
import org.junit.jupiter.api.Test;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.nio.file.Path;
import java.nio.file.Files;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import org.junit.jupiter.api.io.TempDir;

import comp3011.app.CommandLineController;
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

public class CommandLineControllerTest {
	
	@TempDir
	Path tmp;
	private Path video;
	
	//Build a controller from the given options 
	private CommandLineController parse(String[] options) {
		List<String> args = new ArrayList<>(Arrays.asList(options));
		args.add(video.toString());
		String[] stringArray = new String[0];
		var commandLineController = new CommandLineController(args.toArray(stringArray));
		return commandLineController;
	}
	
	private static List<Class<?>> classesOf(CommandLineController commandLineController){
		List<Class<?>> result = new ArrayList<>();
		for(FrameProcessor processor : commandLineController.getFrameProcessors()) {
			result.add(processor.getClass());
		}
		return result;
		
	}
	
	@Test
	void equivalentCommandLines() throws IOException {
		video = Files.createFile(tmp.resolve("movie.mp4"));
		List<Class<?>> expected = List.of(FrameJitterer.class, FrameFlickerer.class, FrameDuster.class,FrameDuster.class,FrameNumberer.class);
		String[][] commandLines = {
			{"--jitter-frames", "--flicker-frames", "--dust-frames", "--dust-frames", "--number-frames"},
			{"-j", "-f", "-d", "-d", "-n" },
			{"-jfddn"},
			{"-jf", "--dust-frames", "-d", "--number-frames"},
		};
		
		for (String[] options : commandLines){
			assertEquals(expected, classesOf(parse(options)));
		}
	}
	
	@Test
	void processorsAreInCommandLineOrder() throws IOException {
		video = Files.createFile(tmp.resolve("movie.mp4"));
		List<Class<?>> expected = List.of(
                FrameNumberer.class, FrameScratcher.class, FrameScratcher.class, FrameNumberer.class,
                FrameFlickerer.class, FrameBlackAndWhiter.class, FrameYellower.class, FrameVignetter.class,
                FrameDuster.class, FrameJitterer.class, FrameMottler.class, FrameBleeder.class,
                FramePepperer.class);
		String input = "-nssnfwyvdjmbp";
		String[] inputArray  = {input};
	    assertEquals(expected, classesOf(parse(inputArray)));
	}
	
    @Test
    void repeatedEffect()throws IOException {
    	video = Files.createFile(tmp.resolve("movie.mp4"));
		String input = "-ss";
		String[] inputArray  = {input};
		
        List<FrameProcessor> processors = parse(inputArray).getFrameProcessors();

        assertEquals(2, processors.size());
    }
    
    @Test 
    void launchOptionCanBeStackedWithEffect() throws IOException{
    	video = Files.createFile(tmp.resolve("movie.mp4"));
		String[] inputArray  = {"-ax", "-n"};
		CommandLineController commandLineController = parse(inputArray);
		assertTrue(commandLineController.isAudioRequested());
		assertEquals(List.of(FrameNumberer.class), classesOf(commandLineController));
    }
    // Test for assignment 3
    
    @Test
    void subtitleShortOptionRequestsSubtitles() throws IOException {
    	video = Files.createFile(tmp.resolve("movie.mp4"));
    	CommandLineController cli1 = parse(new String[] {"-S",video.toString()});
    	CommandLineController cli2 = parse(new String[] {
    		    "--subtitle-frames",
    		    video.toString()
    		});
        assertTrue(cli1.isSubtitleRequested());
        assertTrue(cli2.isSubtitleRequested());
    }
    @Test
    
    void subtitleOptionWorksWithStackedEffects() throws IOException {
    	video = Files.createFile(tmp.resolve("movie.mp4"));
    	
    	String[] inputArray = {"-Sfy"};
        CommandLineController cli = parse( inputArray);

        assertTrue(cli.isSubtitleRequested());

        assertEquals(
                List.of(
                        FrameFlickerer.class,
                        FrameYellower.class
                ),
                classesOf(cli)
        );
    }
    
    
    
}
