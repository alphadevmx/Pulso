package studio.alpha.pulso.render;

import android.graphics.RuntimeShader;

final class Uniforms {
    private Uniforms() {}
    static void apply(RuntimeShader shader, Look look, boolean lightOnly) {
        shader.setFloatUniform("pulsoMood", look.mood[0], look.mood[1], look.mood[2], look.mood[3]);
        shader.setFloatUniform("pulsoClock", look.clock[0], look.clock[1], look.clock[2], look.clock[3]);
        shader.setFloatUniform("pulsoSpace", look.space[0], look.space[1], look.space[2], lightOnly ? 1 : 0);
        shader.setFloatUniform("pulsoExtra", look.extra[0], look.extra[1], look.extra[2], 0f);
        shader.setFloatUniform("pulsoOrbs", look.orbs);
        shader.setFloatUniform("pulsoStyles", look.styles);
    }
}
