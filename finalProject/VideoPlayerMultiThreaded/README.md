# COMP3011 Assignment 2 - Java Local Project

For more information on this code and how to get started, see https://learn.adelaide.edu.au/courses/30747/assignments/94505

## 1. Build and run

```bash
mvn validate
mvn compile
mvn package
mvn verify                                   
mvn javafx:run '-Djavafx.args=-nssnfwyvdjmbp /path/to/video.mp4'
```
Playback keys: Space (pause), Left/Right (seek 5 s), Home (restart), A (audio), Esc (quit).
the Java version: 26.0.2
Maven versions: 3.5.2

## 2. Command-line interface (Part 1)

Usage: VideoPlayer 'options' 'video-file'
  
  - Every option, whether long (`--dust-frames`), short (`-d`) or stacked (`-jfddn`), is reduced to one character and
  handled in one place (`CommandLineController.applyOption`).
- Processors are created in command-line order, one new instance per occurrence, then handed to `VideoPlayerModel`
  through its constructor (`VideoPlayerApp` -> `VideoPlayerController` -> `VideoPlayerModel`).
  
  
- **How to add a new FrameProcessor:** 

1. Write the `FrameProcessor` subclass (it needs a public no-argument constructor).
2. Add one line to the static block in `CommandLineController`: `effect('x', "long-name", FrameXxx::new);`
3. Add its line to `printHelp()` so the help text stays in step.
  
- Why this design: 
- **Single responsibility.** `CommandLineController` only turns arguments into a launch configuration and a list of
  processors. `VideoPlayerModel` only plays video. Before, the Model also decided which effects existed, by
  commenting and uncommenting lines in its constructor.
 
 - **Dependency inversion.** The Model depends on the `FrameProcessor` abstraction and receives its list from outside.
  It never names a concrete effect class, so the effects can be changed without editing the Model, and tests can
  supply their own.
 - The pipeline treats every effect only as a `FrameProcessor` (`initialise`, `process`), so
  any effect can sit at any position, including repeated ones.
  
 - Each effect on the command line becomes one stage, in that order, so `-nssn` produces four stages (number, scratch,
scratch, number). `FramePipelineTest` checks the output equals applying the same effects in order on one thread.

## 3. Concurrency architecture (Part 2)

### 3.1 Why the original was slow
The original player is single-threaded: decoding, every effect, conversion to a JavaFX image, audio and the GUI all run
on the JavaFX Application Thread (`readNextVideoFrame` is invoked through `Platform.runLater`). Each frame must be
ready within a budget of 41,708 µs (one second divided by 23.976 fps). I measured headroom, the time between a frame
being ready and its display time. A larger headroom means cheaper work, and a negative headroom means the frame was
late.

With no effects, mean headroom was 24,039 µs, so decoding and conversion alone cost about 17,700 µs per frame.
Individual effects cost between under 1,000 µs (number, jitter, pepper) and about 4,700 µs (mottle). Because the
effects run one after another on the same thread, their costs add up while the other CPU cores stay idle, and the GUI
shares the same thread. Up to 14 effects, every frame was on time. At 15 effects 90% of frames were on time, at 16
effects 81%, and at 17 effects only 52%. The goal of the multi-threaded design is to keep every frame on time at 17
effects and beyond.

### 3.2 Thread diagram

```mermaid
flowchart LR
  D["Decoder thread<br/>grab, clone frame, copy audio"]
  E1["Effect 1 thread"]
  E2["Effect 2 thread"]
  EN["Effect N thread"]
  FX["JavaFX thread<br/>poll, convert, display, audio, input"]

  D -- "queue" --> E1
  E1 -- "queue" --> E2
  E2 -- "queue" --> EN
  EN -- "queue" --> FX
  D -. "audio queue" .-> FX
```

### 3.3 Who does what

