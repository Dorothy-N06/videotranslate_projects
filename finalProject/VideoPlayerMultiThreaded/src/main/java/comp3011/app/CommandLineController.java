/*
 * Starter code supplied for Adelaide University COMP3011 Assignment 2.
 * Students are free to modify this file for assessment purposes.
 *
 * Authors:
 *   1. Simon Ratcliffe, in collaboration with GPT-5.6 Terra
 *   2. Xuan Dan Thuy Nguyen, in collaboration with Claude (Anthropic)
 *
 * Modifications (Assignment 2, Part 1: command-line selection of FrameProcessors):
 *   - Added the static maps EFFECTS (option character -> Supplier<FrameProcessor>) and LONG_TO_SHORT
 *     (long name -> option character). A Supplier creates a new processor every time, so a repeated option
 *     (-ss) gives independent instances. A new effect needs one line in the static block.
 *   - parse(): handles long options (--dust-frames), stacked short options (-jfddn) and the video file, in
 *     command-line order; reports unknown options.
 *   - applyOption(): one place that handles every option character (help, audio, maximise, monitors, effects).
 *   - Added getFrameProcessors(), returning an list for the VideoPlayerModel.
 *   - printHelp(): added the frame processor options and the usage text from the specification.
 *
 * Copyright 2026 Simon Ratcliffe
 */
package comp3011.app;

import java.io.File;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Supplier;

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

/**
 * Created in the VideoPlayerApp's main function to receive and parse the video player's command-line arguments.
 *
 * <p>
 * Extracts the video file and supported launch options, reports invalid input
 * or help text, and exposes the resulting launch configuration via methods to the
 * {@link VideoPlayerApp}.
 * </p>
 */
public class CommandLineController {
	
	
	private static final Map<Character, Supplier<FrameProcessor>> Effects = new HashMap<>();
	private static final Map<String, Character> Long_To_Short = new HashMap<>();
	
	static {
        effect('n', "number-frames", FrameNumberer::new);
        effect('s', "scratch-frames", FrameScratcher::new);
        effect('f', "flicker-frames", FrameFlickerer::new);
        effect('w', "black-and-white", FrameBlackAndWhiter::new);
        effect('y', "yellow-frames", FrameYellower::new);
        effect('v', "vignette-frames", FrameVignetter::new);
        effect('d', "dust-frames", FrameDuster::new);
        effect('j', "jitter-frames", FrameJitterer::new);
        effect('m', "mottle-frames", FrameMottler::new);
        effect('b', "bleed-frames", FrameBleeder::new);
        effect('p', "pepper-frames", FramePepperer::new);
        
        Long_To_Short.put("help", 'h');
        Long_To_Short.put("audio", 'a');
        Long_To_Short.put("maximise", 'x');
        Long_To_Short.put("monitor-1", '1');
        Long_To_Short.put("monitor-2", '2');
        Long_To_Short.put("subtitle-frames", 'S');
	}
	
	private static void effect(char shortName, String longName, Supplier<FrameProcessor> factory) {
		Effects.put(shortName, factory);
		Long_To_Short.put(longName, shortName);
	}
    private final String[] args;

    private boolean helpRequested;
    private boolean audioRequested;
    private boolean maximiseRequested;
    private boolean subtitleRequested;
    
    private final List<FrameProcessor> frameProcessors = new ArrayList<>();
    
    private Integer displayId;
    private File videoFile;
    private String errorMessage;

    public CommandLineController(String[] args) {
        this.args = args.clone();
        parse();
        if (errorMessage != null) {
            System.out.println(errorMessage);
        }
        if (helpRequested) {
            printHelp();
        }
    }
    public List<FrameProcessor> getFrameProcessors() {
    	return frameProcessors;
    }

    public File getVideoFile() {
        return videoFile;
    }

    public String getErrorMessage() {
        return errorMessage;
    }

    public int getExitCode() {
        return errorMessage == null ? 0 : 1;
    }

    public Integer getDisplayId() {
        return displayId;
    }

    public boolean isAudioRequested() {
        return audioRequested;
    }

    public boolean isMaximiseRequested() {
        return maximiseRequested;
    }
    
