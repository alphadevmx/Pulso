package studio.alpha.pulso.dsp;

public enum Method {
    BLEND(.3f, .4f, .4f),
    DEEP(.23f, .4f, .3f),
    LIGHT(.5f, .6f, .58f),
    CLASSIC(.01f, .01f, .01f);

    final float[] threshold;

    Method(float... threshold) { this.threshold = threshold; }

    public boolean needsDeep() { return this == BLEND || this == DEEP; }
}
