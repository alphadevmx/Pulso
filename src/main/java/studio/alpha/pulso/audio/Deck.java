package studio.alpha.pulso.audio;

import android.media.AudioFormat;
import android.media.AudioTimestamp;
import android.media.AudioTrack;
import java.lang.ref.WeakReference;
import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import studio.alpha.pulso.dsp.Analyzer;
import studio.alpha.pulso.dsp.Deep;
import studio.alpha.pulso.dsp.Timeline;

final class Deck {
    private static final int RING = 1 << 17, MASK = RING - 1;

    private static final class Run {
        final long baseFrame, ringStart;
        volatile Analyzer analyzer;
        Run(long baseFrame, long ringStart) { this.baseFrame = baseFrame; this.ringStart = ringStart; }
    }

    final WeakReference<AudioTrack> track;
    private final Models models;
    private final int rate, channels, encoding, frameBytes, decimation;
    final boolean readable;
    private final float[] ring = new float[RING];
    private volatile long written, read;
    private volatile Run run;
    private Run working;
    private Analyzer learnt;

    private long frames;
    private volatile long supplied;
    private volatile float lead;
    private float sum;
    private int summed;
    private volatile boolean stopped, broken = true;
    private volatile long resetNanos;

    private final AudioTimestamp stamp = new AudioTimestamp();
    private double position = -1;
    private long positionNanos, polledNanos, clockReset;
    private boolean playing, timed;
    private Analyzer heard;
    private double hop;

    Deck(AudioTrack track, Models models) {
        this.models = models;
        this.track = new WeakReference<>(track);
        rate = Math.max(1, track.getSampleRate());
        channels = Math.max(1, track.getChannelCount());
        encoding = track.getAudioFormat();
        int bytes = bytesPerSample(encoding);
        readable = bytes > 0 && rate >= 8000;
        frameBytes = Math.max(1, bytes) * channels;
        decimation = Math.max(1, Math.round(rate / 48000f));
    }

    private static int bytesPerSample(int encoding) {
        switch (encoding) {
            case AudioFormat.ENCODING_PCM_8BIT: return 1;
            case AudioFormat.ENCODING_PCM_16BIT: return 2;
            case AudioFormat.ENCODING_PCM_24BIT_PACKED: return 3;
            case AudioFormat.ENCODING_PCM_FLOAT: case AudioFormat.ENCODING_PCM_32BIT: return 4;
            default: return 0;
        }
    }

    void skip() { broken = true; }

    void count(int units, int unitBytes) { restart(); frames += units * (long) unitBytes / frameBytes; }

    private void restart() {
        if (stopped) { stopped = false; frames = 0; resetNanos = System.nanoTime(); broken = true; }
    }

    private void begin() {
        restart();
        if (broken || written - read > RING - 32768) {
            broken = false; sum = 0; summed = 0;
            run = new Run(frames, written);
        }
    }

    void bytes(ByteBuffer source, int start, int size) {
        begin();
        ByteBuffer b = source.duplicate().order(ByteOrder.nativeOrder());
        b.limit(b.capacity());
        int width = frameBytes / channels, count = size / frameBytes;
        float scale = 1f / channels;
        for (int f = 0, at = start; f < count; f++) {
            float v = 0;
            for (int c = 0; c < channels; c++, at += width) {
                switch (encoding) {
                    case AudioFormat.ENCODING_PCM_16BIT: v += b.getShort(at) / 32768f; break;
                    case AudioFormat.ENCODING_PCM_FLOAT: v += b.getFloat(at); break;
                    case AudioFormat.ENCODING_PCM_32BIT: v += b.getInt(at) / 2147483648f; break;
                    case AudioFormat.ENCODING_PCM_24BIT_PACKED:
                        v += ((b.get(at) & 255) | (b.get(at + 1) & 255) << 8 | b.get(at + 2) << 16) / 8388608f; break;
                    default: v += ((b.get(at) & 255) - 128) / 128f;
                }
            }
            put(v * scale);
        }
    }

