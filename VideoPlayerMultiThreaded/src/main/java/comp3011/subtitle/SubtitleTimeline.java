package comp3011.subtitle;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Optional;

public class SubtitleTimeline {
	private final List<SubtitleCue> sortedCues;
	
	public SubtitleTimeline(List<SubtitleCue> sourceCues) {
		List<SubtitleCue> sorted = new ArrayList<>(sourceCues);
		sorted.sort(Comparator.comparingLong(SubtitleCue::startUs));
		this.sortedCues = sorted;
	}
	
	public SubtitleCue cueAt(long mediaTimestampUs) {
		for(SubtitleCue cue : sortedCues) {
			if (cue.contains(mediaTimestampUs)) {
				return cue;
				}
			
		}
		return null;
	}
}
