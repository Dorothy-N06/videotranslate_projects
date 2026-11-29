/* 
 * Authors:
 *   1. Xuan Dan Thuy Nguyen (a2601063) in collaboration with Claude (Anthropic)
 *   AI assistance: README.md - section 6
 *
 */
package comp3011;

/**
 * A chunk of decoded audio waiting to be written. Created by the Decoder thread, then handed over through a
 * thread-safe queue; after that only the JavaFX thread touches it (and advances {@code offset}).
 */
final class PendingAudio {
    private final long timestampUs;
    private final byte[] samples;
    private int offset;

    PendingAudio(long timestampUs, byte[] samples) {
        this.timestampUs = timestampUs;
        this.samples = samples;
    }

    long timestampUs() {
        return timestampUs;
    }

    byte[] samples() {
        return samples;
    }

    int offset() {
        return offset;
    }

    int remaining() {
        return samples.length - offset;
    }

    void advance(int byteCount) {
        offset += byteCount;
    }

    boolean finished() {
        return offset >= samples.length;
    }
}
