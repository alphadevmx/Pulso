package studio.alpha.pulso.render;

import java.util.regex.Matcher;
import java.util.regex.Pattern;

public final class PulsoShader {
    private PulsoShader() {}

    static final String MARK = "pulsoOrbs";

    private static final String UNIFORMS =
        "uniform float4 pulsoMood;\n"
        + "uniform float4 pulsoClock;\n"
        + "uniform float4 pulsoSpace;\n"
        + "uniform float4 pulsoExtra;\n"
        + "uniform float4 pulsoOrbs[16];\n"
        + "uniform float4 pulsoStyles[16];\n";

    private static final String FIELD = ""
        + "float3 pulsoVivid(float3 c) {\n"
        + "    float l = dot(c, float3(0.2126, 0.7152, 0.0722));\n"
        + "    c = max(mix(float3(l), c, 1.8), float3(0.0));\n"
        + "    return c * (0.95 / max(max(c.r, max(c.g, c.b)), 0.10));\n"
        + "}\n"
        + "half4 main(float2 pulsoXy) {\n"
        + "    float amount = pulsoSpace.z;\n"
        + "    float2 uv = pulsoToField(pulsoXy);\n"
        + "    if (amount <= 0.0) return half4(pulsoHost(uv).rgb, 1.0) * pulsoCoverage(pulsoXy);\n"
        + "    float2 p = uv - float2(0.5);\n"
        + "    float2 q = p / pulsoSpace.xy;\n"
        + "    float f = pulsoClock.x;\n"
        + "    float g = pulsoClock.y;\n"
        + "    float2 s = p + float2(-p.y, p.x) * pulsoClock.z * amount;\n"
        + "    float depth = (0.016 + 0.030 * pulsoMood.y + 0.018 * pulsoMood.x) * amount;\n"
        + "    s += depth * float2(sin(p.y * 6.3 + f) + 0.5 * sin(p.y * 11.0 + p.x * 5.0 - g),\n"
        + "                        cos(p.x * 7.1 - g) + 0.5 * cos(p.x * 9.0 - p.y * 6.0 + f));\n"
        + "    float first = 0.0;\n"
        + "    float second = 0.0;\n"
        + "    float third = 0.0;\n"
        + "    float pill = 0.0;\n"
        + "    float high = 0.0;\n"
        + "    float lift = pulsoExtra.x;\n"
        + "    float bloom = 0.0;\n"
        + "    float heart = 0.0;\n"
        + "    float shade = 0.0;\n"
        + "    float2 lean = float2(cos(f * 0.13), sin(f * 0.13));\n"
        + "    float shorter = min(pulsoSpace.x, pulsoSpace.y);\n"
        + "    for (int i = 0; i < 16; i++) {\n"
        + "        float4 o = pulsoOrbs[i];\n"
        + "        float4 k = pulsoStyles[i];\n"
        + "        if (o.w <= 0.0) break;\n"
        + "        float2 fold = k.w > 0.5 ? sign(p) : float2(1.0);\n"
        + "        float2 to = p * fold - o.xy;\n"
        + "        if (k.w > 1.5) {\n"
        + "            float thick = " + Scheme.PILL_THICK + " * k.z * shorter;\n"
        + "            if (pulsoSpace.x > pulsoSpace.y) to.x += p.x < 0.0 ? pulsoExtra.y : pulsoExtra.z;\n"
        + "            else to.y += p.y < 0.0 ? pulsoExtra.y : pulsoExtra.z;\n"
        + "            float reach = max(" + Scheme.PILL_LONG + " * o.z * shorter - thick, 0.0);\n"
        + "            float2 body = pulsoSpace.x > pulsoSpace.y ? float2(0.0, reach) : float2(reach, 0.0);\n"
        + "            float soft = 0.0006 + 2.4 * k.x * thick;\n"
        + "            float2 off = max(abs(to) - body, float2(0.0));\n"
        + "            float bend = 0.6 * soft;\n"
        + "            float edge = sqrt(dot(off, off) + bend * bend) - bend - thick;\n"
        + "            pill = max(pill, (1.0 - smoothstep(-soft, soft, edge)) * smoothstep(0.0, 0.30, o.w));\n"
        + "        } else {\n"
        + "            float d = length(to) / o.z;\n"
        + "            float disc = k.w > 0.5 ? 1.0 - smoothstep(0.49 - 0.49 * k.x, 0.51 + 0.49 * k.x, d) : 1.0 - smoothstep(1.0 - k.x, 1.0 + 0.45 * k.x, d);\n"
        + "            float body = disc * mix(0.80 + 0.20 * smoothstep(0.15, 0.95, d), 1.0, k.x) * o.w;\n"
        + "            s -= to * fold * disc * o.w * k.z * amount;\n"
        + "            if (k.y < 0.5) first += body; else if (k.y < 1.5) second += body; else third += body;\n"
        + "            high = max(high, o.w);\n"
        + "            if (lift > 0.0) {\n"
        + "                bloom += exp(-d * d * 2.4) * o.w;\n"
        + "                heart += exp(-d * d * 3.0) * disc * o.w * o.w;\n"
        + "                shade += body * clamp(0.5 + 0.8 * dot(to * fold, lean) / o.z, 0.0, 1.0);\n"
        + "            }\n"
        + "        }\n"
        + "    }\n"
        + "    s = mix(s, p, pulsoSpace.w);\n"
        + "    float3 base = float3(pulsoHost(s + float2(0.5)).rgb);\n"
        + "    float3 warm = pulsoVivid(float3(pulsoHost(float2(0.5) + pulsoSpace.xy * float2(-0.55 + 0.2 * sin(g * 0.11), -0.45)).rgb));\n"
        + "    float3 cool = pulsoVivid(float3(pulsoHost(float2(0.5) + pulsoSpace.xy * float2(0.60, 0.40 + 0.2 * cos(f * 0.09))).rgb));\n"
        + "    float2 lamp = q - float2(0.55 * sin(f * 0.35), mix(0.55, -0.80, pulsoMood.z));\n"
        + "    float melody = exp(-dot(lamp, lamp) * 1.5) * pulsoMood.x;\n"
        + "    float ambient = 1.0 - amount * (0.26 - 0.13 * pulsoMood.x - 0.09 * pulsoMood.y);\n"
        + "    ambient = mix(max(ambient, 0.2), 0.92 + 0.34 * pulsoMood.x, 0.75 * lift);\n"
        + "    float3 color = base * ambient * (1.0 + amount * 0.20 * melody);\n"
        + "    first = 1.0 - exp(-first * 0.86 * amount);\n"
        + "    second = 1.0 - exp(-second * 1.15 * amount);\n"
        + "    third = 1.0 - exp(-third * 0.62 * amount);\n"
        + "    float lit = max(first, max(second, third));\n"
        + "    float heat = pulsoClock.w;\n"
        + "    float total = first + second + third;\n"
        + "    float3 accent = (warm * first + cool * second + cool * third) / max(total, 0.001);\n"
        + "    float3 hot = warm;\n"
        + "    float3 cold = cool;\n"
        + "    float3 rim = cool;\n"
        + "    if (lift > 0.0) {\n"
        + "        bloom = 1.0 - exp(-bloom);\n"
        + "        heart = 1.0 - exp(-heart * 1.5);\n"
        + "        rim = (cool * (first + 0.05) + warm * (second + third + 0.05)) / (total + 0.10);\n"
        + "        float turn = smoothstep(0.25, 0.95, shade / max(total, 0.001));\n"
        + "        accent = mix(accent, mix(accent, rim, 0.80 * turn), lift);\n"
        + "        hot = mix(warm, accent, lift);\n"
        + "        cold = mix(cool, accent, lift);\n"
        + "        color = mix(color, color * color * (3.0 - 2.0 * color), 0.40 * lift);\n"
        + "        color = mix(color, color * (0.45 + 0.75 * rim), 0.55 * lift * high * (1.0 - lit));\n"
        + "    }\n"
        + "    color *= 1.0 - (0.42 + 0.30 * lift) * heat * high * (1.0 - lit) * (1.0 - lit);\n"
        + "    float3 below = clamp(color, 0.0, 1.0);\n"
        + "    float3 overlay = mix(2.0 * below * accent, float3(1.0) - 2.0 * (float3(1.0) - below) * (float3(1.0) - accent), step(float3(0.5), below));\n"
        + "    color = mix(below, overlay, 0.55 * heat * lit);\n"
        + "    float3 dark = float3(1.0) - clamp(color, 0.0, 1.0);\n"
        + "    dark *= float3(1.0) - hot * first * (0.82 + 0.16 * lift);\n"
        + "    dark *= float3(1.0) - cold * second * (0.82 + 0.16 * lift);\n"
        + "    dark *= float3(1.0) - mix(cool, float3(1.0), 0.45) * third * 0.60;\n"
        + "    dark *= float3(1.0) - rim * bloom * (1.0 - 0.75 * lit) * 0.30 * lift;\n"
        + "    dark *= float3(1.0) - mix(accent, float3(1.0), 0.60) * heart * 0.85 * lift;\n"
        + "    float3 veil = mix(warm, cool, 0.5 + 0.5 * sin(g * 0.07 + q.y * 1.2));\n"
        + "    dark *= float3(1.0) - veil * (0.085 + 0.095 * lift) * pulsoMood.w * min(amount, 1.2);\n"
        + "    color = float3(1.0) - dark;\n"
        + "    color *= 1.0 + (0.16 + 0.16 * lift) * pulsoMood.w * min(amount, 1.2);\n"
        + "    float core = lit * lit * high;\n"
        + "    color /= float3(1.0) - accent * min((0.45 + 0.35 * lift) * heat * core, 0.78);\n"
        + "    color += mix(accent, float3(1.0), 0.30) * core * 0.30 * lift;\n"
        + "    float span = 0.30 - 0.14 * lift;\n"
        + "    float peak = max(color.r, max(color.g, color.b));\n"
        + "    float top = max(peak - 0.60 - 0.24 * lift, 0.0);\n"
        + "    color *= (peak - top + span * (1.0 - exp(-top / span))) / max(peak, 0.001);\n"
        + "    float luma = dot(color, float3(0.2126, 0.7152, 0.0722));\n"
        + "    float low = min(color.r, min(color.g, color.b));\n"
        + "    float vivid = mix(0.35, 1.0, smoothstep(0.05, 0.45, 1.0 - low / max(max(color.r, max(color.g, color.b)), 0.001)));\n"
        + "    float rest = 0.12 + (0.02 + 0.36 * heart * vivid) * lift;\n"
        + "    float over = max(luma - 0.34 - 0.07 * lift, 0.0);\n"
        + "    color *= (luma - over + rest * (1.0 - exp(-over / rest))) / max(luma, 0.001);\n"
        + "    color = mix(color, mix(cool, float3(1.0), 0.70 + 0.25 * lift), pill * min(amount, 1.0));\n"
        + "    color += fract(52.9829189 * fract(dot(uv * 1531.0, float2(0.06711056, 0.00583715)))) / 255.0 - 0.5 / 255.0;\n"
        + "    return half4(half3(clamp(color, 0.0, 1.0)), 1.0) * pulsoCoverage(pulsoXy);\n"
        + "}\n";

