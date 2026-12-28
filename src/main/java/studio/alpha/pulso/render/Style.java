package studio.alpha.pulso.render;

public final class Style {
    public static final int MIN_SIZE = 50, MAX_SIZE = 200;
    public float amount;
    public boolean calm;
    public Scheme scheme = Scheme.FREE;
    public final boolean[] shown = new boolean[3];
    public final float[] size = new float[3], blur = new float[3];
    public float safeStart, safeEnd;
}
