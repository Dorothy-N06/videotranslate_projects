/*
 * Starter code supplied for Adelaide University COMP3011 Assignment 2.
 * Students are free to modify this file for assessment purposes.
 *
 * Authors:
 *   1. Simon Ratcliffe, in collaboration with GPT-5.6 Terra
 *   2. Xuan Dan Thuy Nguyen (Dorothy), in collaboration with Claude (Anthropic)
 *
 * 		Modifications (Assignment 2):
 *   - The constructor now receives the List<FrameProcessor> built by CommandLineController (passed in from
 *     VideoPlayerApp) and hands it to the VideoPlayerModel constructor. The effects are therefore chosen on the
 *     command line instead of being hard-coded in the Model.
 *
 * Copyright 2026 Simon Ratcliffe
 */
package comp3011;

import java.io.File;
import java.net.http.HttpClient;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.atomic.AtomicReference;
import java.util.function.BiConsumer;

import com.fasterxml.jackson.databind.ObjectMapper;

import comp3011.subtitle.SubtitleClient;
import comp3011.subtitle.SubtitleCue;
import comp3011.subtitle.SubtitleTimeline;
import javafx.scene.Scene;
import javafx.scene.image.Image;
import javafx.scene.input.KeyCode;
import javafx.scene.input.KeyEvent;

/**
 * The controller part of the video player model-view-controller architecture.
 * 
 * <p>
 * Wires up events from the {@link VideoPlayerView} to the {@link VideoPlayerModel}.
 * This includes button actions, keyboard shortcuts and display resizing.
 * </p>
 */
public class VideoPlayerController {
    private final VideoPlayerModel model;
    private final VideoPlayerView view;
    private final BiConsumer<Integer, Integer> videoSizeChangedHandler;
    // A background for thread to prepare the request and read the subtitle JSON
    private final ExecutorService subtitleExecutor;
    //Save the subtitle timeline in current; initially is null because havent subtitle. 
    private final AtomicReference<SubtitleTimeline> subtitleTimeline;
    //Object to call POST /api/v1/subtitles
    private final SubtitleClient subtitleClient;
    
    private boolean subtitleVisible = true;
    private String lastSubtitleText = "";
    private long lastMediaTimestampUs = -1;
    private File subtitleMediaFile;
    private boolean subtitleLoadInProgress;
    
    public VideoPlayerController(
            boolean audioEnabled,
            List<FrameProcessor> frameProcessors,
            BiConsumer<Integer, Integer> videoSizeChangedHandler,
            boolean subtitlesInitiallyEnabled) 
    {
        this.videoSizeChangedHandler = videoSizeChangedHandler;
        this.subtitleExecutor = Executors.newSingleThreadExecutor();
        this.subtitleTimeline = new AtomicReference<>();

        this.subtitleVisible = subtitlesInitiallyEnabled;
        
        
        
        this.subtitleClient = new SubtitleClient( 
        		HttpClient.newHttpClient(),
        		new ObjectMapper(),
        		subtitleExecutor);
        model = new VideoPlayerModel(
                audioEnabled,
                frameProcessors,
                this::onVideoSizeChanged,
                this::onFrameReady,
                this::onStatusChanged,
                this::onPlaybackStateChanged,
                this::onAudioOutputStateChanged,
                this::updateSubtitleForTimestamp);
        
        this.view = new VideoPlayerView();
       
        view.getStartOverButton().setOnAction(_ -> startOver());
        view.getBackFiveButton().setOnAction(_ -> backFiveSeconds());
        view.getPausePlayButton().setOnAction(_ -> togglePause());
        view.getForwardFiveButton().setOnAction(_ -> forwardFiveSeconds());
        view.getStopButton().setOnAction(_ -> stopAndExit());
        view.getAudioButton().setOnAction(_ -> toggleAudioOutput());
        view.getSubtitleButton().setOnAction(_ -> toggleSubtitles());
        view.showAudioEnabled(model.isAudioOutputEnabled());
        //The CC and button S just change the volatile boolean enabled. Not call the server
        view.showSubtitleEnabled(subtitleVisible);
        
    }
    // Create the toggleSubtitles method
    private void toggleSubtitles() {
    	//Hide the button after 
        subtitleVisible = !subtitleVisible;
        view.showSubtitleEnabled(subtitleVisible);
        
        if (!subtitleVisible) {
            setSubtitleTextIfChanged("");
            return;
        }
        ensureSubtitleTimelineLoaded(subtitleMediaFile);
        if (lastMediaTimestampUs >= 0) {
            updateSubtitleForTimestamp(lastMediaTimestampUs);
        }
    }
    
    private void setSubtitleTextIfChanged(String text) {
        if (text.equals(lastSubtitleText)) {
            return;
        }

        lastSubtitleText = text;
        view.setSubtitleText(text);
    }
    
    private void updateSubtitleForTimestamp(long mediaTimestampUs) {
    	lastMediaTimestampUs =  mediaTimestampUs;
    	
    	if (!subtitleVisible) {
    		setSubtitleTextIfChanged("");
    		return;
    	}
    	SubtitleTimeline timeline = subtitleTimeline.get();
    	if (timeline == null){
    		setSubtitleTextIfChanged("");
    		return;
    	}
    	
    	SubtitleCue cue = timeline.cueAt(mediaTimestampUs);
    	if (cue == null) {
    		setSubtitleTextIfChanged("");
    	} else {
    		setSubtitleTextIfChanged(cue.text());
    	}
    }
    