    public boolean isSubtitleRequested() {
    	return subtitleRequested;
    }

    public boolean shouldLaunchApplication() {
        return errorMessage == null && videoFile != null;
    }
    

    private void parse() {
        List<String> videoFiles = new ArrayList<>();
        for (String arg : args) {
        	if (arg.startsWith("--")) {
        		Character option = Long_To_Short.get(arg.substring(2));
        		
        		if (option == null) {
                    errorMessage = "Unknown option: " + arg;
                } else {
                    applyOption(option, arg);
                }
        		} else if(arg.startsWith("-") && arg.length() >1) {
        			
        			char[] result = arg.substring(1).toCharArray();
        			for (char option : result) {
        				 applyOption(option, "-" + option);
        			}
        		} else if (arg.startsWith("-")) {
        			errorMessage = "Unknown option: " + arg;
        			
        		} else {
                videoFiles.add(arg);
            }
        }

        if (videoFiles.size() > 1) {
            errorMessage = "Usage: VideoPlayer [options] [video-file]";
        } else if (videoFiles.size() == 1) {
            videoFile = new File(videoFiles.get(0));
            if (!videoFile.isFile()) {
                errorMessage = "File not found: " + videoFile.getPath();
                videoFile = null;
            }
        } else {
            if (!helpRequested) {
                errorMessage = "No video file specified.";
            }
        }
    }
    
    private void applyOption(char option, String display) {
    	switch (option)
    	{
    	case 'h': 
    		helpRequested = true;
    		break;
    	case 'a':
    		audioRequested = true;
    		break;
    	case 'x': 
    		maximiseRequested = true;
    		break;
    	case '1':
    		setDisplayId(1);
    		break;
    	case '2':
    		setDisplayId(2);
    		break;
    	case 'S':
    		subtitleRequested = true;
    		break;
    	default: 
    		Supplier<FrameProcessor> factory = Effects.get(option);
    		if (factory != null) {
    			frameProcessors.add(factory.get());
    		}
    		else {
    			errorMessage = "Unknown option: " + display;
    		}
    		 break;
    	}
    }
    

    private void setDisplayId(int displayId) {
        if (this.displayId != null && this.displayId != displayId) {
            errorMessage = "Only one display option can be used";
            return;
        }
        this.displayId = displayId;
    }

    private void printHelp() {
        System.out.println("Usage: VideoPlayer [options] [video-file]");
        System.out.println();
        System.out.println("Options:");
        System.out.println("  -h, --help         Show this help message");
        System.out.println("  -a, --audio        Play audio");
        System.out.println("  -x, --maximise     Open the player maximised");
        System.out.println("  -1, --monitor-1    Open the player on display 1");
        System.out.println("  -2, --monitor-2    Open the player on display 2");
        System.out.println("  -S, --subtitle-frames Render subtitles into video frames");
        System.out.println();
        System.out.println("Frame processors:");
        System.out.println("  -n, --number-frames    Render the frame number onto each frame");
        System.out.println("  -s, --scratch-frames   Render vertical film scratches");
        System.out.println("  -f, --flicker-frames   Randomly dim frames");
        System.out.println("  -w, --black-and-white  Convert frames to black and white");
        System.out.println("  -y, --yellow-frames    Apply a warmer colour temperature");
        System.out.println("  -v, --vignette-frames  Darken the frame edges");
        System.out.println("  -d, --dust-frames      Render dust and hair marks");
        System.out.println("  -j, --jitter-frames    Randomly displace frames by a few pixels");
        System.out.println("  -m, --mottle-frames    Add cloudy emulsion mottling");
        System.out.println("  -b, --bleed-frames     Bleed light into frames");
        System.out.println("  -p, --pepper-frames    Pepper frames with dark spots/blotches");
        System.out.println();
        System.out.println("Frame processors are applied in command-line order and may be repeated.");
        System.out.println("Example: -nssnfwyvdjmbp numbers, scratches twice, numbers again, flickers,");
        System.out.println("converts, warms, vignettes, dusts, jitters, mottles, bleeds, then peppers.");
    }
}
