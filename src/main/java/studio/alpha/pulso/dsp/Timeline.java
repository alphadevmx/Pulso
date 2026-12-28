package studio.alpha.pulso.dsp;

public final class Timeline {
    static final int SIZE = 4096, MASK = SIZE - 1;

    final float[] kick = new float[SIZE], snare = new float[SIZE], hat = new float[SIZE];
    final float[] swell = new float[SIZE], energy = new float[SIZE], tone = new float[SIZE];
    final float[] drums = new float[SIZE], trust = new float[SIZE], bpm = new float[SIZE], level = new float[SIZE], note = new float[SIZE];
    final double[] flow = new double[SIZE], beat = new double[SIZE];
    final byte[] groove = new byte[SIZE];

    private static final int EVENTS = 512;
    private final int[] eventHop = new int[EVENTS];
    private final byte[] eventKind = new byte[EVENTS];
    private final float[] eventPower = new float[EVENTS];
    private volatile int events;

    volatile int last = -1;

    public final double hopSeconds;
    Timeline(double hopSeconds) { this.hopSeconds = hopSeconds; }


    void add(int kind, int hop, float power) {
        int n = events;
        eventHop[n % EVENTS] = hop; eventKind[n % EVENTS] = (byte) kind; eventPower[n % EVENTS] = power;
        events = n + 1;
    }
    public int events() { return events; }
    public int firstEvent() { return Math.max(0, events - EVENTS + 16); }
    public int hopOf(int event) { return eventHop[event % EVENTS]; }
    public int kindOf(int event) { return eventKind[event % EVENTS]; }
    public float powerOf(int event) { return eventPower[event % EVENTS]; }

    public boolean read(double hop, Moment out) {
        int end = last;
        if (end < 1 || hop < 0) return false;
        double at = Math.min(hop, end);
        int i = (int) at;
        if (end - i >= SIZE - 8) return false;
        int j = Math.min(i + 1, end), a = i & MASK, b = j & MASK;
        float f = (float) (at - i);
        out.source = this;
        out.hop = hop;
        out.kick = mix(kick, a, b, f);
        out.snare = mix(snare, a, b, f);
        out.hat = mix(hat, a, b, f);
        out.swell = mix(swell, a, b, f);
        out.energy = mix(energy, a, b, f);
        out.tone = mix(tone, a, b, f);
        out.drums = mix(drums, a, b, f);
        out.trust = mix(trust, a, b, f);
        out.bpm = bpm[a];
        out.level = level[a];
        out.note = mix(note, a, b, f);
        out.flow = flow[a] + (flow[b] - flow[a]) * f;
        out.beat = beat[a] + (beat[b] - beat[a]) * f;
        out.groove = Groove.ALL[groove[a]];
        return true;
    }

    private static float mix(float[] v, int a, int b, float f) { return v[a] + (v[b] - v[a]) * f; }

    public static final class Moment {
        public Timeline source;
        public double hop, flow, beat;
        public float kick, snare, hat, swell, energy, tone, drums, trust, bpm, level, note;
        public Groove groove = Groove.FLOW;
    }
}
