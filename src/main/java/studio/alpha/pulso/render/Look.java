package studio.alpha.pulso.render;

import studio.alpha.pulso.dsp.Groove;
import studio.alpha.pulso.dsp.Hit;
import studio.alpha.pulso.dsp.Timeline;

public final class Look {
    public static final int ORBS = 16;
    public static final float LEAD = .09f;
    private static final int[] FIRST = { 0, 4, 9 }, COUNT = { 4, 5, 7 };
    private static final float HOLD = .50f;
    private static final float[] LIFE = { 1.05f, .90f, .62f };

    public final float[] mood = new float[4], clock = new float[4], space = new float[4], extra = new float[3];
    public final float[] orbs = new float[ORBS * 4], styles = new float[ORBS * 4];

    private static final class Orb { boolean live; int number; Scheme scheme; float open, age, life, power, force; }
    private final Orb[] pool = new Orb[ORBS];
    private final int[] counts = new int[3];
    private final float[] place = new float[3];
    private Timeline source;
    private int seen;
    private double lastHop;
    private float swell = .35f, energy = .25f, tone = .5f, trust, sway, pulse, presence;
    private double flowBase, flowSeen;
    private boolean started;

    public Look() { for (int i = 0; i < ORBS; i++) pool[i] = new Orb(); }

    public void update(Timeline.Moment now, boolean playing, float dt, Style style, float halfWidth, float halfHeight) {
        dt = Math.min(Math.max(dt, 0), .1f);
        boolean live = now != null && playing;
        float shorter = Math.min(halfWidth, halfHeight), longer = Math.max(halfWidth, halfHeight), ratio = longer / shorter;
        presence += ((live ? 1 : 0) - presence) * ease(dt, .3f);
        if (live) {
            spawn(now, style);
            swell += (now.swell - swell) * ease(dt, .06f);
            energy += (now.energy - energy) * ease(dt, .25f);
            tone += (now.tone - tone) * ease(dt, .20f);
            trust += (now.trust - trust) * ease(dt, .4f);
            double step = now.flow - flowSeen;
            if (step < 0 || step > 1) step = dt * .3;
            flowBase += step;
            flowSeen = now.flow;
        } else {
            swell += (.35f - swell) * ease(dt, .8f); energy += (.25f - energy) * ease(dt, .8f);
            trust -= trust * ease(dt, .5f);
            flowBase += dt * .1;
        }

        double beat = live ? now.beat : 0, turn = 0;
        float reach = 0;
        switch (live ? now.groove : Groove.FLOW) {
            case FOUR_FLOOR: reach = .025f; turn = beat / 8; break;
            case BACKBEAT: reach = .040f; turn = beat / 4; break;
            case HALF_TIME: reach = .050f; turn = beat / 8; break;
            case DEMBOW: reach = .050f; turn = beat / 4; break;
            case ACOUSTIC: reach = .035f; turn = beat / 8; break;
            default:
        }
        sway += ((float) Math.sin(2 * Math.PI * turn) * reach * trust - sway) * ease(dt, .22f);
        float aim = live ? pulse(now) : 0;
        pulse += (aim - pulse) * ease(dt, aim > pulse ? .045f : .12f);

        float light = style.calm ? .5f : 1, lift = Math.max(0, Math.min(1, (style.amount - 1) * 2)) * light;
        boolean wide = halfWidth > halfHeight;
        int at = 0;
        for (int i = 0; i < ORBS; i++) {
            Orb o = pool[i];
            int kind = i < FIRST[1] ? 0 : i < FIRST[2] ? 1 : 2;
            if (o.live) {
                o.open += dt; o.age += dt;
                if (o.age >= o.life) o.live = false;
            }
            if (!o.live) continue;
            float rise = smooth(o.open / LEAD), t = Math.max(0, o.age) / o.life, rest = 1 - t;
            float body = o.age <= 0 ? 1 : .45f * (float) Math.exp(-o.age / .16f) + .55f;
            float power = rise * body * rest * rest * o.power;
            if (lift > 0) power = (float) Math.pow(power, 1 - HOLD * lift);
            power *= light;
            if (power <= .002f) continue;
            float grow = 1 - rest * rest * rest, scale = style.size[kind], blur = style.blur[kind];
            o.scheme.place(kind, o.number, ratio, scale, place);
            int shape = o.scheme.shape(kind);
            float across = place[0] * shorter, along = place[1] * longer, radius = place[2] * o.force * shorter;
            orbs[at] = wide ? along : across;
            orbs[at + 1] = wide ? across : along;
            orbs[at + 2] = shape == Scheme.CIRCLE ? radius * (.62f + .38f * rise) * (1 + (kind == 0 ? .34f : .26f) * grow)
                : shape == Scheme.HALO_SHAPE ? radius * (.80f + .20f * rise) * (1 + .06f * grow)
                : place[2] * o.force * (.25f + .75f * rise) * (1 - .75f * smooth((t - .35f) / .65f));
            orbs[at + 3] = power;
            float edge = .06f + .94f * blur;
            styles[at] = shape == Scheme.CIRCLE ? Math.min(1, edge + (1 - edge) * .75f * t) : blur;
            styles[at + 1] = kind;
            styles[at + 2] = shape == Scheme.CIRCLE ? kind == 0 ? .30f : kind == 1 ? .22f : .12f : shape == Scheme.HALO_SHAPE ? .10f : scale;
            styles[at + 3] = shape;
            at += 4;
        }
        if (at < orbs.length) orbs[at + 3] = 0;
        mood[0] = swell; mood[1] = energy; mood[2] = tone; mood[3] = pulse * presence * light;
        clock[0] = (float) (flowBase * 1.9 % (200 * Math.PI));
        clock[1] = (float) (flowBase * 1.3 % (200 * Math.PI));
        clock[2] = sway;
        clock[3] = smooth(style.amount - .5f) * light;
        space[0] = halfWidth; space[1] = halfHeight; space[2] = style.amount;
        extra[0] = lift;
        float follow = started ? ease(dt, .12f) : 1;
        started = true;
        extra[1] += (style.safeStart - extra[1]) * follow;
        extra[2] += (style.safeEnd - extra[2]) * follow;
    }