    private static final Pattern MAIN = Pattern.compile("half4\\s+main\\s*\\(\\s*float2\\s+(\\w+)\\s*\\)");

    public static boolean isHostGradient(String source) {
        return source != null && source.contains("albumTexture") && source.contains("primaryAndUpperOrbits")
            && source.contains("toneAndZoom") && !source.contains(MARK);
    }

    public static String extend(String source) {
        Matcher m = MAIN.matcher(source);
        if (!m.find()) return null;
        String host = source.substring(0, m.start()) + "half4 pulsoHost(float2 " + m.group(1) + ")" + source.substring(m.end());
        if (MAIN.matcher(host).find()) return null;
        return UNIFORMS + host
            + "\nfloat2 pulsoToField(float2 xy) { return xy; }\nhalf pulsoCoverage(float2 xy) { return 1.0; }\n" + FIELD;
    }

    public static String filter() {
        return UNIFORMS + "uniform shader content;\nuniform float2 viewSize;\nuniform float viewCorner;\n"
            + "float2 pulsoToField(float2 xy) { return (xy - viewSize * 0.5) / max(viewSize.x, viewSize.y) + float2(0.5); }\n"
            + "half4 pulsoHost(float2 uv) {\n"
            + "    float2 xy = (uv - float2(0.5)) * max(viewSize.x, viewSize.y) + viewSize * 0.5;\n"
            + "    xy = viewSize - abs(viewSize - abs(xy));\n"
            + "    float2 c = xy - viewSize * 0.5;\n"
            + "    float2 inner = max(viewSize * 0.5 - float2(1.0 + viewCorner), float2(0.0));\n"
            + "    float2 d = max(abs(c) - inner, float2(0.0));\n"
            + "    float r = length(d);\n"
            + "    if (r > viewCorner) c = sign(c) * (min(abs(c), inner) + d * (viewCorner / max(r, 0.001)));\n"
            + "    half4 here = content.eval(viewSize * 0.5 + c);\n"
            + "    if (here.a < 0.98) {\n"
            + "        half4 inside = content.eval(viewSize * 0.5 + c * 0.80);\n"
            + "        if (inside.a > here.a) here = inside;\n"
            + "    }\n"
            + "    return half4(here.rgb / max(here.a, half(0.001)), here.a);\n"
            + "}\n"
            + "half pulsoCoverage(float2 xy) { return content.eval(xy).a; }\n" + FIELD;
    }
}
