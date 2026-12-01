package comp3011.subtitle;

public record SubtitleCue (
		long startUs,
		long endUs, 
		String text
		
		) {
	public SubtitleCue{
		if (startUs < 0 || endUs < startUs) 
		{
			throw new IllegalArgumentException("Invalid subtitle time range. ");
		}
	}
	
	public boolean contains(long mediaTimestampUs) {
		return mediaTimestampUs >= startUs && mediaTimestampUs < endUs;
	}

}