    private static float pulse(Timeline.Moment now) {
        double beat = now.bpm > 140 ? now.beat / 2 : now.beat, phase = beat - Math.floor(beat);
        boolean first = Math.floorMod((long) Math.floor(beat + .5), 4L) == 0;
        float wave = (float) Math.pow(.5 + .5 * Math.cos(2 * Math.PI * phase), 2) * now.trust * (first ? 1 : .72f);
        float alone = 1 - Math.min(1, now.drums / .45f);
        return (.32f + .68f * alone) * Math.min(1, Math.max(wave, now.note * alone) + .25f * now.note * alone);
    }

    private void spawn(Timeline.Moment now, Style style) {
        Timeline t = now.source;
        double until = now.hop + LEAD / t.hopSeconds;
        if (t != source || now.hop < lastHop - 4 || seen < t.firstEvent()) {
            source = t;
            seen = t.firstEvent();
            while (seen < t.events() && t.hopOf(seen) < now.hop - 2) seen++;
        }
        lastHop = now.hop;
        for (int end = t.events(); seen < end && t.hopOf(seen) <= until; seen++) {
            int kind = t.kindOf(seen);
            float age = (float) ((now.hop - t.hopOf(seen)) * t.hopSeconds);
            if (kind > Hit.HAT || age > .25f || !style.shown[kind]) continue;
            light(kind, t.powerOf(seen), age, style.scheme);
        }
    }

    private void light(int kind, float power, float age, Scheme scheme) {
        Orb free = null, oldest = null;
        int busy = 0;
        for (int i = FIRST[kind]; i < FIRST[kind] + COUNT[kind]; i++) {
            Orb o = pool[i];
            if (!o.live) { if (free == null) free = o; continue; }
            busy++;
            if (oldest == null || o.age / o.life > oldest.age / oldest.life) oldest = o;
        }
        if (busy >= COUNT[kind] - 1) {
            for (int i = FIRST[kind]; i < FIRST[kind] + COUNT[kind]; i++) {
                Orb o = pool[i];
                if (!o.live || o.life < LIFE[kind] * .5f) continue;
                float t = Math.max(0, o.age) / o.life;
                o.life *= .72f;
                if (o.age > 0) o.age = t * o.life;
            }
        }
        if (free == null) { if (oldest != null && oldest.age / oldest.life > .93f) free = oldest; else return; }
        free.scheme = scheme;
        free.number = counts[kind]++;
        free.live = true; free.open = 0; free.age = age; free.life = scheme.shape(kind) == Scheme.PILL ? .62f : LIFE[kind];
        free.power = (.55f + .45f * Math.min(1, power)) / (1 + .10f * busy);
        free.force = .88f + .12f * Math.min(1, power);
    }

    private static float ease(float dt, float seconds) { return 1 - (float) Math.exp(-dt / seconds); }
    private static float smooth(float v) { v = v < 0 ? 0 : Math.min(v, 1); return v * v * (3 - 2 * v); }
}
