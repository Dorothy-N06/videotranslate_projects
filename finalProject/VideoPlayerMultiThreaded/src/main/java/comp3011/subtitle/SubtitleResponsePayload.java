package comp3011.subtitle;

import java.util.List;

public record SubtitleResponsePayload (List<SubtitleCuePayload> cues) {
	public record SubtitleCuePayload(
			double startSeconds,
			double endSecond, 
			String text
			) {}
}