Frames. grab() returns the same Frame and pixel buffer on every call and overwrites it (confirmed by experiment), 
so the Decoder clone()s each video frame, copies audio samples into a byte[] immediately, and creates the InfoFrame (frame number, timestamp) 
at decode time so the metadata travels with the frame. 
Effects are initialised on the Decoder before the first frame is passed on the JavaFX thread, inside `FramePipeline.start()`.

| Thread | Responsibility | Touches |
|---|---|---|
| Decoder (1) | Reads the video with `FFmpegFrameGrabber`, copies audio samples out at once, skips audio-only packets, `clone()`s each picture frame and creates its `InfoFrame` (frame number, timestamp) at decode time, then puts it on the first queue | `grabber`, `audioPlayer.copySamples`, first queue |
| Effect stage (one per effect) | Takes a frame from its input queue, calls `effect.process()`, puts the frame on its output queue | its own effect instance, its two queues |
| JavaFX Application Thread | Polls the output queue without blocking, converts the frame to an `Image`, shows it when its target time is due, writes due audio, handles all user input | output queue, `converter`, `audioPlayer.write`, the view |

**Frames.** `grab()` returns the same `Frame` and pixel buffer on every call and overwrites it. The Decoder therefore `clone()`s each video frame before grabbing the next one, so every frame in the pipeline is a private copy. The `InfoFrame` is created at decode time so the metadata travels with the frame.

**Queues.** Stages are connected by bounded `ArrayBlockingQueue`s (capacity 4). With N effects there are N + 1 queues.
When a consumer is slow, the queue in front of it fills up and the stage before it blocks, all the way back to the
Decoder (backpressure).

**Start-up.** The JavaFX thread opens the grabber and grabs the first picture frame (`GrabberFrameSource.prime`) to
get the frame format, builds the `InfoVideo`, and calls `FramePipeline.start`. `start` initialises every effect on
the calling thread and only then starts the Decoder and the stage threads, so no stage can run before its effect is
initialised.

**Pause.** The JavaFX thread stops polling and flushes the audio line. The queues fill, and backpressure stops the
Decoder. On resume the playback clock is shifted by the paused time.

**Seek (±5 s, Home) and stop.** A seek closes the whole pipeline (every thread is stopped and joined), reopens the
grabber at the new timestamp, and starts a new pipeline. Because the old pipeline is completely stopped and discarded,
no frame from before the seek can reach the screen. Stop closes the pipeline the same way.

**Thread ownership of the grabber.** The JavaFX thread creates and starts the grabber. From `pipeline.start` until
`pipeline.close` returns (which joins the Decoder), only the Decoder thread uses it. The JavaFX thread then closes it.
Handing a resource over like this is safe because `Thread.start` and `Thread.join` give happens-before edges. At no
time do two threads use the grabber together.

## 4. Concurrency correctness

### 4.1 Data ownership and critical regions
| Data | Owner - evidence | Protection | 
|---|---|---|
| `grabber` | Decoder, between `pipeline.start` and `pipeline.close` - in VideoPlayerModel.openPlaybackResources (line 234) | only one thread at a time (by `Thread.start` / `join`) |
| a `Frame` | whichever thread currently holds it - In FramePipeline.java(decodeLoop-85 and stageLoop-102) | ownership moves only through a `BlockingQueue` |
| each effect instance | its own stage thread (explain in 4.2) - In FramePipeline.java (line 58) | exactly one thread ever calls `process` on it; `initialise` completes before the threads start |
| `pendingAudio` | Decoder adds, JavaFX thread removes -  In VideoPlayerModel (line 97)| `ConcurrentLinkedQueue` |
| `audioOutputEnabled` | JavaFX thread writes, Decoder reads - In VideoPlayerModel (line 99) | `volatile` |
| playback clock, `preparedFrame`, pause flags | JavaFX thread - In VideoPlayerModel | confined to one thread, prevent decoder thread touching these fields  |

### 4.2 Effect state audit

