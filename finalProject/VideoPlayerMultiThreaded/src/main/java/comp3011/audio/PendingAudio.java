/* 
 * Authors:
 *   1. Xuan Dan Thuy Nguyen (a2601063) in collaboration with Claude (Anthropic)
 *   AI assistance: README.md - section 6
 *
 */
package comp3011.audio;

/**
 * A chunk of decoded audio waiting to be written. Created by the Decoder thread, then handed over through a
 * thread-safe queue; after that only the JavaFX thread touches it (and advances {@code offset}).
 */
 public final class PendingAudio {
    private final long timestampUs;
    private final byte[] samples;
    private int offset;

    public PendingAudio(long timestampUs, byte[] samples) {
        this.timestampUs = timestampUs;
        this.samples = samples;
    }

    public long timestampUs() {
        return timestampUs;
    }

    public byte[] samples() {
        return samples;
    }

    public int offset() {
        return offset;
    }

    public int remaining() {
        return samples.length - offset;
    }

    public void advance(int byteCount) {
        offset += byteCount;
    }

    public boolean finished() {
        return offset >= samples.length;
    }
}
