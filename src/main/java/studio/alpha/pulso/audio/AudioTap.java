package studio.alpha.pulso.audio;

import android.media.AudioTrack;
import dev.amenhancer.plugin.api.PluginContext;
import dev.amenhancer.plugin.api.PluginObservation;
import dev.amenhancer.plugin.api.PluginObserver;
import java.lang.reflect.Method;
import java.nio.ByteBuffer;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.concurrent.locks.LockSupport;
import studio.alpha.pulso.dsp.Timeline;

public final class AudioTap {
    private static final long IDLE_NANOS = 15_000_000_000L;

    private final PluginContext context;
    private final Models models;
    private final CopyOnWriteArrayList<Deck> decks = new CopyOnWriteArrayList<>();
    private final Timeline.Moment probe = new Timeline.Moment();
    private volatile long demanded = System.nanoTime();
    private volatile boolean open = true, compressed;
    private Thread worker;
    private Deck heard;
    private boolean reported;

    public AudioTap(PluginContext context, Models models) { this.context = context; this.models = models; }

    public void install() throws NoSuchMethodException {
        List<Method> writes = new ArrayList<>();
        for (Class<?>[] types : new Class<?>[][] {
            { ByteBuffer.class, int.class, int.class },
            { byte[].class, int.class, int.class, int.class },
            { short[].class, int.class, int.class, int.class },
            { float[].class, int.class, int.class, int.class } }) {
            try { writes.add(AudioTrack.class.getDeclaredMethod("write", types)); } catch (NoSuchMethodException absent) { }
        }
        if (writes.isEmpty()) throw new NoSuchMethodException("AudioTrack.write");
        for (Method m : writes) context.getHooks().observe(m, new PluginObserver() {
            @Override public void after(PluginObservation call) {
                try { written(call); } catch (Throwable error) { report(error); }
            }
        });
        event("flush", new Event() { @Override public void on(Deck d, AudioTrack t) { if (t.getPlayState() != AudioTrack.PLAYSTATE_PLAYING) d.flushed(); } });
        event("stop", new Event() { @Override public void on(Deck d, AudioTrack t) { d.stopped(); } });
        event("release", new Event() { @Override public void on(Deck d, AudioTrack t) { decks.remove(d); } });
    }

    private interface Event { void on(Deck deck, AudioTrack track); }

    private void event(String name, final Event event) throws NoSuchMethodException {
        context.getHooks().observe(AudioTrack.class.getDeclaredMethod(name), new PluginObserver() {
            @Override public void before(PluginObservation call) {
                try {
                    AudioTrack t = (AudioTrack) call.getReceiver();
                    Deck d = find(t);
                    if (d != null) event.on(d, t);
                } catch (Throwable error) { report(error); }
            }
        });
    }

    public void start() {
        worker = new Thread(new Runnable() { @Override public void run() { work(); } }, "pulso-analysis");
        worker.setDaemon(true);
        worker.start();
    }

    public void close() {
        open = false;
        LockSupport.unpark(worker);
        decks.clear();
    }

    private void report(Throwable error) {
        if (reported) return;
        reported = true;
        context.log("Audio tap skipped a block", error);
    }

    private Deck find(AudioTrack track) {
        for (Deck d : decks) if (d.track.get() == track) return d;
        return null;
    }

    private void written(PluginObservation call) {
        if (!open || call.getThrowable() != null || !(call.getResult() instanceof Integer)) return;
        int done = (Integer) call.getResult();
        if (done <= 0) return;
        AudioTrack track = (AudioTrack) call.getReceiver();
        Deck d = find(track);
        if (d == null) {
            for (Deck old : decks) if (old.track.get() == null) decks.remove(old);
            decks.add(d = new Deck(track, models));
            compressed = !d.readable;
            if (compressed) context.log("Compressed output (encoding " + track.getAudioFormat() + "), background stays ambient", null);
        }
        if (!d.readable) return;
        Object[] args = call.getArguments();
        Object data = args[0];
        if (System.nanoTime() - demanded > IDLE_NANOS) {
            d.count(done, data instanceof short[] ? 2 : data instanceof float[] ? 4 : 1);
            d.skip();
            return;
        }
        if (data instanceof ByteBuffer) {
            ByteBuffer b = (ByteBuffer) data;
            int start = b.position() - done;
            if (start < 0) { d.count(done, 1); d.skip(); return; }
            d.bytes(b, start, done);
        } else if (data instanceof byte[]) d.bytes(ByteBuffer.wrap((byte[]) data), (Integer) args[1], done);
        else if (data instanceof short[]) d.shorts((short[]) data, (Integer) args[1], done);
        else if (data instanceof float[]) d.floats((float[]) data, (Integer) args[1], done);
        d.commit();
        LockSupport.unpark(worker);
    }

    private void work() {
        while (open) {
            boolean busy = false;
            for (Deck d : decks) {
                try { busy |= d.analyse(); } catch (Throwable error) { report(error); }
            }
            if (!busy) LockSupport.parkNanos(this, 2_000_000_000L);
        }
    }

    public boolean listen(long now, double ahead, Timeline.Moment out) {
        demanded = now;
        Deck best = null;
        float bestLevel = -1;
        for (Deck d : decks) {
            if (!d.locate(now, ahead) || !d.read(probe)) continue;
            float level = (d.isPlaying() ? 1 : .001f) * (probe.level + 1e-5f) * (d == heard ? 1.4f : 1);
            if (level > bestLevel) { bestLevel = level; best = d; }
        }
        heard = best;
        return best != null && best.read(out);
    }

    public boolean isPlaying() { Deck d = heard; return d != null && d.isPlaying(); }
    public boolean isSynced() { Deck d = heard; return d != null && d.isTimed(); }
    public boolean isCompressed() { return compressed && heard == null; }
}