| Effect | State changed while processing a frame | Why it matters |
|---|---|---|
| `FrameJitterer` | `sourcePixels` | scratch copy of the frame, rewritten for every jittered frame |
| `FrameMottler` | `damageMaskA/B`, `cachedDamageMaskSegment`, `blockBlue/Green/RedScaleIndex` | cache and per-block scratch fields |
| `FrameBleeder` | `brightMask`, `horizontalBlurMask`, `blurredMask` | three per-frame working arrays |
Atomics or locks would not fix this state, because these fields are updated together as groups. Confinement does: each
effect instance is used by one stage thread only.

### 4.3 Why there are no race conditions

A frame is held by one thread at a time, handed over through a queue. A stage never keeps a reference after `put`, so
two effects never write to the same frame. Each effect instance is used by one thread, so its working buffers are never
shared. The only data shared between threads is in the table in 4.1, and each item there is either a thread-safe
collection, a `volatile` flag, or handed over with `Thread.start` / `join`.

Effects are already defined, does not change, so the multi-threaded output must equal the single-threaded output. `pipelineGivesTheSamePixels` runs 11 stacked effects both ways and compares every pixel; `stackedEffectInRealTime` does the same at 1920x1080. Any race would change some pixel.

### 4.4 Seek, pause, stop and shutdown

See section 3.3 for pause and seek. `FramePipeline.close()` interrupts every thread and joins each with a timeout.
Every blocking call in the pipeline is an interruptible queue call, so threads blocked on a full or empty queue wake
up. `closePlaybackResources` closes the pipeline first, so the Decoder has stopped before the audio line and the
grabber are closed. `closeStopsAllThreadsWhenTheyAreBlocked` tests this with every thread blocked on a full queue.

## 5. Testing

### 5.1 CommandLineControllerTest (Part 1)

| Test | Description |
|---|---|
| `equivalentCommandLines` | The four equivalent command lines from the specification (long, short, stacked and mixed) produce the same processors in the same order |
| `processorsAreInCommandLineOrder` | `-nssnfwyvdjmbp` produces 13 processors in command-line order, with repeated effects kept |
| `repeatedEffect` | `-ss` creates two different scratcher objects, so each has its own state and seed |
| `launchOptionsCanBeStackedWithEffects` | `-ax -n` sets audio and maximise and still creates the number effect |

### 5.2 FramePipelineTest (concurrency correctness)

| Test | Description |
|---|---|
| `decoderCopiesFramesBecauseTheSourceReusesItsBuffer` | The source overwrites one shared `Frame` like `FFmpegFrameGrabber`, yet every output frame keeps its own pixels, which shows the Decoder's `clone()` is needed |
| `pipelineGivesTheSamePixels` | 11 stacked effects give identical pixels through the pipeline and on a single thread, with every frame present and in order. Effects are deterministic, so any race would change a pixel |
| `closeStopsAllThreadsWhenTheyAreBlocked` | `close()` stops the Decoder and the stage threads even when all of them are blocked on a full queue |

### 5.3 FrameLoa (performance, run by `mvn verify`)

| Test | Description |
|---|---|
| `stackedEffectInRealTime` | Pushes synthetic 1920x1080 frames through 22 stacked effects on single thread and through the pipeline, checks the pixels are identical, prints both frame rates and the speed-up, and checks the pipeline is faster on machines with 4 cores |


## 6. Attribution and use of AI. 
New files: `FramePipeline`,`GrabberFrameSource`, `PendingAudio`, `FramePipelineTest`, `CommandLineControllerTest`, and `FrameLoadIT`.
Modified files: VideoPlayerModel.java, CommandLineController.java, VideoPlayerController.java, VideoPlayerApp.java and pom.xml.
I used Claude (Anthropic) for design discussion of the threading
architecture, explaining concurrency concepts, drafting `FramePipeline`, `GrabberFrameSource` and the tests, and structuring this
README. I reviewed the multi-threaded pipeline code,and ran the tests on my own machine.