    public void close() {
    	subtitleExecutor.shutdownNow();
    }

    public void installKeyboardShortcuts(Scene scene) {
        scene.addEventFilter(KeyEvent.KEY_PRESSED, event -> {
            if (event.getCode() == KeyCode.ESCAPE) {
                stopAndExit();
                event.consume();
            } else if (event.getCode() == KeyCode.SPACE) {
                togglePause();
                event.consume();
            } else if (event.getCode() == KeyCode.LEFT) {
                backFiveSeconds();
                event.consume();
            } else if (event.getCode() == KeyCode.RIGHT) {
                forwardFiveSeconds();
                event.consume();
            } else if (event.getCode() == KeyCode.HOME) {
                startOver();
                event.consume();
            } else if (event.getCode() == KeyCode.A) {
                toggleAudioOutput();
                event.consume();
            } else if (event.getCode() == KeyCode.S) {
            	toggleSubtitles();
            	event.consume();
            }
        });
    }

    public VideoPlayerView getView() {
        return view;
    }

    public void play(File file) {
    	
        view.setPlaybackControlsDisabled(false);
        // Reset by removing the timeline of the previous video
        subtitleTimeline.set(null);
        
        subtitleLoadInProgress = false;
        subtitleMediaFile = file.getAbsoluteFile();
        
        
        lastSubtitleText = "";
        lastMediaTimestampUs = -1;
        view.setSubtitleStatus(subtitleVisible
                ? "Subtitles loading..."
                : "Subtitles off");
        //loadDemoSubtitles();
        model.play(file);
        

        if (subtitleVisible) {
            ensureSubtitleTimelineLoaded(subtitleMediaFile);
        }
        
        // Running the background
//        subtitleClient.requestTimeline(file.toPath())
//        .thenAccept(timeline -> javafx.application.Platform.runLater(() -> {
//                    subtitleTimeline.set(timeline);
//                    if (lastMediaTimestampUs >= 0) {
//                        updateSubtitleForTimestamp(
//                                lastMediaTimestampUs);
//                        } })
//        ) .exceptionally(error -> { 
//        	error.printStackTrace();
//        	javafx.application.Platform.runLater(() -> {
//                subtitleTimeline.set(null);
//                view.setSubtitleText("");
//                view.setStatus("Subtitles unavailable");
//            });
//            return null;
//        });
    }
    
    private void ensureSubtitleTimelineLoaded(File file) {
        if (file == null
                || subtitleTimeline.get() != null
                || subtitleLoadInProgress) {
            return;
        }

        File requestedFile = file.getAbsoluteFile();
        subtitleLoadInProgress = true;
        view.setSubtitleStatus("Subtitles loading...");

        subtitleClient.requestTimeline(requestedFile.toPath())
                .thenAccept(timeline -> javafx.application.Platform.runLater(() -> {
                    // Ignore an old request if another video was opened.
                    if (!requestedFile.equals(subtitleMediaFile)) {
                        return;
                    }

                    subtitleLoadInProgress = false;
                    subtitleTimeline.set(timeline);
                    view.setSubtitleStatus("Subtitles ready");

                    if (subtitleVisible && lastMediaTimestampUs >= 0) {
                        updateSubtitleForTimestamp(lastMediaTimestampUs);
                    }
                }))
                .exceptionally(error -> {
                    javafx.application.Platform.runLater(() -> {
                        if (!requestedFile.equals(subtitleMediaFile)) {
                            return;
                        }

                        subtitleLoadInProgress = false; // permits a retry
                        subtitleTimeline.set(null);
                        setSubtitleTextIfChanged("");
                        view.setSubtitleStatus("Subtitles unavailable");
                    });
                    return null;
                });
    }
    
    

    public void shutdown() {
        model.shutdown();
        subtitleExecutor.shutdownNow();
    }

    private void startOver() {
        model.startOver();
    }

    private void backFiveSeconds() {
        model.backFiveSeconds();
    }

    private void togglePause() {
        model.togglePause();
    }

    private void forwardFiveSeconds() {
        model.forwardFiveSeconds();
    }

    private void toggleAudioOutput() {
        model.toggleAudioOutput();
    }

    private void stopAndExit() {
        model.stopPlayback();
        javafx.application.Platform.exit();
    }

    private void onVideoSizeChanged(int width, int height) {
        videoSizeChangedHandler.accept(width, height);
    }

    private void onFrameReady(Image image) {
        view.setImage(image);
    }

    private void onStatusChanged(String status) {
        view.setStatus(status);
    }

    private void onPlaybackStateChanged(boolean playing, boolean paused) {
        if (playing && !paused) {
            view.showPauseAction();
        } else {
            view.showPlayAction();
        }
    }

    private void onAudioOutputStateChanged(boolean audioOutputEnabled) {
        view.showAudioEnabled(audioOutputEnabled);
    }
    
    private void loadDemoSubtitles() {
        subtitleTimeline.set(
                new SubtitleTimeline(List.of(
                        new SubtitleCue(
                                0,
                                3_000_000,
                                "Hello! This is a subtitle test."
                        ),
                        new SubtitleCue(
                                3_000_000,
                                6_000_000,
                                "The subtitle changes after\nthree seconds."
                        ),
                        new SubtitleCue(
                                6_000_000,
                                10_000_000,
                                "Press S or click CC to hide it."
                        )
                ))
        );
    }
    
    
}