    void shorts(short[] data, int start, int size) {
        begin();
        for (int f = 0, at = start; f < size / channels; f++) {
            float v = 0;
            for (int c = 0; c < channels; c++) v += data[at++] / 32768f;
            put(v / channels);
        }
    }

    void floats(float[] data, int start, int size) {
        begin();
        for (int f = 0, at = start; f < size / channels; f++) {
            float v = 0;
            for (int c = 0; c < channels; c++) v += data[at++];
            put(v / channels);
        }
    }

    private long local;
    private void put(float v) {
        frames++;
        sum += v == v ? Math.max(-4, Math.min(4, v)) : 0;
        if (++summed == decimation) {
            ring[(int) (local++ & MASK)] = sum / decimation;
            sum = 0; summed = 0;
        }
    }
    void commit() { written = local; supplied = frames; }

    void flushed() { stopped = true; resetNanos = System.nanoTime(); }
    void stopped() { stopped = true; }

    private final float[] chunk = new float[1024];
    private float busy;

    boolean analyse() {
        Run r = run;
        if (r == null) return false;
        if (r != working) {
            working = r;
            read = r.ringStart;
            r.analyzer = learnt = new Analyzer(rate / (float) decimation, models.light, learnt);
            busy = 0;
        }
        long end = written, from = read;
        if (end <= from) return false;
        while (from < end && run == r) {
            int n = (int) Math.min(chunk.length, end - from);
            for (int i = 0; i < n; i++) chunk[i] = ring[(int) (from + i & MASK)];
            Deep.Weights deep = models.deep();
            r.analyzer.use(models.method(), deep, lead);
            long start = System.nanoTime();
            r.analyzer.process(chunk, 0, n);
            if (deep != null) {
                float load = (System.nanoTime() - start) * 1e-9f * rate / (n * decimation);
                busy += (Math.min(load, 4) - busy) * .01f;
                models.busy(busy);
            }
            read = from += n;
        }
        return true;
    }

    boolean isPlaying() { return playing; }
    boolean isTimed() { return timed; }

    boolean locate(long now, double ahead) {
        Run r = run;
        heard = r == null ? null : r.analyzer;
        AudioTrack t = track.get();
        if (t == null) return false;
        advance(t, now);
        if (heard == null || position < 0) return false;
        double frame = position + (playing ? ahead * rate : 0);
        hop = heard.hopAt((frame - r.baseFrame) / decimation);
        return true;
    }

    boolean read(Timeline.Moment out) { return heard.timeline.read(hop, out); }

    private void advance(AudioTrack t, long now) {
        try { playing = t.getPlayState() == AudioTrack.PLAYSTATE_PLAYING; }
        catch (RuntimeException gone) { playing = false; }
        if (clockReset != resetNanos) { clockReset = resetNanos; position = -1; polledNanos = 0; timed = false; }
        double dt = Math.max(0, Math.min(.5, (now - positionNanos) * 1e-9));
        positionNanos = now;
        if (!playing) { polledNanos = 0; return; }
        if (position >= 0) position += dt * rate;
        if (now - polledNanos < (timed ? 400_000_000L : 60_000_000L)) return;
        polledNanos = now;
        double measured = -1;
        try {
            if (t.getTimestamp(stamp) && stamp.framePosition > 0 && stamp.nanoTime > clockReset
                && now - stamp.nanoTime < 5_000_000_000L) {
                measured = stamp.framePosition + (now - stamp.nanoTime) * 1e-9 * rate;
                timed = true;
            } else if (!timed) {
                long head = t.getPlaybackHeadPosition() & 0xFFFFFFFFL;
                if (head > 0) measured = Math.max(0, head - .04 * rate);
            }
        } catch (RuntimeException released) { return; }
        if (measured < 0) return;
        double error = measured - position;
        position = position < 0 || Math.abs(error) > .07 * rate ? measured : position + error * .2;
        float reserve = (float) ((supplied - position) / rate);
        if (reserve <= 0 || reserve > 10) return;
        lead = lead == 0 ? reserve : lead + (reserve - lead) * (reserve < lead ? .3f : .03f);
        models.lead(lead);
    }
}
